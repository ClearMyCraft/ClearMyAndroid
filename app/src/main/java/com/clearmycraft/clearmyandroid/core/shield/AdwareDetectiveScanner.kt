package com.clearmycraft.clearmyandroid.core.shield

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.AdwareSuspectEntry
import com.clearmycraft.clearmyandroid.core.model.ForegroundPopupEvent
import com.clearmycraft.clearmyandroid.localization.AppStrings

/**
 * "Who Just Popped Up That Ad?" Mystery Pop-Up Adware Detective.
 * Audits user-installed apps for stealth adware behaviors (`SYSTEM_ALERT_WINDOW`,
 * `USE_FULL_SCREEN_INTENT`, `BIND_DEVICE_ADMIN`, blank/invisible app labels, hidden
 * launcher-less APKs, and untrusted sideload origins) and enriches recent UsageStats
 * foreground events so mystery pop-up culprits stand out immediately.
 */
class AdwareDetectiveScanner(
    private val minimumSuspectScore: Int = 25,
    private val selfPackagePrefixes: Set<String> = setOf("com.clearmycraft.clearmyandroid"),
    private val strings: AppStrings = AppStrings.DefaultEnglish
) {

    data class InstalledAppSecurityProfile(
        val packageName: String,
        val rawLabel: String,
        val isSystemApp: Boolean,
        val isWebApk: Boolean = false,
        val hasLauncherIcon: Boolean,
        val requestedPermissions: Set<String>,
        val hasOverlayPermissionGranted: Boolean = false,
        val isDeviceAdmin: Boolean = false,
        val installerPackage: String? = null,
        val apkSizeBytes: Long = 0L
    )

    data class RawForegroundEvent(
        val packageName: String,
        val className: String?,
        val timestampEpochMs: Long
    )

    fun auditApps(profiles: List<InstalledAppSecurityProfile>): List<AdwareSuspectEntry> {
        val suspects = mutableListOf<AdwareSuspectEntry>()

        for (profile in profiles) {
            if (profile.isSystemApp || profile.isWebApk) continue
            if (selfPackagePrefixes.any { profile.packageName.startsWith(it) }) continue

            val evaluation = evaluateProfile(profile)
            if (evaluation.riskScore >= minimumSuspectScore) {
                suspects += evaluation
            }
        }

        return suspects.sortedWith(
            compareByDescending<AdwareSuspectEntry> { it.riskScore }
                .thenByDescending { it.apkSizeBytes }
        )
    }

    fun evaluateProfile(profile: InstalledAppSecurityProfile): AdwareSuspectEntry {
        var score = 0
        val canonicalReasons = mutableListOf<String>()

        val strippedInvisible = profile.rawLabel.replace(INVISIBLE_CHARS_REGEX, "").trim()
        val hasBlankLabel = strippedInvisible.isEmpty()
        if (hasBlankLabel) {
            score += 45
            canonicalReasons += "Blank or invisible app name"
        }

        if (!profile.hasLauncherIcon) {
            score += 40
            canonicalReasons += "Hidden from app drawer (no launcher icon)"
        }

        val declaresOverlay = PERM_SYSTEM_ALERT_WINDOW in profile.requestedPermissions ||
            profile.hasOverlayPermissionGranted
        if (declaresOverlay) {
            score += if (profile.hasOverlayPermissionGranted) 32 else 22
            canonicalReasons += if (profile.hasOverlayPermissionGranted) {
                "Active Draw-Over-Apps pop-up permission"
            } else {
                "Requests Draw-Over-Apps overlay (SYSTEM_ALERT_WINDOW)"
            }
        }

        val usesFullScreen = PERM_USE_FULL_SCREEN_INTENT in profile.requestedPermissions
        if (usesFullScreen) {
            score += 20
            canonicalReasons += "Full-screen lock-screen pop-up intent"
        }

        if (profile.isDeviceAdmin) {
            score += 30
            canonicalReasons += "Device Admin privilege (can block uninstall)"
        }

        val installerLower = profile.installerPackage?.trim()?.lowercase()
        val isSideloaded = installerLower == null || installerLower !in TRUSTED_INSTALLER_PACKAGES
        if (isSideloaded) {
            score += 18
            canonicalReasons += "Sideloaded outside verified app stores"
        }

        val displayLabel = if (hasBlankLabel) {
            strings.get(R.string.adware_unnamed_apk_format, "adware_unnamed_apk_format", profile.packageName)
        } else {
            strippedInvisible
        }

        val localizedReasons = canonicalReasons.map { strings.localizeAdwareReason(it) }

        return AdwareSuspectEntry(
            packageName = profile.packageName,
            displayLabel = displayLabel,
            hasBlankOrInvisibleLabel = hasBlankLabel,
            hasLauncherIcon = profile.hasLauncherIcon,
            canDrawOverlays = declaresOverlay,
            usesFullScreenIntent = usesFullScreen,
            isDeviceAdmin = profile.isDeviceAdmin,
            isSideloaded = isSideloaded,
            installerPackage = profile.installerPackage,
            riskScore = score.coerceIn(0, 100),
            riskReasons = localizedReasons,
            apkSizeBytes = profile.apkSizeBytes,
            hasOverlayPermissionGranted = profile.hasOverlayPermissionGranted,
            canonicalReasons = canonicalReasons
        )
    }

    fun buildRecentPopupTimeline(
        rawEvents: List<RawForegroundEvent>,
        profilesByPackage: Map<String, InstalledAppSecurityProfile>,
        windowStartEpochMs: Long
    ): List<ForegroundPopupEvent> {
        val evaluatedCache = profilesByPackage.mapValues { (_, prof) -> evaluateProfile(prof) }

        return rawEvents
            .filter { evt ->
                evt.timestampEpochMs >= windowStartEpochMs &&
                    selfPackagePrefixes.none { evt.packageName.startsWith(it) }
            }
            .sortedByDescending { it.timestampEpochMs }
            .distinctBy { "${it.packageName}|${it.timestampEpochMs / 10_000L}" }
            .take(25)
            .map { evt ->
                val evaluated = evaluatedCache[evt.packageName]
                val canonicalTop = evaluated?.canonicalReasons?.take(2).orEmpty()
                ForegroundPopupEvent(
                    packageName = evt.packageName,
                    appLabel = evaluated?.displayLabel ?: evt.packageName.substringAfterLast('.'),
                    className = evt.className,
                    timestampEpochMs = evt.timestampEpochMs,
                    riskScore = evaluated?.riskScore ?: 0,
                    riskBadges = evaluated?.riskReasons?.take(2).orEmpty(),
                    hasBlankOrInvisibleLabel = evaluated?.hasBlankOrInvisibleLabel == true,
                    canonicalBadges = canonicalTop
                )
            }
    }

    companion object {
        const val PERM_SYSTEM_ALERT_WINDOW = "android.permission.SYSTEM_ALERT_WINDOW"
        const val PERM_USE_FULL_SCREEN_INTENT = "android.permission.USE_FULL_SCREEN_INTENT"
        const val PERM_BIND_DEVICE_ADMIN = "android.permission.BIND_DEVICE_ADMIN"

        private val INVISIBLE_CHARS_REGEX = Regex("[\\s\\u200B-\\u200F\\u202A-\\u202E\\u2060\\u2800\\uFEFF]+")

        val TRUSTED_INSTALLER_PACKAGES = setOf(
            "com.android.vending",
            "org.fdroid.fdroid",
            "org.fdroid.basic",
            "com.looker.droidify",
            "com.machiav3lli.fdroid",
            "com.aurora.store",
            "com.sec.android.app.samsungapps",
            "com.amazon.venezia",
            "dev.imranr.obtainium"
        )
    }
}
