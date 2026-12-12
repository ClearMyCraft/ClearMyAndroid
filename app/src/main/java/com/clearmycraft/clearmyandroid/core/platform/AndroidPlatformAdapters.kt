package com.clearmycraft.clearmyandroid.core.platform

import android.Manifest
import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.clearmycraft.clearmyandroid.core.model.AdwareSuspectEntry
import com.clearmycraft.clearmyandroid.core.model.ApkArchiveMeta
import com.clearmycraft.clearmyandroid.core.model.ForegroundPopupEvent
import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import com.clearmycraft.clearmyandroid.core.model.WebApkEntry
import com.clearmycraft.clearmyandroid.core.privacy.ClipboardSanitizer
import com.clearmycraft.clearmyandroid.core.privacy.PrivacyScrubber
import com.clearmycraft.clearmyandroid.core.scanner.ApkMetadataReader
import com.clearmycraft.clearmyandroid.core.scanner.InstalledPackagesProvider
import com.clearmycraft.clearmyandroid.core.shield.AdwareDetectiveScanner
import com.clearmycraft.clearmyandroid.core.shield.WebApkScanner
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import java.io.File

object AndroidPlatformAdapters {

    fun sharedStorageRoot(): File = Environment.getExternalStorageDirectory()

    fun quarantineDirectory(context: Context): File {
        return context.getExternalFilesDir(".ClearMyTrash")
            ?: File(context.filesDir, ".ClearMyTrash")
    }

    fun exclusionsFile(context: Context): File {
        return File(context.filesDir, "exclusions.json")
    }

    fun pushAuditFile(context: Context): File {
        return File(context.filesDir, "push_audit.json")
    }

