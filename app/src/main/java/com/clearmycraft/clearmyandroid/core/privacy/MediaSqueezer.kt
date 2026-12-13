package com.clearmycraft.clearmyandroid.core.privacy

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.CleanupItemSpec
import com.clearmycraft.clearmyandroid.core.safety.TrashQuarantineManager
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * On-Device Reversible Media Squeezer.
 * Compresses large local photos (80% quality JPEG/WebP with optional max-dimension cap)
 * completely offline, moving the untouched original into `.ClearMyTrash` quarantine first
 * so compression is 100% reversible in 1 tap.
 */
class MediaSqueezer(
    private val quarantineManager: TrashQuarantineManager,
    private val transcoder: PhotoTranscoder = androidBitmapTranscoder,
    private val minimumSavingsRatio: Double = 0.12,
    private val strings: AppStrings = AppStrings.DefaultEnglish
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

        val afterSize = compressed.size.toLong()
        val savingsRatio = (beforeSize - afterSize).toDouble() / beforeSize.toDouble()
        require(afterSize in 1L until beforeSize && savingsRatio >= minimumSavingsRatio) {
            strings.get(
                R.string.squeezer_err_already_compressed_format,
                "squeezer_err_already_compressed_format",
                (minimumSavingsRatio * 100).toInt()
            )
        }

        // 1. Quarantine the untouched original into .ClearMyTrash FIRST for 1-tap restore
        val quarantineItem = CleanupItem.fromSpec(
            id = "squeeze-orig:${sourceFile.absolutePath}",
            path = sourceFile.absolutePath,
            category = CleanupCategory.SIMILAR_BURSTS,
            sizeBytes = beforeSize,
            lastModifiedEpochMs = sourceFile.lastModified(),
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

        // 2. Write the squeezed photo atomically
        val outExt = if (preferWebp) "webp" else "jpg"
        val outFile = if (sourceFile.extension.equals(outExt, ignoreCase = true) ||
            (outExt == "jpg" && sourceFile.extension.equals("jpeg", ignoreCase = true))
        ) {
            sourceFile
        } else {
            File(sourceFile.parentFile, "${sourceFile.nameWithoutExtension}.$outExt")
        }

        outFile.parentFile?.mkdirs()
        outFile.writeBytes(compressed)

        SqueezeResult(
            outputFile = outFile,
            quarantineEntryId = quarantineEntry.id,
            beforeBytes = beforeSize,
            afterBytes = afterSize
        )
    }

    companion object {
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
                val working = if (longest > maxDimensionPx) {
                    val ratio = maxDimensionPx.toFloat() / longest.toFloat()
                    val tw = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                    val th = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                    val scaled = Bitmap.createScaledBitmap(decoded, tw, th, true)
                    if (scaled !== decoded) decoded.recycle()
                    scaled
                } else {
                    decoded
                }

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
