package com.clearmycraft.clearmyandroid.core.shield

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdwareDetectiveScannerTest {

    @Test
    fun `flags stealth blank-label hidden-launcher overlay sideloaded adware while sparing normal store apps`() {
        val scanner = AdwareDetectiveScanner()
        val profiles = listOf(
            // Stealth ghost pop-up adware APK
            AdwareDetectiveScanner.InstalledAppSecurityProfile(
                packageName = "com.ghost.overlay.popup",
                rawLabel = "\u200B   \uFEFF", // zero-width invisible label!
                isSystemApp = false,
                hasLauncherIcon = false,
                requestedPermissions = setOf(
                    AdwareDetectiveScanner.PERM_SYSTEM_ALERT_WINDOW,
                    AdwareDetectiveScanner.PERM_USE_FULL_SCREEN_INTENT
                ),
                hasOverlayPermissionGranted = true,
                isDeviceAdmin = true,
                installerPackage = null,
                apkSizeBytes = 15_000_000L
            ),
            // Legitimate F-Droid / Play Store app
            AdwareDetectiveScanner.InstalledAppSecurityProfile(
                packageName = "org.videolan.vlc",
                rawLabel = "VLC",
                isSystemApp = false,
                hasLauncherIcon = true,
                requestedPermissions = emptySet(),
                installerPackage = "org.fdroid.fdroid",
                apkSizeBytes = 45_000_000L
            )
        )

        val suspects = scanner.auditApps(profiles)
        assertEquals(1, suspects.size)
        val culprit = suspects.single()
        assertEquals("com.ghost.overlay.popup", culprit.packageName)
        assertTrue(culprit.hasBlankOrInvisibleLabel)
        assertEquals(100, culprit.riskScore)

        val now = 1_770_000_000_000L
        val timeline = scanner.buildRecentPopupTimeline(
            rawEvents = listOf(
                AdwareDetectiveScanner.RawForegroundEvent(
                    packageName = "com.ghost.overlay.popup",
                    className = "com.adnet.FullScreenAdActivity",
                    timestampEpochMs = now - 45_000L
                )
            ),
            profilesByPackage = profiles.associateBy { it.packageName },
            windowStartEpochMs = now - 30 * 60_000L
        )
        assertEquals(1, timeline.size)
        assertEquals(100, timeline.first().riskScore)
    }
}
