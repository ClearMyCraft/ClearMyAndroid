package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.privacy.MediaSqueezer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CleanupHistoryAndMediaSqueezerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `CleanupHistoryStore persists sessions and exports human-readable plain-text audit log`() {
        val historyFile = File(tempFolder.root, "cleanup_history.json")
        val store = CleanupHistoryStore(historyFile)

        store.recordSession(
            CleanupSessionRecord(
                sessionId = "sess-101",
                timestampEpochMs = 1_780_000_000_000L,
                sectionTitle = "Smart Care",
                totalBytes = 12_288L,
                items = listOf(
                    CleanedHistoryItem(
                        quarantineId = "q-alive",
                        originalPath = "/storage/emulated/0/Download/old.apk",
                        title = "old.apk",
                        sizeBytes = 8_192L
                    ),
                    CleanedHistoryItem(
                        quarantineId = "q-purged",
                        originalPath = "/storage/emulated/0/Download/trace.log",
                        title = "trace.log",
                        sizeBytes = 4_096L
                    )
                )
            )
        )

        val reloaded = CleanupHistoryStore(historyFile)
        val sessions = reloaded.listSessions()
        assertEquals(1, sessions.size)
        assertEquals(2, sessions.single().items.size)

        val txt = reloaded.formatPlainTextLog(
            sessions = sessions,
            activeQuarantineIds = setOf("q-alive")
        )
        assertTrue(txt.contains("ZERO android.permission.INTERNET"))
        assertTrue(txt.contains("/storage/emulated/0/Download/old.apk (IN_TRASH)"))
        assertTrue(txt.contains("/storage/emulated/0/Download/trace.log (PURGED_OR_RESTORED)"))
    }

    @Test
    fun `MediaSqueezer backs up untouched original in Trash Quarantine first and is 100 percent reversible`() {
        val storage = tempFolder.newFolder("photo_storage")
        val trashDir = tempFolder.newFolder("squeeze_trash")
        val quarantineManager = TrashQuarantineManager(trashDir)

        val originalRaw = ByteArray(20_000) { (it % 199).toByte() }
        val photoFile = File(storage, "PXL_48MP_Hero.jpg").apply {
            writeBytes(originalRaw)
        }

        // Deterministic pure-JVM test transcoder simulating 80% lossy compression (20 KB -> 4 KB)
        val squeezedPayload = ByteArray(4_000) { 0x42 }
        val squeezer = MediaSqueezer(
            quarantineManager = quarantineManager,
            transcoder = MediaSqueezer.PhotoTranscoder { _, _, _, _ -> squeezedPayload }
        )

        val result = squeezer.squeezePhoto(photoFile, qualityPercent = 80, preferWebp = false).getOrThrow()
        assertEquals(20_000L, result.beforeBytes)
        assertEquals(4_000L, result.afterBytes)
        assertEquals(80, result.savedPercent)
        assertArrayEquals(squeezedPayload, photoFile.readBytes())

        // Verify original untouched bytes live inside .ClearMyTrash and can be restored!
        assertEquals(1, quarantineManager.listEntries().size)
        photoFile.delete() // clear squeezed version to restore original directly into place
        val restored = quarantineManager.restore(result.quarantineEntryId).getOrThrow()
        assertEquals(photoFile.absolutePath, restored.absolutePath)
        assertArrayEquals(originalRaw, photoFile.readBytes())
    }

    @Test
    fun `a squeezed photo keeps its date and never replaces another photo`() {
        val storage = tempFolder.newFolder("webp_storage")
        val photo = File(storage, "IMG_1.jpg").apply {
            writeBytes(ByteArray(20_000))
            setLastModified(1_700_000_000_000L)
        }
        val other = File(storage, "IMG_1.webp").apply { writeText("another photo") }

        val result = squeezer(tempFolder.newFolder("webp_trash"), ByteArray(4_000))
            .squeezePhoto(photo, preferWebp = true).getOrThrow()

        assertEquals("IMG_1 (1).webp", result.outputFile.name)
        assertEquals(1_700_000_000_000L, result.outputFile.lastModified())
        assertEquals("another photo", other.readText())
    }

    @Test
    fun `a photo that would hardly shrink stays exactly as it was`() {
        val storage = tempFolder.newFolder("small_gain")
        val trash = tempFolder.newFolder("small_gain_trash")
        val photo = File(storage, "IMG_2.jpg").apply { writeBytes(ByteArray(20_000) { 5 }) }

        assertTrue(squeezer(trash, ByteArray(19_500)).squeezePhoto(photo).isFailure)

        assertArrayEquals(ByteArray(20_000) { 5 }, photo.readBytes())
        assertEquals(listOf("IMG_2.jpg"), storage.list()?.toList())
        assertTrue(TrashQuarantineManager(trash).listEntries().isEmpty())
    }

    private fun squeezer(trashDir: File, output: ByteArray) = MediaSqueezer(
        quarantineManager = TrashQuarantineManager(trashDir),
        transcoder = MediaSqueezer.PhotoTranscoder { _, _, _, _ -> output }
    )
}
