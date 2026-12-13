package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File
import java.util.UUID

/**
 * Trash-First Quarantine manager.
 * Because Android lacks a universal Recycle Bin for non-media files, ClearMyAndroid moves
 * cleaned items into an app-private `.ClearMyTrash` folder with a JSON manifest so users can
 * restore any file in 1 tap or permanently empty the Trash when confident.
 */
class TrashQuarantineManager(
    val quarantineRoot: File,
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
            val entryId = UUID.randomUUID().toString().replace("-", "").take(12)
            val safeName = source.name.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "item" }
            val quarantinedFileName = "${entryId}_$safeName"
            val destination = File(payloadsDir, quarantinedFileName)

            val computedSize = if (source.isDirectory) computeTreeSize(source) else source.length()
            val isDir = source.isDirectory

            moveFileOrDirectory(source, destination)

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

            val current = readManifestLocked().toMutableList()
            current.add(entry)
            writeManifestLocked(current)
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

            moveFileOrDirectory(quarantinedPayload, finalTarget)
            current.removeAt(index)
            writeManifestLocked(current)
            finalTarget
        }
    }

    fun deletePermanently(entryId: String): Boolean = synchronized(lock) {
        val current = readManifestLocked().toMutableList()
        val index = current.indexOfFirst { it.id == entryId }
        if (index < 0) return false
        val entry = current.removeAt(index)
        val payload = File(payloadsDir, entry.quarantinedFileName)
        if (payload.exists()) {
            payload.deleteRecursively()
        }
        writeManifestLocked(current)
        true
    }

    fun emptyTrash(): Long = synchronized(lock) {
        val current = readManifestLocked()
        val freed = current.sumOf { it.sizeBytes }
        if (payloadsDir.exists()) {
            payloadsDir.listFiles()?.forEach { it.deleteRecursively() }
        }
        writeManifestLocked(emptyList())
        freed
    }

    private fun moveFileOrDirectory(source: File, target: File) {
        target.parentFile?.mkdirs()
        if (source.renameTo(target)) {
            return
        }
        if (source.isDirectory) {
            source.copyRecursively(target, overwrite = true)
            check(source.deleteRecursively()) { "Failed to remove original directory after copy: ${source.path}" }
        } else {
            source.copyTo(target, overwrite = true)
            check(source.delete()) { "Failed to remove original file after copy: ${source.path}" }
        }
    }

    private fun computeTreeSize(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun readManifestLocked(): List<QuarantineEntry> {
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
