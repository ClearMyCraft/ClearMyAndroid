package com.clearmycraft.clearmyandroid.core.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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
        // Exact safe Clear Cache variants (English)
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
    fun `a row is tapped only when all of its text says Clear cache`() {
        assertTrue(CacheLabelSafetyGuard.isSafeClickTarget(listOf(null, "Clear cache", "")))
        assertFalse(CacheLabelSafetyGuard.isSafeClickTarget(listOf("Clear cache", "Clear data")))
        assertFalse(CacheLabelSafetyGuard.isSafeClickTarget(listOf(null, "")))
    }

    @Test
    fun `a cache session ends by itself when it stalls`() {
        val start = 1_000_000L
        CacheAutomationCoordinator.startSession(listOf("com.a", "com.b"), nowMs = start)
        val firstDone = start + CacheAutomationCoordinator.STEP_TIMEOUT_MS - 1
        assertEquals("com.a", CacheAutomationCoordinator.currentSession(firstDone)?.currentPackage)

        CacheAutomationCoordinator.markCurrentPackageClearedAndAdvance(nowMs = firstDone)
        assertEquals("com.b", CacheAutomationCoordinator.currentSession(firstDone + 1)?.currentPackage)

        val stalled = firstDone + CacheAutomationCoordinator.STEP_TIMEOUT_MS
        assertNull(CacheAutomationCoordinator.currentSession(stalled))
        assertNull(CacheAutomationCoordinator.session.value)
    }

    @Test
    fun `CacheLabelSafetyGuard allows Clear cache equivalents and hard-rejects Clear data and Clear storage across all 6 languages`() {
        val safeClearCacheByLocale = mapOf(
            "en" to listOf("Clear cache", "CLEAR CACHE"),
            "es" to listOf("Borrar caché", "Borrar cache", "Limpiar caché", "Vaciar caché"),
            "de" to listOf("Cache leeren", "CACHE LEEREN"),
            "fr" to listOf("Vider le cache", "Effacer le cache"),
            "ja" to listOf("キャッシュを削除", "キャッシュを消去"),
            "zh-CN" to listOf("清除缓存", "清理缓存")
        )

        for ((locale, labels) in safeClearCacheByLocale) {
            for (safeLabel in labels) {
                assertTrue(
                    "Expected '$safeLabel' ($locale) to be allowed as safe Clear Cache action",
                    CacheLabelSafetyGuard.isSafeClearCacheAction(safeLabel)
                )
                assertTrue(
                    "Expected '$safeLabel' ($locale) in contentDescription to be allowed",
                    CacheLabelSafetyGuard.isSafeClearCacheAction(null, safeLabel)
                )
            }
        }

        val forbiddenDestructiveByLocale = mapOf(
            "en" to listOf(
                "Clear data",
                "Clear storage",
                "Manage space",
                "Uninstall",
                "Force stop",
                "Reset"
            ),
            "es" to listOf(
                "Borrar datos",
                "Eliminar datos",
                "Borrar almacenamiento",
                "Administrar espacio",
                "Gestionar almacenamiento",
                "Desinstalar",
                "Forzar detención",
                "Restablecer"
            ),
            "de" to listOf(
                "Daten löschen",
                "Speicherinhalt löschen",
                "Speicher löschen",
                "Speicher verwalten",
                "Alle Daten löschen",
                "Deinstallieren",
                "Stopp erzwingen",
                "Zurücksetzen"
            ),
            "fr" to listOf(
                "Effacer les données",
                "Supprimer les données",
                "Effacer le stockage",
                "Effacer l'espace de stockage",
                "Gérer l'espace",
                "Désinstaller",
                "Forcer l'arrêt",
                "Réinitialiser"
            ),
            "ja" to listOf(
                "データを削除",
                "データを消去",
                "ストレージを消去",
                "ストレージを削除",
                "すべてのデータを消去",
                "容量を管理",
                "アンインストール",
                "強制停止",
                "リセット"
            ),
            "zh-CN" to listOf(
                "清除数据",
                "清除存储空间",
                "清除全部数据",
                "删除数据",
                "管理空间",
                "卸载",
                "强行停止",
                "重置"
            )
        )

        for ((locale, badLabels) in forbiddenDestructiveByLocale) {
            val matchingSafeLabel = safeClearCacheByLocale.getValue(locale).first()
            for (badLabel in badLabels) {
                assertFalse(
                    "Destructive label '$badLabel' ($locale) MUST be strictly REJECTED",
                    CacheLabelSafetyGuard.isSafeClearCacheAction(badLabel)
                )
                assertFalse(
                    "Destructive contentDescription '$badLabel' ($locale) MUST block even alongside '$matchingSafeLabel'",
                    CacheLabelSafetyGuard.isSafeClearCacheAction(matchingSafeLabel, badLabel)
                )
                assertFalse(
                    "Destructive label '$badLabel' ($locale) MUST never match storage submenu navigation",
                    CacheLabelSafetyGuard.isSafeStorageSubmenuRow(badLabel)
                )
            }
        }

        // Localized Storage & Cache submenu rows pass while Clear Storage variants fail
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Almacenamiento y caché"))
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Speicher & Cache"))
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("Espace de stockage et cache"))
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("ストレージとキャッシュ"))
        assertTrue(CacheLabelSafetyGuard.isSafeStorageSubmenuRow("存储和缓存"))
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
