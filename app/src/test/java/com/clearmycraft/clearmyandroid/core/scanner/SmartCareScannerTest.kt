package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.ApkArchiveMeta
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.InstalledPackageMeta
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SmartCareScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `classifies APK installers into Already Installed, Outdated Version, and Standalone`() {
        val root = tempFolder.newFolder("apk_storage")
        val downloadDir = File(root, "Download").apply { mkdirs() }

        val sameVerApk = File(downloadDir, "vlc_363.apk").apply { writeBytes(ByteArray(2048)) }
        val oldVerApk = File(downloadDir, "telegram_old.apk").apply { writeBytes(ByteArray(3072)) }
        val standaloneApk = File(downloadDir, "new_tool.apk").apply { writeBytes(ByteArray(4096)) }

        val archiveReader = ApkMetadataReader { file ->
            when (file.name) {
                "vlc_363.apk" -> ApkArchiveMeta("org.videolan.vlc", "VLC", 363L, "3.6.3")
                "telegram_old.apk" -> ApkArchiveMeta("org.telegram.messenger", "Telegram", 1000L, "10.0")
                "new_tool.apk" -> ApkArchiveMeta("org.fdroid.fdroid", "F-Droid", 1020050L, "1.20")
                else -> null
            }
        }

        val installedProvider = InstalledPackagesProvider {
            mapOf(
                "org.videolan.vlc" to InstalledPackageMeta("org.videolan.vlc", "VLC", 363L, "3.6.3"),
                "org.telegram.messenger" to InstalledPackageMeta("org.telegram.messenger", "Telegram", 1160L, "11.6")
            )
        }

        val scanner = SmartCareScanner(archiveReader, installedProvider)
        val apks = scanner.scanApkInstallers(root)
        assertEquals(3, apks.size)

        val sameItem = apks.first { it.path == sameVerApk.absolutePath }
        val oldItem = apks.first { it.path == oldVerApk.absolutePath }
        val standaloneItem = apks.first { it.path == standaloneApk.absolutePath }

        assertEquals("Already Installed", sameItem.badge)
        assertTrue(sameItem.checkedByDefault)

        assertEquals("Outdated Version", oldItem.badge)
        assertTrue(oldItem.checkedByDefault)

        assertEquals("Standalone APK", standaloneItem.badge)
        assertFalse("Standalone uninstalled APKs should stay unchecked by default", standaloneItem.checkedByDefault)
    }

    @Test
    fun `bottom-up empty folder pruner detects cascading empty trees while skipping protected roots`() {
        val root = tempFolder.newFolder("empty_test")

        // Cascading empty tree inside Download -> should report OldExport as 3 nested empty folders
        val oldExport = File(root, "Download/OldExport")
        File(oldExport, "2024/temp").mkdirs()

        // Non-empty sibling inside Download -> must NOT be reported
        File(root, "Download/Active").apply {
            mkdirs()
            File(this, "keep.pdf").writeBytes(ByteArray(128))
        }

        // Protected system roots -> must NEVER be pruned even when empty
        File(root, "Android/data/com.example.app/cache").mkdirs()
        File(root, "Android/obb/com.example.game").mkdirs()
        File(root, "DCIM/Camera").mkdirs()
        // Empty standard top-level directory itself -> must NEVER be deleted
        File(root, "Movies").mkdirs()

        val emptyItems = SmartCareScanner().scanEmptyDirectories(root)
        assertEquals(1, emptyItems.size)
        assertEquals(oldExport.absolutePath, emptyItems.first().path)
        assertEquals("3 Empty Dirs", emptyItems.first().badge)
    }

    @Test
    fun `detects thumbnail caches logs and crash dumps`() {
        val root = tempFolder.newFolder("junk_test")
        File(root, "DCIM/.thumbnails").apply {
            mkdirs()
            File(this, "thumb1.jpg").writeBytes(ByteArray(2048))
            File(this, "thumb2.jpg").writeBytes(ByteArray(2048))
        }
        File(root, "Download").apply {
            mkdirs()
            File(this, "app_trace.log").writeBytes(ByteArray(1024))
            File(this, "crash_renderer.dmp").writeBytes(ByteArray(4096))
            File(this, "important_document.pdf").writeBytes(ByteArray(8192))
        }

        val items = SmartCareScanner().scanExpendableJunk(root)
        assertEquals(3, items.size)
        assertTrue(items.all { it.category == CleanupCategory.EXPENDABLE_JUNK })
        assertFalse(items.any { it.title == "important_document.pdf" })
    }
}