    fun hasFullStorageAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasPartialMediaAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return runCatching {
            NotificationManagerCompat.getEnabledListenerPackages(context)
                .contains(context.packageName)
        }.getOrDefault(false)
    }

    fun hasUsageStatsAccess(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return@runCatching false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun readStorageOverview(root: File = sharedStorageRoot()): StorageOverview {
        return runCatching {
            val stat = StatFs(root.absolutePath)
            val total = stat.totalBytes
            val free = stat.availableBytes
            val used = (total - free).coerceAtLeast(0L)
            StorageOverview(totalBytes = total, usedBytes = used, freeBytes = free)
        }.getOrElse {
            StorageOverview(totalBytes = 0L, usedBytes = 0L, freeBytes = 0L)
        }
    }

    fun apkMetadataReader(context: Context): ApkMetadataReader = ApkMetadataReader { apkFile ->
        runCatching {
            val pm = context.packageManager
            val pkgInfo: PackageInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, 0)
            }
            pkgInfo ?: return@runCatching null
            val appInfo = pkgInfo.applicationInfo
            appInfo?.sourceDir = apkFile.absolutePath
            appInfo?.publicSourceDir = apkFile.absolutePath
            val label = appInfo?.let { pm.getApplicationLabel(it)?.toString() }
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }
            ApkArchiveMeta(
                packageName = pkgInfo.packageName,
                appLabel = label,
                versionCode = versionCode,
                versionName = pkgInfo.versionName
            )
        }.getOrNull()
    }

    fun installedPackagesProvider(context: Context): InstalledPackagesProvider = InstalledPackagesProvider {
        runCatching {
            val pm = context.packageManager
            val rawPackages: List<PackageInfo> = queryInstalledPackages(pm, 0)
            rawPackages.mapNotNull { info ->
                val appInfo = info.applicationInfo ?: return@mapNotNull null
                val isSystem = isSystemApplication(appInfo)
                val apkPaths = buildList {
                    appInfo.sourceDir?.let { add(it) }
                    appInfo.splitSourceDirs?.let { addAll(it) }
                }
                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    info.longVersionCode
                } else {
                    @Suppress("DEPRECATION")
                    info.versionCode.toLong()
                }
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(info.packageName)
                info.packageName.lowercase() to InstalledPackageMeta(
                    packageName = info.packageName,
                    appLabel = label,
                    versionCode = versionCode,
                    versionName = info.versionName ?: "1.0",
                    apkPaths = apkPaths,
                    lastUpdatedEpochMs = info.lastUpdateTime,
                    isSystemApp = isSystem
                )
            }.toMap()
        }.getOrDefault(emptyMap())
    }

    fun scanInstalledWebApks(context: Context): List<WebApkEntry> {
        return runCatching {
            val pm = context.packageManager
            val packages = queryInstalledPackages(pm, PackageManager.GET_META_DATA)
            val candidates = packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val bundle = appInfo.metaData
                val metaMap = mutableMapOf<String, String>()
                bundle?.keySet()?.forEach { key ->
                    bundle.get(key)?.toString()?.let { value ->
                        metaMap[key] = value
                    }
                }
                val apkSize = listOfNotNull(appInfo.sourceDir)
                    .plus(appInfo.splitSourceDirs.orEmpty())
                    .map { File(it) }
                    .filter { it.exists() }
                    .sumOf { it.length() }
                val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                    .getOrDefault(pkgInfo.packageName)
                WebApkScanner.RawWebApkCandidate(
                    packageName = pkgInfo.packageName,
                    appLabel = label,
                    metadata = metaMap,
                    apkSizeBytes = apkSize,
                    installedAtEpochMs = pkgInfo.firstInstallTime
                )
            }
            WebApkScanner().scanCandidates(candidates)
        }.getOrDefault(emptyList())
    }

    fun scanAdwareAndPopupTimeline(
        context: Context,
        windowMinutes: Int = 30
    ): Pair<List<AdwareSuspectEntry>, List<ForegroundPopupEvent>> {
        return runCatching {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val launcherPackages = runCatching {
                val resolves = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.queryIntentActivities(launcherIntent, PackageManager.ResolveInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.queryIntentActivities(launcherIntent, 0)
                }
                resolves.mapNotNull { it.activityInfo?.packageName }.toSet()
            }.getOrDefault(emptySet())

            val activeAdminPackages = runCatching {
                val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                dpm?.activeAdmins?.map { it.packageName }?.toSet().orEmpty()
            }.getOrDefault(emptySet())

            val packages = queryInstalledPackages(
                pm,
                PackageManager.GET_PERMISSIONS or PackageManager.GET_RECEIVERS
            )
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager

            val profiles = packages.mapNotNull { pkgInfo ->
                val appInfo = pkgInfo.applicationInfo ?: return@mapNotNull null
                val pkgName = pkgInfo.packageName
                val isWebApk = pkgName.startsWith(WebApkScanner.CHROMIUM_WEBAPK_PKG_PREFIX) ||
                    pkgName.startsWith(WebApkScanner.SAMSUNG_WEBAPK_PKG_PREFIX)

                val rawLabel = runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault("")
                val requestedPerms = pkgInfo.requestedPermissions?.toSet().orEmpty()
                val overlayGranted = runCatching {
                    if (appOps != null && AdwareDetectiveScanner.PERM_SYSTEM_ALERT_WINDOW in requestedPerms) {
                        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            appOps.unsafeCheckOpNoThrow(
                                AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                                appInfo.uid,
                                pkgName
                            )
                        } else {
                            @Suppress("DEPRECATION")
                            appOps.checkOpNoThrow(
                                AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW,
                                appInfo.uid,
                                pkgName
                            )
                        }
                        mode == AppOpsManager.MODE_ALLOWED
                    } else {
                        false
                    }
                }.getOrDefault(false)

                val declaresAdminReceiver = pkgInfo.receivers?.any {
                    it.permission == AdwareDetectiveScanner.PERM_BIND_DEVICE_ADMIN
                } == true

                val installerPkg = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        pm.getInstallSourceInfo(pkgName).installingPackageName
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getInstallerPackageName(pkgName)
                    }
                }.getOrNull()

                val apkSize = listOfNotNull(appInfo.sourceDir)
                    .plus(appInfo.splitSourceDirs.orEmpty())
                    .map { File(it) }
                    .filter { it.exists() }
                    .sumOf { it.length() }

                AdwareDetectiveScanner.InstalledAppSecurityProfile(
                    packageName = pkgName,
                    rawLabel = rawLabel,
                    isSystemApp = isSystemApplication(appInfo),
                    isWebApk = isWebApk,
                    hasLauncherIcon = pkgName in launcherPackages,
                    requestedPermissions = requestedPerms,
                    hasOverlayPermissionGranted = overlayGranted,
                    isDeviceAdmin = pkgName in activeAdminPackages || declaresAdminReceiver,
                    installerPackage = installerPkg,
                    apkSizeBytes = apkSize
                )
            }

            val detective = AdwareDetectiveScanner()
            val suspects = detective.auditApps(profiles)

            val timeline = if (hasUsageStatsAccess(context)) {
                val now = System.currentTimeMillis()
                val start = now - windowMinutes * 60_000L
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                val rawEvents = mutableListOf<AdwareDetectiveScanner.RawForegroundEvent>()
                if (usm != null) {
                    val events = usm.queryEvents(start, now)
                    val cursor = UsageEvents.Event()
                    while (events != null && events.hasNextEvent()) {
                        events.getNextEvent(cursor)
                        val isForeground = cursor.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                        if (isForeground && !cursor.packageName.isNullOrBlank()) {
                            rawEvents += AdwareDetectiveScanner.RawForegroundEvent(
                                packageName = cursor.packageName,
                                className = cursor.className,
                                timestampEpochMs = cursor.timeStamp
                            )
                        }
                    }
                }
                detective.buildRecentPopupTimeline(
                    rawEvents = rawEvents,
                    profilesByPackage = profiles.associateBy { it.packageName },
                    windowStartEpochMs = start
                )
            } else {
                emptyList()
            }

            suspects to timeline
        }.getOrDefault(emptyList<AdwareSuspectEntry>() to emptyList())
    }

    fun sanitizeClipboard(context: Context): ClipboardSanitizer.SanitizeResult? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        val rawText = clip.getItemAt(0)?.coerceToText(context)?.toString() ?: return null
        val result = ClipboardSanitizer.sanitizeText(rawText)
        if (result.wasModified) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Clean URL", result.cleanedText))
        }
        return result
    }

    fun wipeClipboard(context: Context): Boolean {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                clipboard.clearPrimaryClip()
            } else {
                clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
            }
            true
        }.getOrDefault(false)
    }

    fun inspectImageUriMetadata(context: Context, sourceUri: Uri): Result<Pair<String, PrivacyScrubber.MetadataInspection>> {
        return runCatching {
            val displayName = resolveDisplayName(context, sourceUri)
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Unable to read selected image")
            displayName to PrivacyScrubber.inspect(bytes)
        }
    }

    fun scrubImageUriToShareIntent(context: Context, sourceUri: Uri): Result<Pair<Intent, String>> {
        return runCatching {
            val rawBytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Could not read source image")
            val result = PrivacyScrubber.scrubBytes(rawBytes)
            val (ext, mimeType) = when (result.format) {
                PrivacyScrubber.ImageContainerFormat.JPEG -> "jpg" to "image/jpeg"
                PrivacyScrubber.ImageContainerFormat.PNG -> "png" to "image/png"
                PrivacyScrubber.ImageContainerFormat.WEBP -> "webp" to "image/webp"
                PrivacyScrubber.ImageContainerFormat.UNSUPPORTED -> error("Unsupported image format")
            }

            val cleanDir = File(context.cacheDir, "shared_clean").apply { mkdirs() }
            // Prune cached scrubbed files older than 24 hours
            val cutoff = System.currentTimeMillis() - 86_400_000L
            cleanDir.listFiles()?.forEach { old ->
                if (old.lastModified() < cutoff) old.delete()
            }

            val cleanFile = File(cleanDir, "clean_${System.currentTimeMillis()}.$ext")
            cleanFile.writeBytes(result.cleanedBytes)

            val cleanUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                cleanFile
            )

            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, cleanUri)
                clipData = ClipData.newRawUri("Cleaned Image", cleanUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, "Share Clean Photo (EXIF Removed)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            val summary = if (result.strippedByteCount > 0) {
                "Stripped ${ByteFormatter.format(result.strippedByteCount.toLong())} of metadata (${
                    result.strippedFields.joinToString().ifBlank { "EXIF/GPS" }
                })"
            } else {
                "Verified clean — zero EXIF or GPS metadata present"
            }

            chooser to summary
        }
    }

    fun manageAllFilesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.packageName, null)
            )
        }
    }

    fun notificationListenerSettingsIntent(): Intent {
        return Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun usageAccessSettingsIntent(): Intent {
        return Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun websiteChannelKillSwitchIntent(
        context: Context,
        browserPackage: String,
        channelId: String?
    ): Intent {
        if (!channelId.isNullOrBlank()) {
            val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, browserPackage)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (channelIntent.resolveActivity(context.packageManager) != null) {
                return channelIntent
            }
        }
        return Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, browserPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun appDetailsSettingsIntent(packageName: String): Intent {
        return Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun uninstallPackageIntent(packageName: String): Intent {
        return Intent(
            Intent.ACTION_DELETE,
            Uri.fromParts("package", packageName, null)
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    private fun queryInstalledPackages(pm: PackageManager, flags: Int): List<PackageInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(flags.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getInstalledPackages(flags)
        }
    }

    private fun isSystemApplication(appInfo: ApplicationInfo): Boolean {
        return (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment ?: "selected_photo"
    }
}
