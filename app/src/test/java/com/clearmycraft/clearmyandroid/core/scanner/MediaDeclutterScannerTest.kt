package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import kotlin.random.Random

class MediaDeclutterScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `3-stage SHA-256 deduplicator groups large exact matches and keeps oldest original unchecked`() {
        val root = tempFolder.newFolder("storage")
        val cameraDir = File(root, "DCIM/Camera").apply { mkdirs() }
        val downloadDir = File(root, "Download").apply { mkdirs() }

        // 72 KB payload exercises Stage 1 (size), Stage 2 (16 KB head + 16 KB tail), and Stage 3 (full SHA-256)
        val payload = Random(42).nextBytes(72 * 1024)

        val oldestOriginal = File(cameraDir, "IMG_001.jpg").apply {
            writeBytes(payload)
            setLastModified(1_700_000_000_000L)
        }
        val copyOne = File(downloadDir, "IMG_001_copy.jpg").apply {
            writeBytes(payload)
            setLastModified(1_700_050_000_000L)
        }
        val copyTwo = File(downloadDir, "IMG_001_copy2.jpg").apply {
            writeBytes(payload)
            setLastModified(1_700_090_000_000L)
        }

        val scanner = MediaDeclutterScanner(minDuplicateBytes = 1024L)
        val items = scanner.scanDuplicateItems(root)

        assertEquals(3, items.size)
        val originalItem = items.first { it.path == oldestOriginal.absolutePath }
        val dupItems = items.filter { it.path == copyOne.absolutePath || it.path == copyTwo.absolutePath }

        assertFalse("Oldest original must be unchecked by default", originalItem.checkedByDefault)
        assertEquals("Original (Kept)", originalItem.badge)
        assertEquals(2, dupItems.size)
        assertTrue("Duplicate copies must be checked by default", dupItems.all { it.checkedByDefault })
    }

    @Test
    fun `3-stage deduplicator rejects same-size files sharing head and tail 16KB when middle bytes differ`() {
        val root = tempFolder.newFolder("storage_collision")
        val dir = File(root, "Download").apply { mkdirs() }

        val baseBytes = ByteArray(64 * 1024) { (it % 251).toByte() }
        val alteredMiddleBytes = baseBytes.copyOf().also {
            // Byte at 32 KB is outside both the first 16 KB head and last 16 KB tail!
            it[32 * 1024] = (it[32 * 1024].toInt() xor 0x5A).toByte()
        }

        val fileA = File(dir, "clipA.bin").apply { writeBytes(baseBytes) }
        val fileB = File(dir, "clipB.bin").apply { writeBytes(alteredMiddleBytes) }

        // Confirm Stage 2 partial digest collides as intended, while Stage 3 full SHA-256 separates them
        assertEquals(
            MediaDeclutterScanner.partialHeadTailSha256(fileA),
            MediaDeclutterScanner.partialHeadTailSha256(fileB)
        )

        val scanner = MediaDeclutterScanner(minDuplicateBytes = 1024L)
        val groups = scanner.findExactDuplicateGroups(root)
        assertTrue("Files differing in middle bytes must never be grouped as exact duplicates", groups.isEmpty())
    }

    @Test
    fun `copies that apps keep for themselves are not offered`() {
        val root = tempFolder.newFolder("app_copies")
        val payload = Random(7).nextBytes(8 * 1024)
        listOf(
            "Pictures/holiday.jpg",
            "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images/IMG-1.jpg",
            "Pictures/.app_store/holiday.jpg"
        ).forEach { path ->
            File(root, path).apply {
                parentFile.mkdirs()
                writeBytes(payload)
            }
        }

        assertTrue(MediaDeclutterScanner(minDuplicateBytes = 1024L).scanDuplicateItems(root).isEmpty())
    }

    @Test
    fun `detects oversized videos and aged screenshots`() {
        val root = tempFolder.newFolder("media_clutter")
        val movies = File(root, "Movies").apply { mkdirs() }
        val screenshots = File(root, "Pictures/Screenshots").apply { mkdirs() }
        val fixedNow = 1_800_000_000_000L

        File(movies, "big_clip.mp4").writeBytes(ByteArray(4096))
        File(movies, "tiny_clip.mp4").writeBytes(ByteArray(512))

        File(screenshots, "old_capture.png").apply {
            writeBytes(ByteArray(1024))
            setLastModified(fixedNow - 30L * 86_400_000L)
        }
        File(screenshots, "fresh_capture.png").apply {
            writeBytes(ByteArray(1024))
            setLastModified(fixedNow - 1_000L)
        }

        val scanner = MediaDeclutterScanner(
            minDuplicateBytes = 100_000L,
            largeVideoThresholdBytes = 2048L,
            screenshotMinAgeMs = 7L * 86_400_000L,
            clockMs = { fixedNow }
        )
        val results = scanner.scan(root)

        val videos = results.filter { it.category == CleanupCategory.LARGE_VIDEOS }
        val shots = results.filter { it.category == CleanupCategory.SCREENSHOTS }

        assertEquals(1, videos.size)
        assertEquals("big_clip.mp4", videos.first().title)
        assertEquals(1, shots.size)
        assertEquals("old_capture.png", shots.first().title)
    }
}
