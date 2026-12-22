package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class MessagingAndPerceptualScannerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `MessagingCleanerScanner isolates Sent copies and hidden Statuses without touching received personal photos`() {
        val root = tempFolder.newFolder("chat_storage")

        // Received personal photo in WhatsApp Images root -> MUST NEVER BE FLAGGED
        val receivedPhotoDir = File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Images").apply {
            mkdirs()
            File(this, "IMG-20261101-WA0001.jpg").writeBytes(ByteArray(8192))
        }

        // Sent files -> listed, never selected: a photo taken inside the chat app exists only there
        val sentDir = File(receivedPhotoDir, "Sent").apply {
            mkdirs()
            File(this, ".nomedia").writeBytes(ByteArray(0))
            File(this, "IMG-20261101-WA0002.jpg").writeBytes(ByteArray(4096))
        }

        // Hidden .Statuses cache -> MUST be flagged & checkedByDefault = true
        val statusesDir = File(root, "Android/media/com.whatsapp/WhatsApp/Media/.Statuses").apply {
            mkdirs()
            File(this, "status_clip.mp4").writeBytes(ByteArray(6144))
        }

        // Voice notes -> MUST be flagged & checkedByDefault = false (opt-in)
        val voiceDir = File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/202644").apply {
            mkdirs()
            File(this, "PTT-20261101.opus").writeBytes(ByteArray(2048))
        }

        // Large chat video -> opt-in checkedByDefault = false
        val largeChatVideo = File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/VID-BIG.mp4").apply {
            parentFile.mkdirs()
            writeBytes(ByteArray(5000))
        }

        val items = MessagingCleanerScanner(minLargeChatVideoBytes = 4000L).scan(root)

        // Ensure received personal photo folder/file is NEVER touched
        assertFalse(items.any { it.path == receivedPhotoDir.absolutePath })
        assertFalse(items.any { it.title == "IMG-20261101-WA0001.jpg" })

        val sentItem = items.first { it.path == sentDir.absolutePath }
        assertFalse(sentItem.checkedByDefault)
        assertEquals(4096L, sentItem.sizeBytes)

        val statusItem = items.first { it.path == statusesDir.absolutePath }
        assertTrue(statusItem.checkedByDefault)

        val voiceRoot = File(root, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes").absolutePath
        val voiceItem = items.first { it.path == voiceRoot }
        assertFalse(voiceItem.checkedByDefault)
        assertTrue(voiceDir.exists())

        val videoItem = items.first { it.path == largeChatVideo.absolutePath }
        assertFalse(videoItem.checkedByDefault)
    }

    @Test
    fun `PerceptualHasher dHash clusters burst frames preserves sharpest shot and flags blurry photos`() {
        val root = tempFolder.newFolder("camera_storage")
        val camera = File(root, "DCIM/Camera").apply { mkdirs() }

        val sharpBurstFile = File(camera, "BURST_01_SHARP.jpg").apply {
            writeBytes(ByteArray(1200) { 1 })
            setLastModified(1_760_000_001_000L)
        }
        val softBurstFile = File(camera, "BURST_02_SOFT.jpg").apply {
            writeBytes(ByteArray(1100) { 2 })
            setLastModified(1_760_000_002_000L)
        }
        val blurryStandaloneFile = File(camera, "NIGHT_BLURRY.jpg").apply {
            writeBytes(ByteArray(1300) { 3 })
            setLastModified(1_760_050_000_000L)
        }

        // Build synthetic 64x64 luminance matrices:
        // 1. Sharp burst: horizontal gradient + crisp high-frequency checkerboard edge overlay
        val sharpMatrix = PerceptualHasher.GrayscaleMatrix(
            width = 64,
            height = 64,
            luma = IntArray(64 * 64) { idx ->
                val x = idx % 64
                val y = idx / 64
                val base = (x * 3).coerceIn(0, 200)
                val crispDetail = if ((x + y) % 2 == 0) 45 else 0
                base + crispDetail
            }
        )
        // 2. Soft burst: same horizontal gradient (identical/near-identical dHash!) without crisp detail
        val softBurstMatrix = PerceptualHasher.GrayscaleMatrix(
            width = 64,
            height = 64,
            luma = IntArray(64 * 64) { idx ->
                val x = idx % 64
                (x * 3 + 22).coerceIn(0, 245)
            }
        )
        // 3. Standalone out-of-focus blurry image with opposite vertical-only wash (far dHash + near-zero Laplacian)
        val blurryMatrix = PerceptualHasher.GrayscaleMatrix(
            width = 64,
            height = 64,
            luma = IntArray(64 * 64) { idx ->
                val y = idx / 64
                100 + (y / 8)
            }
        )

        val sharpVar = PerceptualHasher.computeLaplacianVariance(sharpMatrix)
        val blurryVar = PerceptualHasher.computeLaplacianVariance(blurryMatrix)
        assertTrue("Sharp image must have much higher Laplacian variance than blurred image", sharpVar > 500.0)
        assertTrue("Blurry image must have very low Laplacian variance", blurryVar < 10.0)

        val dist = PerceptualHasher.hammingDistance(
            PerceptualHasher.computeDHash64(sharpMatrix),
            PerceptualHasher.computeDHash64(softBurstMatrix)
        )
        assertTrue("Burst frames of same gradient must have tiny dHash Hamming distance", dist <= 4)

        val loader = PerceptualHasher.ImageLuminanceLoader { file ->
            when (file.name) {
                sharpBurstFile.name -> sharpMatrix
                softBurstFile.name -> softBurstMatrix
                blurryStandaloneFile.name -> blurryMatrix
                else -> null
            }
        }

        val declutter = MediaDeclutterScanner(
            minDuplicateBytes = 999_999L,
            blurVarianceThreshold = 45.0,
            luminanceLoader = loader
        )
        val findings = declutter.scanSimilarAndBlurryPhotos(root)

        val burstItems = findings.filter { it.category == CleanupCategory.SIMILAR_BURSTS }
        assertEquals(2, burstItems.size)
        val bestItem = burstItems.first { it.path == sharpBurstFile.absolutePath }
        val altItem = burstItems.first { it.path == softBurstFile.absolutePath }
        assertFalse("Sharpest burst photo must be preserved unchecked", bestItem.checkedByDefault)
        assertEquals("Best Shot (Kept)", bestItem.badge)
        assertTrue("Softer burst duplicate should be checked", altItem.checkedByDefault)

        val blurItems = findings.filter { it.category == CleanupCategory.BLURRY_PHOTOS }
        assertEquals(1, blurItems.size)
        assertEquals(blurryStandaloneFile.absolutePath, blurItems.single().path)
    }

    @Test
    fun `photos that look alike but were taken minutes apart are not selected`() {
        val root = tempFolder.newFolder("document_photos")
        val camera = File(root, "DCIM/Camera").apply { mkdirs() }
        listOf("PAGE_1.jpg" to 1_760_000_000_000L, "PAGE_2.jpg" to 1_760_000_120_000L).forEach { (name, takenAt) ->
            File(camera, name).apply {
                writeBytes(ByteArray(1200) { 1 })
                setLastModified(takenAt)
            }
        }
        val page = PerceptualHasher.GrayscaleMatrix(
            width = 64,
            height = 64,
            luma = IntArray(64 * 64) { idx -> (idx % 64) * 3 + if ((idx % 64 + idx / 64) % 2 == 0) 45 else 0 }
        )

        val similar = MediaDeclutterScanner(
            minDuplicateBytes = 999_999L,
            luminanceLoader = PerceptualHasher.ImageLuminanceLoader { page }
        ).scanSimilarAndBlurryPhotos(root).filter { it.category == CleanupCategory.SIMILAR_BURSTS }

        assertEquals(2, similar.size)
        assertFalse(similar.any { it.checkedByDefault })
    }
}
