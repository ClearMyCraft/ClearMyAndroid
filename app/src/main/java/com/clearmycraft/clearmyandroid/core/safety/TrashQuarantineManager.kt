package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File
import java.io.IOException
import java.util.UUID

/**
 * Trash-First Quarantine manager.
 * Because Android lacks a universal Recycle Bin for non-media files, ClearMyAndroid moves
 * cleaned items into an app-private `.ClearMyTrash` folder with a JSON manifest so users can
 * restore any file in 1 tap or permanently empty the Trash when confident.
 *
 * A file in the Trash is never forgotten: if the manifest is damaged or misses a file, the file is
 * listed again and restores into [recoveredFilesDir], because its original place is unknown.
 */
class TrashQuarantineManager(
    val quarantineRoot: File,
    private val recoveredFilesDir: File = File(quarantineRoot, "recovered"),
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val payloadsDir = File(quarantineRoot, "payloads")
    private val manifestFile = File(quarantineRoot, "manifest.json")

    init {
        quarantineRoot.mkdirs()
        payloadsDir.mkdirs()
    }

    fun listEntries(strings: AppStrings = AppStrings.DefaultEnglish): List<QuarantineEntry> = synchronized(lock) {
        readManifestLocked()
            .map { it.relocalize(strings) }
            .sortedByDescending { it.quarantinedAtEpochMs }
    }

    fun totalQuarantinedBytes(): Long = listEntries().sumOf { it.sizeBytes }

    fun quarantine(
        item: CleanupItem,
        categoryKeyOverride: String? = null,
        squeezeOriginalFileName: String? = null,
        strings: AppStrings = AppStrings.DefaultEnglish
    ): Result<QuarantineEntry> = synchronized(lock) {
        runCatching {
            val source = File(item.path)
            require(source.exists()) { "Source path no longer exists: ${item.path}" }

            payloadsDir.mkdirs()
            // Read before the move: afterwards the new payload would count as one without an entry.
            val current = readManifestLocked().toMutableList()
            val entryId = UUID.randomUUID().toString().replace("-", "").take(12)
            // The end of the name carries the extension. File names may not exceed 255 bytes.
            val safeName = source.name.replace(Regex("[^A-Za-z0-9._-]"), "_").takeLast(120).ifBlank { "item" }
            val quarantinedFileName = "${entryId}_$safeName"
            val destination = File(payloadsDir, quarantinedFileName)

            val computedSize = if (source.isDirectory) computeTreeSize(source) else source.length()
            val isDir = source.isDirectory

            val copied = renameOrCopy(source, destination)

            val catKey = categoryKeyOverride ?: item.category.name
            val entry = QuarantineEntry(
                id = entryId,
                quarantinedFileName = quarantinedFileName,
                originalPath = source.absolutePath,
                title = item.title,
                categoryName = strings.localizePersistedCategoryName(item.category.title, catKey),
                sizeBytes = if (item.sizeBytes > 0L) item.sizeBytes else computedSize,
                quarantinedAtEpochMs = clockMs(),
                isDirectory = isDir,
                categoryKey = catKey,
                squeezeOriginalFileName = squeezeOriginalFileName
            ).relocalize(strings)

            current.add(entry)
            writeManifestLocked(current)
            // Only now, with a full copy on record, may the original go.
            if (copied) {
                check(source.deleteRecursively()) { "Failed to remove original after copy: ${source.path}" }
            }
            entry
        }
    }

    fun restore(entryId: String): Result<File> = synchronized(lock) {
        runCatching {
            val current = readManifestLocked().toMutableList()
            val index = current.indexOfFirst { it.id == entryId }
            require(index >= 0) { "Quarantine entry not found: $entryId" }
            val entry = current[index]

            val quarantinedPayload = File(payloadsDir, entry.quarantinedFileName)
            require(quarantinedPayload.exists()) {
                "Quarantined payload missing on disk: ${quarantinedPayload.absolutePath}"
            }

            val preferredTarget = File(entry.originalPath)
            preferredTarget.parentFile?.mkdirs()
            val finalTarget = if (!preferredTarget.exists()) {
                preferredTarget
            } else {
                File(
                    preferredTarget.parentFile,
                    "${preferredTarget.nameWithoutExtension}.restored-${entry.id.take(6)}" +
                        (preferredTarget.extension.takeIf { it.isNotEmpty() }?.let { ".$it" } ?: "")
                )
            }

            val copied = renameOrCopy(quarantinedPayload, finalTarget)
            current.removeAt(index)
            if (copied) quarantinedPayload.deleteRecursively()
            writeManifestLocked(current)
            finalTarget
        }
    }

    fun deletePermanently(entryId: String): Boolean = synchronized(lock) {
        val current = readManifestLocked().toMutableList()
        val index = current.indexOfFirst { it.id == entryId }
        if (index < 0) return false
        val payload = File(payloadsDir, current[index].quarantinedFileName)
        if (payload.exists() && !payload.deleteRecursively()) return false
        current.removeAt(index)
        writeManifestLocked(current)
        true
    }

    fun emptyTrash(): Long = synchronized(lock) {
        val (deleted, kept) = readManifestLocked().partition { entry ->
            val payload = File(payloadsDir, entry.quarantinedFileName)
            !payload.exists() || payload.deleteRecursively()
        }
        writeManifestLocked(kept)
        deleted.sumOf { it.sizeBytes }
    }

    /** Returns true when [target] is a copy and [source] still has to be deleted. */
    private fun renameOrCopy(source: File, target: File): Boolean {
        target.parentFile?.mkdirs()
        if (source.renameTo(target)) return false
        val complete = runCatching { source.copyRecursively(target, overwrite = true) }
        if (complete.getOrDefault(false) && computeTreeSize(target) == computeTreeSize(source)) return true
        target.deleteRecursively()
        throw complete.exceptionOrNull() ?: IOException("Incomplete copy: ${source.path}")
    }

    private fun computeTreeSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun readManifestLocked(): List<QuarantineEntry> {
        val listed = readListedEntries()
        val known = listed.mapTo(hashSetOf()) { it.quarantinedFileName }
        val unlisted = payloadsDir.listFiles().orEmpty().filter { it.name !in known }
        return listed + unlisted.map(::recoveredEntry)
    }

    private fun recoveredEntry(payload: File): QuarantineEntry {
        val name = payload.name.substringAfter('_', payload.name)
        return QuarantineEntry(
            id = payload.name.substringBefore('_'),
            quarantinedFileName = payload.name,
            originalPath = File(recoveredFilesDir, name).absolutePath,
            title = name,
            categoryName = "Recovered",
            sizeBytes = computeTreeSize(payload),
            quarantinedAtEpochMs = payload.lastModified(),
            isDirectory = payload.isDirectory,
            categoryKey = "RECOVERED"
        )
    }

    private fun readListedEntries(): List<QuarantineEntry> {
        if (!manifestFile.exists()) return emptyList()
        return runCatching {
            MiniJson.decodeObjectList(manifestFile.readText(Charsets.UTF_8)).mapNotNull { map ->
                val id = map["id"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val qName = map["quarantinedFileName"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val orig = map["originalPath"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                QuarantineEntry(
                    id = id,
                    quarantinedFileName = qName,
                    originalPath = orig,
                    title = map["title"] ?: File(orig).name,
                    categoryName = map["categoryName"] ?: "Quarantined",
                    sizeBytes = map["sizeBytes"]?.toLongOrNull() ?: 0L,
                    quarantinedAtEpochMs = map["quarantinedAtEpochMs"]?.toLongOrNull() ?: 0L,
                    isDirectory = map["isDirectory"]?.toBooleanStrictOrNull() ?: false,
                    categoryKey = map["categoryKey"]?.takeIf { it.isNotBlank() },
                    squeezeOriginalFileName = map["squeezeOriginalFileName"]?.takeIf { it.isNotBlank() },
                    leftoverAppLabel = map["leftoverAppLabel"]?.takeIf { it.isNotBlank() }
                )
            }
        }.onFailure { problem ->
            // Kept for a look at the original places; the files themselves are listed as recovered.
            if (problem is IllegalArgumentException) {
                manifestFile.renameTo(File(quarantineRoot, "manifest.damaged.json"))
            }
        }.getOrDefault(emptyList())
    }

    private fun writeManifestLocked(entries: List<QuarantineEntry>) {
        quarantineRoot.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            entries.map { e ->
                linkedMapOf(
                    "id" to e.id,
                    "quarantinedFileName" to e.quarantinedFileName,
                    "originalPath" to e.originalPath,
                    "title" to e.title,
                    "categoryName" to e.categoryName,
                    "sizeBytes" to e.sizeBytes,
                    "quarantinedAtEpochMs" to e.quarantinedAtEpochMs,
                    "isDirectory" to e.isDirectory,
                    "categoryKey" to (e.categoryKey ?: ""),
                    "squeezeOriginalFileName" to (e.squeezeOriginalFileName ?: ""),
                    "leftoverAppLabel" to (e.leftoverAppLabel ?: "")
                )
            }
        )
        val tmp = File(quarantineRoot, "manifest.json.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(manifestFile)) {
            manifestFile.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }
}
