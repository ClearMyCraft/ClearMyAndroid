package com.clearmycraft.clearmyandroid.core.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CacheLabelSafetyGuardAndScheduleTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `CacheLabelSafetyGuard allows Clear cache and hard-blocks Clear data Clear storage and destructive buttons`() {
        // Exact safe Clear Cache variants
        assertTrue(CacheLabelSafetyGuard.isSafeClearCacheAction("Clear cache"))
        assertTrue(CacheLabelSafetyGuard.isSafeClearCacheAction("  CLEAR CACHE  "))
        assertTrue(CacheLabelSafetyGuard.isSafeClearCacheAction(null, "Clear cache"))

        // Hard-blocked destructive or ambiguous labels
        val forbiddenLabels = listOf(
            "Clear data",
            "Clear storage",
            "Clear all data",
            "Clear user data",
            "Clear cache and data",
            "Manage space",
            "Manage storage",
            "Uninstall",
            "Force stop",
            "Reset app preferences",
            "Delete app data",
            "Disable",
            "Remove",
            "Archive",
            "Permissions",
            "Notifications",
            "Battery",
            ""
        )

        for (label in forbiddenLabels) {
            assertFalse(
                "Destructive label '$label' MUST be blocked by CacheLabelSafetyGuard",
                CacheLabelSafetyGuard.isSafeClearCacheAction(label)
            )
            assertFalse(
                "Destructive contentDescription '$label' MUST block even if text says Clear cache",
                CacheLabelSafetyGuard.isSafeClearCacheAction("Clear cache", label.ifEmpty { "Clear data" })
            )
        }

        // Storage submenu navigation guard
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Storage & cache"))
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Storage"))
        assertFalse(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Clear storage"))
        assertFalse(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Manage storage"))
    }

    @Test
    fun `PreviewScheduleStore persists cadence threshold and evaluates low-storage alerts`() {
        val file = File(tempFolder.root, "schedule_config.json")
        val store = PreviewScheduleStore(file)
        store.updatePreferences(ScanScheduleCadence.WEEKLY, LowStorageThreshold.GB_20)
        store.recordPreviewResult(
            reclaimableBytes = 2L * 1024 * 1024 * 1024,
            freeBytes = 8L * 1024 * 1024 * 1024,
            totalBytes = 128L * 1024 * 1024 * 1024,
            timestampEpochMs = 1_780_000_000_000L
        )

        val reloaded = PreviewScheduleStore(file).read()
        assertEquals(ScanScheduleCadence.WEEKLY, reloaded.cadence)
        assertEquals(LowStorageThreshold.GB_20, reloaded.lowStorageThreshold)
        assertEquals(8L * 1024 * 1024 * 1024, reloaded.lastFreeBytes)

        // 8 GB free < 20 GB threshold -> triggers low-storage alert!
        val lowAlert = PreviewScheduleStore.evaluateAlert(
            reclaimableBytes = reloaded.lastPreviewReclaimableBytes,
            freeBytes = reloaded.lastFreeBytes,
            threshold = reloaded.lowStorageThreshold
        )
        assertTrue(lowAlert.shouldNotify)
        assertTrue(lowAlert.isLowStorageAlert)

        // 40 GB free >= 20 GB threshold and tiny reclaimable -> silent
        val healthy = PreviewScheduleStore.evaluateAlert(
            reclaimableBytes = 5L * 1024 * 1024,
            freeBytes = 40L * 1024 * 1024 * 1024,
            threshold = LowStorageThreshold.GB_20
        )
        assertFalse(healthy.shouldNotify)
    }
}
