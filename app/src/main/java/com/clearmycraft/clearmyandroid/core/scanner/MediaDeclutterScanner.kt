package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.security.MessageDigest

/**
 * Duplicates & Media Declutter Engine.
 * - 3-Stage Exact Duplicate Finder:
 *     Stage 1: Exact byte size grouping
 *     Stage 2: 16 KB head + 16 KB tail partial SHA-256
 *     Stage 3: Full streaming SHA-256 digest (keeping oldest original unchecked by default)
 * - Oversized Videos (>= 100 MB)
 * - Old Screenshots (`Pictures/Screenshots`, `DCIM/Screenshots`)
 * - Heavy Messaging Media folders (`WhatsApp`, `Telegram`)
 */
class MediaDeclutterScanner(
    private val exclusionStore: ExclusionStore? = null,
    private val minDuplicateBytes: Long = 1024L,
    private val largeVideoThresholdBytes: Long = DEFAULT_LARGE_VIDEO_BYTES,
    private val screenshotMinAgeMs: Long = 7L * 24L * 3600L * 1000L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {

    data class DuplicateGroup(
        val sha256Hex: String,
        val sizeBytes: Long,
        val original: File,
        val duplicates: List<File>
    )

    fun scan(storageRoot: File): List<CleanupItem> {
        if (!storageRoot.exists() || !storageRoot.isDirectory) return emptyList()
        val items = mutableListOf<CleanupItem>()
        items += scanDuplicateItems(storageRoot)
        items += scanLargeVideos(storageRoot)
        items += scanScreenshots(storageRoot)
        items += scanMessagingClutter(storageRoot)
        return items
    }

    /**
     * Pure 3-stage exact duplicate detector returning structured groups.
     */
    fun findExactDuplicateGroups(storageRoot: File): List<DuplicateGroup> {
        val candidates = mutableListOf<File>()
        walkMediaFiles(storageRoot, maxDepth = 6) { file ->
            if (file.length() >= minDuplicateBytes && !isExcluded(file.absolutePath)) {
                candidates += file
            }
        }

        // Stage 1: Exact byte size bucket
        val sizeBuckets = candidates.groupBy { it.length() }.filterValues { it.size >= 2 }
        if (sizeBuckets.isEmpty()) return emptyList()

        val groups = mutableListOf<DuplicateGroup>()

        for ((sizeBytes, sameSizeFiles) in sizeBuckets) {
            // Stage 2: 16 KB head + 16 KB tail partial SHA-256
            val partialBuckets = sameSizeFiles
                .mapNotNull { file ->
                    runCatching { partialHeadTailSha256(file) to file }.getOrNull()
                }
                .groupBy({ it.first }, { it.second })
                .filterValues { it.size >= 2 }

            for ((_, samePartialFiles) in partialBuckets) {
                // Stage 3: Full SHA-256 digest
                val fullBuckets = samePartialFiles
                    .mapNotNull { file ->
                        runCatching { fullSha256(file) to file }.getOrNull()
                    }
                    .groupBy({ it.first }, { it.second })
                    .filterValues { it.size >= 2 }

                for ((sha256, exactMatches) in fullBuckets) {
                    val ordered = exactMatches.sortedWith(
                        compareBy<File> { it.lastModified() }.thenBy { it.absolutePath }
                    )
                    groups += DuplicateGroup(
                        sha256Hex = sha256,
                        sizeBytes = sizeBytes,
                        original = ordered.first(),
                        duplicates = ordered.drop(1)
                    )
                }
            }
        }

        return groups.sortedByDescending { it.sizeBytes * it.duplicates.size }
    }

    fun scanDuplicateItems(storageRoot: File): List<CleanupItem> {
        val groups = findExactDuplicateGroups(storageRoot)
        val items = mutableListOf<CleanupItem>()

        for (group in groups) {
            val shortHash = group.sha256Hex.take(8)
            val groupId = "dup-$shortHash"
            val origRel = ByteFormatter.shortenPath(group.original.absolutePath, storageRoot.absolutePath)

            // Oldest original is ALWAYS unchecked by default so at least one copy stays safe
            items += CleanupItem(
                id = "dup-orig:${group.original.absolutePath}",
                path = group.original.absolutePath,
                title = group.original.name,
                subtitle = "$origRel · SHA-256 $shortHash (Oldest original preserved)",
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = group.sizeBytes,
                lastModifiedEpochMs = group.original.lastModified(),
                isDirectory = false,
                checkedByDefault = false,
                badge = "Original (Kept)",
                duplicateGroupId = groupId,
                sha256Hex = group.sha256Hex
            )

            for (dup in group.duplicates) {
                val dupRel = ByteFormatter.shortenPath(dup.absolutePath, storageRoot.absolutePath)
                items += CleanupItem(
                    id = "dup-copy:${dup.absolutePath}",
                    path = dup.absolutePath,
                    title = dup.name,
                    subtitle = "$dupRel · Exact SHA-256 match with ${group.original.name}",
                    category = CleanupCategory.EXACT_DUPLICATES,
                    sizeBytes = group.sizeBytes,
                    lastModifiedEpochMs = dup.lastModified(),
                    isDirectory = false,
                    checkedByDefault = true,
                    badge = "Exact Duplicate",
                    duplicateGroupId = groupId,
                    sha256Hex = group.sha256Hex
                )
            }
        }

        return items
    }

    fun scanLargeVideos(storageRoot: File): List<CleanupItem> {
        val videos = mutableListOf<CleanupItem>()
        walkMediaFiles(storageRoot, maxDepth = 6) { file ->
            val ext = file.extension.lowercase()
            if (ext in VIDEO_EXTENSIONS && file.length() >= largeVideoThresholdBytes && !isExcluded(file.absolutePath)) {
                val rel = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)
                videos += CleanupItem(
                    id = "video:${file.absolutePath}",
                    path = file.absolutePath,
                    title = file.name,
                    subtitle = "$rel · ${ByteFormatter.format(file.length())} video",
                    category = CleanupCategory.LARGE_VIDEOS,
                    sizeBytes = file.length(),
                    lastModifiedEpochMs = file.lastModified(),
                    isDirectory = false,
                    checkedByDefault = false,
                    badge = "100 MB+ Video"
                )
            }
        }
        return videos.sortedByDescending { it.sizeBytes }
    }

    fun scanScreenshots(storageRoot: File): List<CleanupItem> {
        val cutoff = clockMs() - screenshotMinAgeMs
        val screenshotDirs = listOf(
            File(storageRoot, "Pictures/Screenshots"),
            File(storageRoot, "DCIM/Screenshots")
        )
        val items = mutableListOf<CleanupItem>()
        for (dir in screenshotDirs) {
            if (!dir.isDirectory) continue
            dir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                if (isExcluded(file.absolutePath)) return@forEach
                val ext = file.extension.lowercase()
                if (ext !in IMAGE_EXTENSIONS) return@forEach
                if (file.lastModified() <= cutoff) {
                    val rel = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)
                    items += CleanupItem(
                        id = "shot:${file.absolutePath}",
                        path = file.absolutePath,
                        title = file.name,
                        subtitle = rel,
                        category = CleanupCategory.SCREENSHOTS,
                        sizeBytes = file.length(),
                        lastModifiedEpochMs = file.lastModified(),
                        isDirectory = false,
                        checkedByDefault = false,
                        badge = "Old Screenshot"
                    )
                }
            }
        }
        return items.sortedByDescending { it.sizeBytes }
    }

    fun scanMessagingClutter(storageRoot: File): List<CleanupItem> {
        val candidates = listOf(
            "WhatsApp Video" to File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video"),
            "WhatsApp Voice Notes" to File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes"),
            "WhatsApp Stickers" to File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Stickers"),
            "WhatsApp Animated Gifs" to File(storageRoot, "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Animated Gifs"),
            "Legacy WhatsApp Video" to File(storageRoot, "WhatsApp/Media/WhatsApp Video"),
            "Telegram Video Cache" to File(storageRoot, "Android/media/org.telegram.messenger/Telegram/Telegram Video"),
            "Telegram Audio & Voice" to File(storageRoot, "Android/media/org.telegram.messenger/Telegram/Telegram Audio"),
            "Telegram Documents" to File(storageRoot, "Android/media/org.telegram.messenger/Telegram/Telegram Documents"),
            "Telegram Pictures" to File(storageRoot, "Pictures/Telegram"),
            "Telegram Movies" to File(storageRoot, "Movies/Telegram")
        )

        val results = mutableListOf<CleanupItem>()
        for ((label, folder) in candidates) {
            if (!folder.isDirectory || isExcluded(folder.absolutePath)) continue
            val files = folder.walkTopDown().filter { it.isFile }.toList()
            val bytes = files.sumOf { it.length() }
            if (bytes > 0L) {
                val rel = ByteFormatter.shortenPath(folder.absolutePath, storageRoot.absolutePath)
                val appBadge = if (label.contains("WhatsApp")) "WhatsApp" else "Telegram"
                results += CleanupItem(
                    id = "msg:${folder.absolutePath}",
                    path = folder.absolutePath,
                    title = label,
                    subtitle = "$rel · ${files.size} media files",
                    category = CleanupCategory.MESSAGING_MEDIA,
                    sizeBytes = bytes,
                    lastModifiedEpochMs = folder.lastModified(),
                    isDirectory = true,
                    checkedByDefault = false,
                    badge = appBadge
                )
            }
        }
        return results.sortedByDescending { it.sizeBytes }
    }

    private fun walkMediaFiles(root: File, maxDepth: Int, onFile: (File) -> Unit) {
        fun visit(dir: File, depth: Int) {
            if (depth > maxDepth) return
            if (dir.name == ".ClearMyTrash" || dir.name == ".thumbnails") return
            val rel = dir.absolutePath.removePrefix(root.absolutePath).trimStart('/').replace('\\', '/')
            if (rel == "Android/data" || rel.startsWith("Android/data/") ||
                rel == "Android/obb" || rel.startsWith("Android/obb/")
            ) {
                return
            }
            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isFile) {
                    onFile(child)
                } else if (child.isDirectory) {
                    visit(child, depth + 1)
                }
            }
        }
        visit(root, 0)
    }

    private fun isExcluded(path: String): Boolean = exclusionStore?.isExcluded(path) == true

    companion object {
        const val PARTIAL_WINDOW_BYTES = 16 * 1024 // 16 KB head + 16 KB tail
        const val DEFAULT_LARGE_VIDEO_BYTES = 100L * 1024L * 1024L // 100 MB

        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v")
        val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "heic")

        fun partialHeadTailSha256(file: File): String {
            val length = file.length()
            val digest = MessageDigest.getInstance("SHA-256")
            // Mix exact file length into partial digest to prevent cross-size collisions
            for (shift in 56 downTo 0 step 8) {
                digest.update(((length ushr shift) and 0xFF).toByte())
            }
            if (length <= PARTIAL_WINDOW_BYTES * 2L) {
                FileInputStream(file).use { fis ->
                    val buf = ByteArray(8192)
                    while (true) {
                        val read = fis.read(buf)
                        if (read <= 0) break
                        digest.update(buf, 0, read)
                    }
                }
            } else {
                RandomAccessFile(file, "r").use { raf ->
                    val head = ByteArray(PARTIAL_WINDOW_BYTES)
                    raf.seek(0L)
                    raf.readFully(head)
                    digest.update(head)

                    val tail = ByteArray(PARTIAL_WINDOW_BYTES)
                    raf.seek(length - PARTIAL_WINDOW_BYTES)
                    raf.readFully(tail)
                    digest.update(tail)
                }
            }
            return digest.digest().toHex()
        }

        fun fullSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = fis.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().toHex()
        }

        private fun ByteArray.toHex(): String {
            val chars = CharArray(size * 2)
            val hexDigits = "0123456789abcdef"
            for (i in indices) {
                val v = this[i].toInt() and 0xFF
                chars[i * 2] = hexDigits[v ushr 4]
                chars[i * 2 + 1] = hexDigits[v and 0x0F]
            }
            return String(chars)
        }
    }
}
