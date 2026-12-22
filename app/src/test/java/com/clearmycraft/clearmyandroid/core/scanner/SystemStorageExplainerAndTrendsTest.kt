package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.StorageOverview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SystemStorageExplainerAndTrendsTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `SystemStorageExplainer decomposes Other storage and detects lingering trashed MediaStore bug`() {
        val root = tempFolder.newFolder("bug_storage")
        val fixedNow = 1_780_000_000_000L

        // Lingering .trashed-* file older than 30 days -> must be detected!
        val expiredTrashed = File(root, "DCIM/Camera/.trashed-1700000000-VID_old.mp4").apply {
            parentFile.mkdirs()
            writeBytes(ByteArray(12_000))
            setLastModified(fixedNow - 45L * 86_400_000L)
        }

        // Fresh .trashed-* file from 1 hour ago (expiry in future) -> must NOT be flagged as bug!
        val futureEpochSec = (fixedNow / 1000L) + 25L * 86_400L
        File(root, "DCIM/Camera/.trashed-${futureEpochSec}-IMG_recent.jpg").apply {
            writeBytes(ByteArray(4_000))
            setLastModified(fixedNow - 3_600_000L)
        }

        // An old photo moved to the Trash yesterday: the file date says when it was taken
        File(root, "DCIM/Camera/.trashed-${futureEpochSec}-IMG_2019.jpg").apply {
            writeBytes(ByteArray(4_000))
            setLastModified(fixedNow - 900L * 86_400_000L)
        }

        // Oversized .thumbnails folder
        File(root, "DCIM/.thumbnails").apply {
            mkdirs()
            File(this, "thumbdata4").writeBytes(ByteArray(16_000))
        }

        val explainer = SystemStorageExplainer(
            oversizedThumbnailsThresholdBytes = 10_000L,
            clockMs = { fixedNow }
        )
        val (bugs, orphanItems) = explainer.detectKnownStorageBugs(root)

        assertTrue(bugs.any { it.id == "bug-mediastore-trashed" })
        assertTrue(bugs.any { it.id == "bug-oversized-thumbnails" })
        assertEquals(1, orphanItems.size)
        assertEquals(expiredTrashed.absolutePath, orphanItems.single().path)
        assertTrue(orphanItems.single().safetyReason.contains("trashed", ignoreCase = true))

        val gb = 1024L * 1024L * 1024L
        val buckets = explainer.explainOtherAndSystem(
            storageOverview = StorageOverview(totalBytes = 128 * gb, usedBytes = 92 * gb, freeBytes = 36 * gb),
            mappedSharedStorageBytes = 50 * gb,
            installedAppsApkBytes = 12 * gb,
            corpseBytes = 3 * gb,
            messagingBytes = 4 * gb,
            thumbnailAndTrashedBytes = 1 * gb
        )
        assertEquals(6, buckets.size)
        assertTrue(buckets.any { it.id == "core-os" && !it.isActionable })
        assertTrue(buckets.any { it.id == "private-caches" && it.isActionable })
        assertEquals(setOf("private-caches", "ota-ab-slots", "core-os"), buckets.filter { it.isGuess }.map { it.id }.toSet())
    }

    @Test
    fun `StorageTrendStore computes exact growth deltas across scans`() {
        val trendFile = File(tempFolder.root, "trends.json")
        val store = StorageTrendStore(trendFile)

        // First scan sets baseline (returns null delta)
        val first = store.recordBucketsAndComputeTrend(
            usedBytes = 100_000L,
            bucketBytes = mapOf("DCIM" to 60_000L, "Android" to 25_000L, "Download" to 15_000L),
            timestampEpochMs = 1_780_000_000_000L
        )
        assertNull(first)

        // Second scan on a reloaded instance computes exact growth delta
        val reloaded = StorageTrendStore(trendFile)
        val report = reloaded.recordBucketsAndComputeTrend(
            usedBytes = 118_000L,
            bucketBytes = mapOf("DCIM" to 64_000L, "Android" to 41_000L, "Download" to 13_000L),
            timestampEpochMs = 1_780_086_400_000L
        )
        assertNotNull(report)
        assertEquals(18_000L, report!!.totalUsedDeltaBytes)
        assertEquals("Android", report.fastestGrowingBuckets.first().bucketName)
        assertEquals(16_000L, report.fastestGrowingBuckets.first().deltaBytes)
    }
}
