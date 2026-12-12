package com.clearmycraft.clearmyandroid.core.platform

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.clearmycraft.clearmyandroid.core.model.ApkArchiveMeta
import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import com.clearmycraft.clearmyandroid.core.scanner.ApkMetadataReader
import com.clearmycraft.clearmyandroid.core.scanner.InstalledPackagesProvider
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
            val rawPackages: List<PackageInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledPackages(PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledPackages(0)
            }
            rawPackages.mapNotNull { info ->
                val appInfo = info.applicationInfo ?: return@mapNotNull null
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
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
}
