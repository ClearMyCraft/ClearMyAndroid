package com.clearmycraft.clearmyandroid.core.scanner

import android.graphics.BitmapFactory
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * Pure-Kotlin 64-bit Perceptual Difference Hash (`dHash`) and 2D Discrete Laplacian
 * Blur Variance detector. Operates on lightweight downsampled grayscale luminance matrices.
 */
object PerceptualHasher {

    data class GrayscaleMatrix(
        val width: Int,
        val height: Int,
        val luma: IntArray
    ) {
        fun at(x: Int, y: Int): Int = luma[y * width + x]
    }

    fun interface ImageLuminanceLoader {
        fun loadLuminance(file: File): GrayscaleMatrix?
    }

    data class PhotoAnalysis(
        val file: File,
        val dHash64: Long,
        val laplacianVariance: Double
    )

    data class SimilarPhotoCluster(
        val anchorHash64: Long,
        val bestSharpestPhoto: PhotoAnalysis,
        val similarAlternatives: List<PhotoAnalysis>
    )

    /**
     * Android `BitmapFactory` loader using `inJustDecodeBounds` + power-of-two `inSampleSize`
     * so 50 MP camera photos decode into a tiny ~128-256 px thumbnail buffer (< 256 KB RAM).
     */
    val androidBitmapLoader = ImageLuminanceLoader { file ->
        runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
            val srcW = boundsOpts.outWidth
            val srcH = boundsOpts.outHeight
            if (srcW <= 4 || srcH <= 4) return@runCatching null

            var sampleSize = 1
            val maxTarget = 256
            while ((srcW / (sampleSize * 2)) >= maxTarget && (srcH / (sampleSize * 2)) >= maxTarget) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, decodeOpts) ?: return@runCatching null
            try {
                val w = bmp.width
                val h = bmp.height
                if (w < 9 || h < 8) return@runCatching null
                val argb = IntArray(w * h)
                bmp.getPixels(argb, 0, w, 0, 0, w, h)
                val luma = IntArray(w * h)
                for (i in argb.indices) {
                    val px = argb[i]
                    val r = (px ushr 16) and 0xFF
                    val g = (px ushr 8) and 0xFF
                    val b = px and 0xFF
                    luma[i] = (77 * r + 150 * g + 29 * b) ushr 8
                }
                GrayscaleMatrix(w, h, luma)
            } finally {
                bmp.recycle()
            }
        }.getOrNull()
    }

    /**
     * Computes a 64-bit horizontal gradient difference hash (`dHash`) by area-resampling
     * the image to a `9 x 8` luminance grid and comparing adjacent horizontal cells.
     */
    fun computeDHash64(matrix: GrayscaleMatrix): Long {
        val resampled = resampleArea(matrix, targetW = 9, targetH = 8)
        var hash = 0L
        var bitIndex = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = resampled.at(x, y)
                val right = resampled.at(x + 1, y)
                if (left > right) {
                    hash = hash or (1L shl bitIndex)
                }
                bitIndex++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    /**
     * Computes 2D discrete Laplacian variance (`[0, 1, 0; 1, -4, 1; 0, 1, 0]`) across
     * a normalized `<= 128 x 128` grid. Lower variance indicates out-of-focus or motion blur.
     */
    fun computeLaplacianVariance(matrix: GrayscaleMatrix): Double {
        if (matrix.width < 3 || matrix.height < 3) return 0.0
        val normW = min(matrix.width, 128)
        val normH = min(matrix.height, 128)
        val grid = if (matrix.width != normW || matrix.height != normH) {
            resampleArea(matrix, normW, normH)
        } else {
            matrix
        }

        var count = 0L
        var sum = 0.0
        var sumSq = 0.0
        for (y in 1 until grid.height - 1) {
            for (x in 1 until grid.width - 1) {
                val center = grid.at(x, y)
                val lap = grid.at(x - 1, y) +
                    grid.at(x + 1, y) +
                    grid.at(x, y - 1) +
                    grid.at(x, y + 1) -
                    (4 * center)
                val d = lap.toDouble()
                sum += d
                sumSq += d * d
                count++
            }
        }
        if (count == 0L) return 0.0
        val mean = sum / count.toDouble()
        return max(0.0, (sumSq / count.toDouble()) - (mean * mean))
    }

    /**
     * Clusters perceptually similar photos (e.g. camera bursts) whose 64-bit dHashes fall
     * within `maxHammingDistance`, keeping the sharpest photo (highest Laplacian variance)
     * as the preserved best shot.
     */
    fun clusterSimilarPhotos(
        analyses: List<PhotoAnalysis>,
        maxHammingDistance: Int = 8,
        maxCaptureGapMs: Long = 6L * 3600L * 1000L
    ): List<SimilarPhotoCluster> {
        if (analyses.size < 2) return emptyList()
        val sorted = analyses.sortedBy { it.file.lastModified() }
        val visited = BooleanArray(sorted.size)
        val clusters = mutableListOf<SimilarPhotoCluster>()

        for (i in sorted.indices) {
            if (visited[i]) continue
            val seed = sorted[i]
            val members = mutableListOf(seed)
            visited[i] = true

            for (j in i + 1 until sorted.size) {
                if (visited[j]) continue
                val candidate = sorted[j]
                val timeDelta = kotlin.math.abs(candidate.file.lastModified() - seed.file.lastModified())
                if (timeDelta <= maxCaptureGapMs &&
                    hammingDistance(seed.dHash64, candidate.dHash64) <= maxHammingDistance
                ) {
                    members += candidate
                    visited[j] = true
                }
            }

            if (members.size >= 2) {
                val rankedBySharpness = members.sortedWith(
                    compareByDescending<PhotoAnalysis> { it.laplacianVariance }
                        .thenBy { it.file.lastModified() }
                )
                clusters += SimilarPhotoCluster(
                    anchorHash64 = rankedBySharpness.first().dHash64,
                    bestSharpestPhoto = rankedBySharpness.first(),
                    similarAlternatives = rankedBySharpness.drop(1)
                )
            }
        }

        return clusters
    }

    fun resampleArea(src: GrayscaleMatrix, targetW: Int, targetH: Int): GrayscaleMatrix {
        val out = IntArray(targetW * targetH)
        val scaleX = src.width.toDouble() / targetW.toDouble()
        val scaleY = src.height.toDouble() / targetH.toDouble()

        for (ty in 0 until targetH) {
            val sy0 = (ty * scaleY).toInt().coerceIn(0, src.height - 1)
            val sy1 = max(sy0 + 1, ((ty + 1) * scaleY).toInt().coerceAtMost(src.height))
            for (tx in 0 until targetW) {
                val sx0 = (tx * scaleX).toInt().coerceIn(0, src.width - 1)
                val sx1 = max(sx0 + 1, ((tx + 1) * scaleX).toInt().coerceAtMost(src.width))
                var acc = 0L
                var samples = 0
                for (yy in sy0 until sy1) {
                    val rowBase = yy * src.width
                    for (xx in sx0 until sx1) {
                        acc += src.luma[rowBase + xx]
                        samples++
                    }
                }
                out[ty * targetW + tx] = if (samples > 0) (acc / samples).toInt() else 0
            }
        }
        return GrayscaleMatrix(targetW, targetH, out)
    }
}
