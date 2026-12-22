package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File
import java.io.FileInputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale

/**
 * Duplicates, Perceptual Photo & Media Declutter Engine.
 * - 3-Stage Exact Duplicate Finder:
 *     Stage 1: Exact byte size grouping
 *     Stage 2: 16 KB head + 16 KB tail partial SHA-256
 *     Stage 3: Full streaming SHA-256 digest (keeping oldest original unchecked by default)
 * - 64-bit Perceptual `dHash` Similar/Burst Photo Clustering (keeping sharpest shot unchecked)
 * - 2D Laplacian Variance Blur Detector
 * - Oversized Videos (>= 100 MB)
 * - Screenshots & Screen Recordings (`Pictures/Screenshots`, `DCIM/Screenshots`, `Screen recordings`)
 * - Deep Messaging Media Cleaner (`MessagingCleanerScanner`: Sent copies, `.Statuses`, voice notes, stickers, chat videos)
 */
class MediaDeclutterScanner(
    private val exclusionStore: ExclusionStore? = null,
    private val minDuplicateBytes: Long = 1024L,
    private val largeVideoThresholdBytes: Long = DEFAULT_LARGE_VIDEO_BYTES,
    private val screenshotMinAgeMs: Long = 7L * 24L * 3600L * 1000L,
    private val maxDHashHammingDistance: Int = 8,
    private val blurVarianceThreshold: Double = 45.0,
    private val maxPerceptualPhotos: Int = 450,
    private val luminanceLoader: PerceptualHasher.ImageLuminanceLoader = PerceptualHasher.androidBitmapLoader,
    private val strings: AppStrings = AppStrings.DefaultEnglish,
    private val messagingCleanerScanner: MessagingCleanerScanner = MessagingCleanerScanner(
        exclusionStore = exclusionStore,
        strings = strings
    ),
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
        val exactDuplicateItems = scanDuplicateItems(storageRoot)
        items += exactDuplicateItems

        // Avoid double-reporting byte-identical duplicate copies as perceptual bursts too
        val exactCopyPaths = exactDuplicateItems
            .filter { it.checkedByDefault }
            .map { it.path }
            .toHashSet()

        items += scanSimilarAndBlurryPhotos(storageRoot, excludedExactCopyPaths = exactCopyPaths)
        items += messagingCleanerScanner.scan(storageRoot)
        items += scanLargeVideos(storageRoot)
        items += scanScreenshots(storageRoot)
        return items
    }

    /**
     * Pure 3-stage exact duplicate detector returning structured groups.
     */
    fun findExactDuplicateGroups(storageRoot: File): List<DuplicateGroup> {
        val candidates = mutableListOf<File>()
        walkMediaFiles(storageRoot, maxDepth = 6) { file ->
            // Apps expect their own files in Android/media and in hidden folders, copies included.
            if (isInsideAppFolder(storageRoot, file)) return@walkMediaFiles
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
            items += CleanupItem.fromSpec(
                id = "dup-orig:${group.original.absolutePath}",
                path = group.original.absolutePath,
                category = CleanupCategory.EXACT_DUPLICATES,
                sizeBytes = group.sizeBytes,
                lastModifiedEpochMs = group.original.lastModified(),
                spec = CleanupItemSpec.ExactDuplicateOriginal(
                    fileName = group.original.name,
                    relPath = origRel,
                    shortHash = shortHash
                ),
                strings = strings,
                isDirectory = false,
                checkedByDefault = false,
                duplicateGroupId = groupId,
                sha256Hex = group.sha256Hex
            )

            for (dup in group.duplicates) {
                val dupRel = ByteFormatter.shortenPath(dup.absolutePath, storageRoot.absolutePath)
                items += CleanupItem.fromSpec(
                    id = "dup-copy:${dup.absolutePath}",
                    path = dup.absolutePath,
                    category = CleanupCategory.EXACT_DUPLICATES,
                    sizeBytes = dup.length(),
                    lastModifiedEpochMs = dup.lastModified(),
                    spec = CleanupItemSpec.ExactDuplicateCopy(
                        fileName = dup.name,
                        relPath = dupRel,
                        originalFileName = group.original.name
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = true,
                    duplicateGroupId = groupId,
                    sha256Hex = group.sha256Hex
                )
            }
        }

        return items
    }

    /**
     * Scans camera & picture folders using 64-bit `dHash` perceptual clustering and
     * 2D Laplacian variance blur detection.
     */
    fun scanSimilarAndBlurryPhotos(
        storageRoot: File,
        excludedExactCopyPaths: Set<String> = emptySet()
    ): List<CleanupItem> {
        val photoRoots = listOf(
            File(storageRoot, "DCIM/Camera"),
            File(storageRoot, "DCIM"),
            File(storageRoot, "Pictures")
        ).filter { it.isDirectory }

        val candidateFiles = linkedSetOf<File>()
        for (photoRoot in photoRoots) {
            walkMediaFiles(photoRoot, maxDepth = 3) { file ->
                if (candidateFiles.size >= maxPerceptualPhotos) return@walkMediaFiles
                if (file.absolutePath in excludedExactCopyPaths) return@walkMediaFiles
                if (file.absolutePath.contains("/Screenshots/", ignoreCase = true)) return@walkMediaFiles
                val ext = file.extension.lowercase()
                if (ext in PERCEPTUAL_IMAGE_EXTENSIONS && !isExcluded(file.absolutePath)) {
                    candidateFiles += file
                }
            }
        }

        if (candidateFiles.isEmpty()) return emptyList()

        val analyses = candidateFiles.mapNotNull { file ->
            val matrix = luminanceLoader.loadLuminance(file) ?: return@mapNotNull null
            PerceptualHasher.PhotoAnalysis(
                file = file,
                dHash64 = PerceptualHasher.computeDHash64(matrix),
                laplacianVariance = PerceptualHasher.computeLaplacianVariance(matrix)
            )
        }

        val items = mutableListOf<CleanupItem>()
        val clusteredPaths = hashSetOf<String>()

        // 1. Similar / Burst Photo Clusters (sharpest shot kept unchecked, softer takes checked)
        val clusters = PerceptualHasher.clusterSimilarPhotos(
            analyses = analyses,
            maxHammingDistance = maxDHashHammingDistance
        )
        for (cluster in clusters) {
            val hashHex = java.lang.Long.toUnsignedString(cluster.anchorHash64, 16).padStart(16, '0').take(8)
            val best = cluster.bestSharpestPhoto
            clusteredPaths += best.file.absolutePath
            val bestRel = ByteFormatter.shortenPath(best.file.absolutePath, storageRoot.absolutePath)

            items += CleanupItem.fromSpec(
                id = "burst-best:${best.file.absolutePath}",
                path = best.file.absolutePath,
                category = CleanupCategory.SIMILAR_BURSTS,
                sizeBytes = best.file.length(),
                lastModifiedEpochMs = best.file.lastModified(),
                spec = CleanupItemSpec.SimilarBurstBest(
                    fileName = best.file.name,
                    relPath = bestRel,
                    hashHex = hashHex,
                    sharpnessScore = best.laplacianVariance.toInt()
                ),
                strings = strings,
                isDirectory = false,
                checkedByDefault = false,
                duplicateGroupId = "burst-$hashHex"
            )

            for (alt in cluster.similarAlternatives) {
                clusteredPaths += alt.file.absolutePath
                val dist = PerceptualHasher.hammingDistance(best.dHash64, alt.dHash64)
                val altRel = ByteFormatter.shortenPath(alt.file.absolutePath, storageRoot.absolutePath)
                items += CleanupItem.fromSpec(
                    id = "burst-alt:${alt.file.absolutePath}",
                    path = alt.file.absolutePath,
                    category = CleanupCategory.SIMILAR_BURSTS,
                    sizeBytes = alt.file.length(),
                    lastModifiedEpochMs = alt.file.lastModified(),
                    spec = CleanupItemSpec.SimilarBurstAlternative(
                        fileName = alt.file.name,
                        relPath = altRel,
                        bestFileName = best.file.name,
                        hammingDelta = dist,
                        sharpnessScore = alt.laplacianVariance.toInt()
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = isSameMoment(best, alt, dist),
                    duplicateGroupId = "burst-$hashHex"
                )
            }
        }

        // 2. Standalone Blurry Photos via 2D Laplacian variance
        for (analysis in analyses) {
            if (analysis.file.absolutePath in clusteredPaths) continue
            if (analysis.laplacianVariance < blurVarianceThreshold) {
                val rel = ByteFormatter.shortenPath(analysis.file.absolutePath, storageRoot.absolutePath)
                val scoreTxt = String.format(Locale.US, "%.1f", analysis.laplacianVariance)
                items += CleanupItem.fromSpec(
                    id = "blur:${analysis.file.absolutePath}",
                    path = analysis.file.absolutePath,
                    category = CleanupCategory.BLURRY_PHOTOS,
                    sizeBytes = analysis.file.length(),
                    lastModifiedEpochMs = analysis.file.lastModified(),
                    spec = CleanupItemSpec.BlurryPhoto(
                        fileName = analysis.file.name,
                        relPath = rel,
                        scoreFormatted = scoreTxt
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = false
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
                if (isScreenRecordingFile(storageRoot, file)) return@walkMediaFiles
                val rel = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)
                videos += CleanupItem.fromSpec(
                    id = "video:${file.absolutePath}",
                    path = file.absolutePath,
                    category = CleanupCategory.LARGE_VIDEOS,
                    sizeBytes = file.length(),
                    lastModifiedEpochMs = file.lastModified(),
                    spec = CleanupItemSpec.LargeVideo(
                        fileName = file.name,
                        relPath = rel,
                        formattedSize = ByteFormatter.format(file.length())
                    ),
                    strings = strings,
                    isDirectory = false,
                    checkedByDefault = false
                )
            }
        }
        return videos.sortedByDescending { it.sizeBytes }
    }

    /**
     * Surfaces aged screenshots and screen recordings across `Pictures/Screenshots`,
     * `DCIM/Screenshots`, `Movies/Screen recordings`, and `DCIM/ScreenRecorder`.
     */
    fun scanScreenshots(storageRoot: File): List<CleanupItem> {
        val cutoff = clockMs() - screenshotMinAgeMs
        val captureDirs = listOf(
            File(storageRoot, "Pictures/Screenshots"),
            File(storageRoot, "DCIM/Screenshots"),
            File(storageRoot, "Movies/Screen recordings"),
            File(storageRoot, "Movies/ScreenRecorder"),
            File(storageRoot, "DCIM/ScreenRecorder"),
            File(storageRoot, "Pictures/Screen recordings")
        )
        val items = mutableListOf<CleanupItem>()
        val seen = hashSetOf<String>()

        for (dir in captureDirs) {
            if (!dir.isDirectory) continue
            dir.listFiles()?.forEach { file ->
                if (!file.isFile) return@forEach
                if (isExcluded(file.absolutePath) || !seen.add(file.absolutePath)) return@forEach
                val ext = file.extension.lowercase()
                val isImage = ext in IMAGE_EXTENSIONS
                val isRecording = ext in VIDEO_EXTENSIONS
                if (!isImage && !isRecording) return@forEach
                if (file.lastModified() <= cutoff || isRecording) {
                    val rel = ByteFormatter.shortenPath(file.absolutePath, storageRoot.absolutePath)
                    items += CleanupItem.fromSpec(
                        id = "shot:${file.absolutePath}",
                        path = file.absolutePath,
                        category = CleanupCategory.SCREENSHOTS,
                        sizeBytes = file.length(),
                        lastModifiedEpochMs = file.lastModified(),
                        spec = CleanupItemSpec.ScreenCapture(
                            fileName = file.name,
                            relPath = rel,
                            isRecording = isRecording
                        ),
                        strings = strings,
                        isDirectory = false,
                        checkedByDefault = false
                    )
                }
            }
        }
        return items.sortedByDescending { it.sizeBytes }
    }

    fun scanMessagingClutter(storageRoot: File): List<CleanupItem> {
        return messagingCleanerScanner.scan(storageRoot)
    }

    /**
     * The sharper photo can stand in for this one only when it looks the same and was taken within
     * seconds. Two pages of a document also look alike, and both are needed.
     */
    private fun isSameMoment(
        best: PerceptualHasher.PhotoAnalysis,
        other: PerceptualHasher.PhotoAnalysis,
        distance: Int
    ): Boolean {
        val gapMs = kotlin.math.abs(best.file.lastModified() - other.file.lastModified())
        return distance <= maxDHashHammingDistance && gapMs <= SAME_MOMENT_MS
    }

    private fun isInsideAppFolder(root: File, file: File): Boolean {
        val rel = file.absolutePath.removePrefix(root.absolutePath).trimStart('/')
        return rel.startsWith("Android/", ignoreCase = true) ||
            rel.substringBeforeLast('/', "").split('/').any { it.startsWith(".") }
    }

    private fun isScreenRecordingFile(root: File, file: File): Boolean {
        val rel = ByteFormatter.shortenPath(file.absolutePath, root.absolutePath).lowercase()
        val name = file.name.lowercase()
        return rel.contains("screen recordings/") ||
            rel.contains("screenrecorder/") ||
            name.startsWith("screen_recording_") ||
            name.startsWith("screenrecorder_")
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
        const val SAME_MOMENT_MS = 10_000L
        const val DEFAULT_LARGE_VIDEO_BYTES = 100L * 1024L * 1024L // 100 MB

        val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "avi", "3gp", "m4v")
        val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp", "heic")
        val PERCEPTUAL_IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")

        fun partialHeadTailSha256(file: File): String {
            val length = file.length()
            val digest = MessageDigest.getInstance("SHA-256")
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
