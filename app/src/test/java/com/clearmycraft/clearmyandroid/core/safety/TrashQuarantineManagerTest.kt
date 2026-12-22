package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashQuarantineManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `quarantine moves file into trash manifest and 1-tap restore returns exact bytes`() {
        val storage = tempFolder.newFolder("phone_storage")
        val trashDir = tempFolder.newFolder("clearmy_trash")
        val manager = TrashQuarantineManager(trashDir, clockMs = { 1_750_000_000_000L })

        val originalContent = "ClearMyAndroid offline quarantine test payload".toByteArray()
        val targetFile = File(storage, "Download/orphan.apk").apply {
            parentFile.mkdirs()
            writeBytes(originalContent)
        }

        val item = CleanupItem(
            id = "apk-1",
            path = targetFile.absolutePath,
            title = "orphan.apk",
            subtitle = "Download/orphan.apk",
            category = CleanupCategory.ORPHANED_APKS,
            sizeBytes = originalContent.size.toLong(),
            lastModifiedEpochMs = 1_740_000_000_000L
        )

        val quarantineResult = manager.quarantine(item)
        assertTrue(quarantineResult.isSuccess)
        assertFalse("Original file should be moved out of Download/", targetFile.exists())
        assertEquals(1, manager.listEntries().size)

        // Reload a fresh TrashQuarantineManager instance to prove JSON manifest persistence
        val reloadedManager = TrashQuarantineManager(trashDir)
        val persistedEntry = reloadedManager.listEntries().single()
        assertEquals(targetFile.absolutePath, persistedEntry.originalPath)

        val restoredFile = reloadedManager.restore(persistedEntry.id).getOrThrow()
        assertEquals(targetFile.absolutePath, restoredFile.absolutePath)
        assertTrue(targetFile.exists())
        assertArrayEquals(originalContent, targetFile.readBytes())
        assertTrue(reloadedManager.listEntries().isEmpty())
    }

    @Test
    fun `quarantine and restore directory tree preserves nested hierarchy`() {
        val storage = tempFolder.newFolder("dir_storage")
        val trashDir = tempFolder.newFolder("dir_trash")
        val manager = TrashQuarantineManager(trashDir)

        val corpseDir = File(storage, "Android/media/com.old.game").apply {
            File(this, "packs/level1").mkdirs()
            File(this, "packs/level1/map.bin").writeBytes(ByteArray(1536) { 7 })
        }

        val item = CleanupItem(
            id = "corpse-1",
            path = corpseDir.absolutePath,
            title = "Old Game Leftovers",
            subtitle = "Android/media/com.old.game",
            category = CleanupCategory.APP_CORPSES,
            sizeBytes = 1536L,
            lastModifiedEpochMs = 0L,
            isDirectory = true
        )

        val entry = manager.quarantine(item).getOrThrow()
        assertFalse(corpseDir.exists())

        manager.restore(entry.id).getOrThrow()
        assertTrue(File(corpseDir, "packs/level1/map.bin").exists())
        assertEquals(1536L, File(corpseDir, "packs/level1/map.bin").length())
    }

    @Test
    fun `collision-safe restore preserves existing user file and emptyTrash reclaims bytes`() {
        val storage = tempFolder.newFolder("collision_storage")
        val trashDir = tempFolder.newFolder("collision_trash")
        val manager = TrashQuarantineManager(trashDir)

        val fileA = File(storage, "notes.log").apply { writeText("quarantined-log") }
        val fileB = File(storage, "temp.bak").apply { writeBytes(ByteArray(4096)) }

        val entryA = manager.quarantine(
            CleanupItem("1", fileA.absolutePath, "notes.log", "", CleanupCategory.EXPENDABLE_JUNK, fileA.length(), 0L)
        ).getOrThrow()
        manager.quarantine(
            CleanupItem("2", fileB.absolutePath, "temp.bak", "", CleanupCategory.EXPENDABLE_JUNK, 4096L, 0L)
        ).getOrThrow()

        // Create a brand new file at fileA's original path before restoring
        fileA.writeText("brand-new-user-file")

        val restoredA = manager.restore(entryA.id).getOrThrow()
        assertEquals("brand-new-user-file", fileA.readText())
        assertEquals("quarantined-log", restoredA.readText())
        assertTrue(restoredA.name.contains(".restored-"))

        val freed = manager.emptyTrash()
        assertEquals(4096L, freed)
        assertTrue(manager.listEntries().isEmpty())
    }

    @Test
    fun `files stay restorable when the manifest is damaged`() {
        val storage = tempFolder.newFolder("damaged_storage")
        val trashDir = tempFolder.newFolder("damaged_trash")
        val recovered = File(storage, "Download/ClearMyAndroid")
        val manager = TrashQuarantineManager(trashDir, recoveredFilesDir = recovered)
        val photo = File(storage, "IMG_1.jpg").apply { writeText("only copy") }
        manager.quarantine(junk(photo)).getOrThrow()
        File(trashDir, "manifest.json").writeText("not a list")

        val entry = manager.listEntries().single()
        assertEquals("RECOVERED", entry.categoryKey)
        assertEquals("only copy", manager.restore(entry.id).getOrThrow().readText())
        assertEquals("only copy", File(recovered, "IMG_1.jpg").readText())
        assertTrue(File(trashDir, "manifest.damaged.json").exists())
    }

    @Test
    fun `very long file names can be moved to the Trash and back`() {
        val storage = tempFolder.newFolder("long_names")
        val manager = TrashQuarantineManager(tempFolder.newFolder("long_trash"))
        val file = File(storage, "a".repeat(240) + ".log").apply { writeText("log") }

        val entry = manager.quarantine(junk(file)).getOrThrow()

        assertTrue(entry.quarantinedFileName.endsWith(".log"))
        assertEquals(file, manager.restore(entry.id).getOrThrow())
    }

    private fun junk(file: File) = CleanupItem(
        id = file.name,
        path = file.absolutePath,
        title = file.name,
        subtitle = "",
        category = CleanupCategory.EXPENDABLE_JUNK,
        sizeBytes = file.length(),
        lastModifiedEpochMs = 0L
    )
}
