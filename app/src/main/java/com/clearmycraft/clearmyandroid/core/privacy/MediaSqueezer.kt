package com.clearmycraft.clearmyandroid.core.privacy

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.safety.TrashQuarantineManager
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * On-Device Reversible Media Squeezer.
 * Compresses large local photos (80% quality JPEG/WebP with optional max-dimension cap)
 * completely offline. The smaller photo is written next to the original first, then the untouched
 * original moves into `.ClearMyTrash`, so there is a complete photo in place at every moment.
 */
class MediaSqueezer(
    private val quarantineManager: TrashQuarantineManager,
    private val transcoder: PhotoTranscoder = androidBitmapTranscoder,
    private val minimumSavingsRatio: Double = 0.12,
    private val strings: AppStrings = AppStrings.DefaultEnglish,
    private val copyMetadata: (ByteArray, File) -> Unit = { source, target -> copyExif(source, target) }
) {

    fun interface PhotoTranscoder {
        fun transcode(
            sourceBytes: ByteArray,
            qualityPercent: Int,
            maxDimensionPx: Int,
            preferWebp: Boolean
        ): ByteArray?
    }

    data class SqueezeResult(
        val outputFile: File,
        val quarantineEntryId: String,
        val beforeBytes: Long,
        val afterBytes: Long
    ) {
        val savedBytes: Long
            get() = (beforeBytes - afterBytes).coerceAtLeast(0L)

        val savedPercent: Int
            get() = if (beforeBytes <= 0L) 0 else ((savedBytes * 100.0) / beforeBytes.toDouble()).roundToInt()
    }

    fun squeezePhoto(
        sourceFile: File,
        qualityPercent: Int = 80,
        maxDimensionPx: Int = 2560,
        preferWebp: Boolean = false
    ): Result<SqueezeResult> = runCatching {
        require(sourceFile.exists() && sourceFile.isFile) {
            strings.get(R.string.squeezer_err_missing_format, "squeezer_err_missing_format", sourceFile.absolutePath)
        }
        val originalBytes = sourceFile.readBytes()
        val beforeSize = originalBytes.size.toLong()
        require(beforeSize > 0L) {
            strings.get(R.string.squeezer_err_empty, "squeezer_err_empty")
        }

        val compressed = transcoder.transcode(
            sourceBytes = originalBytes,
            qualityPercent = qualityPercent.coerceIn(40, 95),
            maxDimensionPx = maxDimensionPx.coerceAtLeast(512),
            preferWebp = preferWebp
        ) ?: error(strings.get(R.string.squeezer_err_decode, "squeezer_err_decode"))

        val outFile = targetFor(sourceFile, if (preferWebp) "webp" else "jpg")
        val draft = File(sourceFile.parentFile, ".clearmy-${outFile.name}")
        try {
            replaceWithDraft(sourceFile, originalBytes, compressed, draft, outFile)
        } finally {
            draft.delete()
        }
    }

    private fun replaceWithDraft(
        sourceFile: File,
        originalBytes: ByteArray,
        compressed: ByteArray,
        draft: File,
        outFile: File
    ): SqueezeResult {
        val beforeSize = originalBytes.size.toLong()
        val takenAt = sourceFile.lastModified()
        draft.writeBytes(compressed)
        copyMetadata(originalBytes, draft)
        val afterSize = draft.length()
        val savingsRatio = (beforeSize - afterSize).toDouble() / beforeSize.toDouble()
        require(afterSize in 1L until beforeSize && savingsRatio >= minimumSavingsRatio) {
            strings.get(
                R.string.squeezer_err_already_compressed_format,
                "squeezer_err_already_compressed_format",
                (minimumSavingsRatio * 100).toInt()
            )
        }

        val quarantineItem = CleanupItem.fromSpec(
            id = "squeeze-orig:${sourceFile.absolutePath}",
            path = sourceFile.absolutePath,
            category = CleanupCategory.SIMILAR_BURSTS,
            sizeBytes = beforeSize,
            lastModifiedEpochMs = takenAt,
            spec = CleanupItemSpec.PreSqueezeOriginal(
                fileName = sourceFile.name,
                fullPath = sourceFile.absolutePath
            ),
            strings = strings
        )
        val quarantineEntry = quarantineManager.quarantine(
            item = quarantineItem,
            categoryKeyOverride = "SQUEEZER_ORIGINAL",
            squeezeOriginalFileName = sourceFile.name,
            strings = strings
        ).getOrThrow()

        if (!draft.renameTo(outFile)) {
            quarantineManager.restore(quarantineEntry.id)
            error(strings.get(R.string.squeezer_err_save, "squeezer_err_save"))
        }
        // Galleries without a capture date in the file sort by this.
        outFile.setLastModified(takenAt)

        return SqueezeResult(
            outputFile = outFile,
            quarantineEntryId = quarantineEntry.id,
            beforeBytes = beforeSize,
            afterBytes = afterSize
        )
    }

    /** The original's own name, or a free one next to it. Never the name of another photo. */
    private fun targetFor(sourceFile: File, extension: String): File {
        val current = sourceFile.extension.lowercase()
        if (current == extension || (extension == "jpg" && current == "jpeg")) return sourceFile
        val base = sourceFile.nameWithoutExtension
        return generateSequence(0) { it + 1 }
            .map { n -> File(sourceFile.parentFile, if (n == 0) "$base.$extension" else "$base ($n).$extension") }
            .first { !it.exists() }
    }

    companion object {
        /** What a gallery needs to sort a photo and show where it was taken. */
        private val KEPT_EXIF_TAGS = listOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            "OffsetTime",
            "OffsetTimeOriginal",
            "OffsetTimeDigitized",
            ExifInterface.TAG_SUBSEC_TIME_ORIGINAL,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF
        )

        /** Best effort: Android 10 and older cannot write these tags into WebP files. */
        private fun copyExif(sourceBytes: ByteArray, target: File) {
            val backup = target.readBytes()
            runCatching {
                val from = ExifInterface(ByteArrayInputStream(sourceBytes))
                val to = ExifInterface(target.absolutePath)
                for (tag in KEPT_EXIF_TAGS) {
                    from.getAttribute(tag)?.let { to.setAttribute(tag, it) }
                }
                to.saveAttributes()
            }.onFailure { target.writeBytes(backup) }
        }

        /** Cameras store a portrait photo lying on its side plus a note to turn it. */
        private fun uprightMatrix(sourceBytes: ByteArray): Matrix? {
            val orientation = runCatching {
                ExifInterface(ByteArrayInputStream(sourceBytes))
                    .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(-90f)
                    matrix.postScale(-1f, 1f)
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                else -> return null
            }
            return matrix
        }

        val androidBitmapTranscoder = PhotoTranscoder { sourceBytes, qualityPercent, maxDimensionPx, preferWebp ->
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

                var sample = 1
                while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxDimensionPx) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, opts)
                    ?: return@runCatching null

                val longest = max(decoded.width, decoded.height)
                val resized = if (longest > maxDimensionPx) {
                    val ratio = maxDimensionPx.toFloat() / longest.toFloat()
                    val tw = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                    val th = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(decoded, tw, th, true)
                    if (scaled !== decoded) decoded.recycle()
                    scaled
                } else {
                    decoded
                }
                val working = uprightMatrix(sourceBytes)?.let { matrix ->
                    Bitmap.createBitmap(resized, 0, 0, resized.width, resized.height, matrix, true)
                        .also { if (it !== resized) resized.recycle() }
                } ?: resized

                try {
                    val out = ByteArrayOutputStream(sourceBytes.size / 2)
                    val format = if (preferWebp) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                    } else {
                        Bitmap.CompressFormat.JPEG
                    }
                    working.compress(format, qualityPercent, out)
                    out.toByteArray()
                } finally {
                    working.recycle()
                }
            }.getOrNull()
        }
    }
}
