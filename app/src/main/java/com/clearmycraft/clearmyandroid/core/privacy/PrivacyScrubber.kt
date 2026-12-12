package com.clearmycraft.clearmyandroid.core.privacy

import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Pure-Kotlin offline image metadata scrubber.
 * Losslessly strips EXIF, GPS coordinates, camera serials, device model, Adobe XMP, IPTC,
 * and textual comment chunks from JPEG, PNG, and WebP containers without re-encoding pixels.
 */
object PrivacyScrubber {

    enum class ImageContainerFormat {
        JPEG,
        PNG,
        WEBP,
        UNSUPPORTED
    }

    data class MetadataInspection(
        val format: ImageContainerFormat,
        val hasExif: Boolean,
        val hasGps: Boolean,
        val hasXmpOrIptc: Boolean,
        val metadataBytes: Int,
        val detectedFields: List<String>
    ) {
        val isClean: Boolean
            get() = !hasExif && !hasGps && !hasXmpOrIptc && metadataBytes == 0
    }

    data class ScrubResult(
        val format: ImageContainerFormat,
        val cleanedBytes: ByteArray,
        val strippedByteCount: Int,
        val strippedFields: List<String>
    )

    fun detectFormat(bytes: ByteArray): ImageContainerFormat {
        if (bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8
        ) {
            return ImageContainerFormat.JPEG
        }
        if (bytes.size >= 8 &&
            bytes.sliceArray(0 until 8).contentEquals(PNG_SIGNATURE)
        ) {
            return ImageContainerFormat.PNG
        }
        if (bytes.size >= 12 &&
            bytes.decodeAscii(0, 4) == "RIFF" &&
            bytes.decodeAscii(8, 4) == "WEBP"
        ) {
            return ImageContainerFormat.WEBP
        }
        return ImageContainerFormat.UNSUPPORTED
    }

    fun inspect(bytes: ByteArray): MetadataInspection {
        return when (detectFormat(bytes)) {
            ImageContainerFormat.JPEG -> processJpeg(bytes, emitClean = false).first
            ImageContainerFormat.PNG -> processPng(bytes, emitClean = false).first
            ImageContainerFormat.WEBP -> processWebp(bytes, emitClean = false).first
            ImageContainerFormat.UNSUPPORTED -> MetadataInspection(
                format = ImageContainerFormat.UNSUPPORTED,
                hasExif = false,
                hasGps = false,
                hasXmpOrIptc = false,
                metadataBytes = 0,
                detectedFields = emptyList()
            )
        }
    }

    fun scrubBytes(bytes: ByteArray): ScrubResult {
        val (inspection, cleaned) = when (val fmt = detectFormat(bytes)) {
            ImageContainerFormat.JPEG -> processJpeg(bytes, emitClean = true)
            ImageContainerFormat.PNG -> processPng(bytes, emitClean = true)
            ImageContainerFormat.WEBP -> processWebp(bytes, emitClean = true)
            ImageContainerFormat.UNSUPPORTED -> throw IllegalArgumentException("Unsupported image container format: $fmt")
        }
        val outBytes = cleaned ?: bytes
        val stripped = (bytes.size - outBytes.size).coerceAtLeast(inspection.metadataBytes)
        return ScrubResult(
            format = inspection.format,
            cleanedBytes = outBytes,
            strippedByteCount = stripped,
            strippedFields = inspection.detectedFields
        )
    }

    fun scrubFile(source: File, destination: File): ScrubResult {
        val input = source.readBytes()
        val result = scrubBytes(input)
        destination.parentFile?.mkdirs()
        destination.writeBytes(result.cleanedBytes)
        return result
    }

    // -------------------------------------------------------------------------
    // JPEG lossless APP1 (EXIF/GPS/XMP), APP12, APP13 (IPTC), COM stripper
    // -------------------------------------------------------------------------
    private fun processJpeg(bytes: ByteArray, emitClean: Boolean): Pair<MetadataInspection, ByteArray?> {
        val out = if (emitClean) ByteArrayOutputStream(bytes.size) else null
        out?.write(0xFF)
        out?.write(0xD8)

        var pos = 2
        var hasExif = false
        var hasGps = false
        var hasXmpOrIptc = false
        var strippedBytes = 0
        val fields = linkedSetOf<String>()

        while (pos < bytes.size) {
            if ((bytes[pos].toInt() and 0xFF) != 0xFF) {
                // Unexpected non-marker padding; copy remainder safely
                out?.write(bytes, pos, bytes.size - pos)
                break
            }
            val markerStart = pos
            while (pos < bytes.size && (bytes[pos].toInt() and 0xFF) == 0xFF) {
                pos++
            }
            if (pos >= bytes.size) break
            val marker = bytes[pos].toInt() and 0xFF
            pos++

            // EOI (0xD9) or SOS (0xDA -> rest of file is compressed entropy scan + EOI)
            if (marker == 0xD9) {
                out?.write(0xFF)
                out?.write(0xD9)
                break
            }
            if (marker == 0xDA) {
                out?.write(bytes, markerStart, bytes.size - markerStart)
                break
            }

            // Standalone markers without length payload
            if (marker == 0x01 || marker in 0xD0..0xD8) {
                out?.write(bytes, markerStart, pos - markerStart)
                continue
            }

            if (pos + 2 > bytes.size) {
                out?.write(bytes, markerStart, bytes.size - markerStart)
                break
            }
            val segLen = ((bytes[pos].toInt() and 0xFF) shl 8) or (bytes[pos + 1].toInt() and 0xFF)
            if (segLen < 2 || pos + segLen > bytes.size) {
                out?.write(bytes, markerStart, bytes.size - markerStart)
                break
            }

            val payloadStart = pos + 2
            val payloadLen = segLen - 2
            val totalSegmentBytes = (pos + segLen) - markerStart

            val shouldStrip = when (marker) {
                0xE1 -> { // APP1: EXIF / TIFF / GPS or Adobe XMP
                    if (payloadLen >= 6 && bytes.decodeAscii(payloadStart, 4) == "Exif") {
                        hasExif = true
                        fields += "EXIF Header"
                        val tiffTags = inspectTiffTags(bytes, payloadStart + 6, payloadLen - 6)
                        if (tiffTags.first) hasGps = true
                        fields.addAll(tiffTags.second)
                    } else if (payloadLen >= 28 && bytes.decodeAscii(payloadStart, 28).startsWith("http://ns.adobe.com/xap/")) {
                        hasXmpOrIptc = true
                        fields += "Adobe XMP Metadata"
                    } else {
                        hasExif = true
                        fields += "APP1 Metadata"
                    }
                    true
                }
                0xEC -> { // APP12 Picture Info
                    fields += "APP12 Device Info"
                    true
                }
                0xED -> { // APP13 Photoshop / IPTC
                    hasXmpOrIptc = true
                    fields += "IPTC Author & Location"
                    true
                }
                0xFE -> { // COM JPEG Comment
                    fields += "JPEG Text Comment"
                    true
                }
                else -> false
            }

            if (shouldStrip) {
                strippedBytes += totalSegmentBytes
            } else {
                out?.write(bytes, markerStart, totalSegmentBytes)
            }

            pos += segLen
        }

        val inspection = MetadataInspection(
            format = ImageContainerFormat.JPEG,
            hasExif = hasExif,
            hasGps = hasGps,
            hasXmpOrIptc = hasXmpOrIptc,
            metadataBytes = strippedBytes,
            detectedFields = fields.toList()
        )
        return inspection to out?.toByteArray()
    }

    // -------------------------------------------------------------------------
    // PNG lossless eXIf, tEXt, zTXt, iTXt, tIME chunk stripper
    // -------------------------------------------------------------------------
    private fun processPng(bytes: ByteArray, emitClean: Boolean): Pair<MetadataInspection, ByteArray?> {
        val out = if (emitClean) ByteArrayOutputStream(bytes.size) else null
        out?.write(PNG_SIGNATURE)

        var pos = 8
        var hasExif = false
        var hasGps = false
        var hasXmpOrIptc = false
        var strippedBytes = 0
        val fields = linkedSetOf<String>()

        while (pos + 8 <= bytes.size) {
            val chunkStart = pos
            val length = bytes.readBeInt32(pos)
            val chunkType = bytes.decodeAscii(pos + 4, 4)
            val totalChunkBytes = 12 + length
            if (length < 0 || chunkStart + totalChunkBytes > bytes.size) {
                out?.write(bytes, chunkStart, bytes.size - chunkStart)
                break
            }

            val payloadStart = pos + 8
            val shouldStrip = when (chunkType) {
                "eXIf" -> {
                    hasExif = true
                    fields += "PNG eXIf Chunk"
                    val tiffTags = inspectTiffTags(bytes, payloadStart, length)
                    if (tiffTags.first) hasGps = true
                    fields.addAll(tiffTags.second)
                    true
                }
                "tEXt", "zTXt", "iTXt" -> {
                    val snippet = bytes.decodeAscii(payloadStart, minOf(length, 48))
                    if (snippet.contains("XML:com.adobe.xmp", ignoreCase = true) || snippet.contains("xmp", ignoreCase = true)) {
                        hasXmpOrIptc = true
                        fields += "PNG XMP Metadata ($chunkType)"
                    } else {
                        fields += "PNG Text Metadata ($chunkType)"
                    }
                    true
                }
                "tIME" -> {
                    fields += "Timestamp Chunk (tIME)"
                    true
                }
                else -> false
            }

            if (shouldStrip) {
                strippedBytes += totalChunkBytes
            } else {
                out?.write(bytes, chunkStart, totalChunkBytes)
            }

            pos += totalChunkBytes
            if (chunkType == "IEND") break
        }

        val inspection = MetadataInspection(
            format = ImageContainerFormat.PNG,
            hasExif = hasExif,
            hasGps = hasGps,
            hasXmpOrIptc = hasXmpOrIptc,
            metadataBytes = strippedBytes,
            detectedFields = fields.toList()
        )
        return inspection to out?.toByteArray()
    }

    // -------------------------------------------------------------------------
    // WebP lossless RIFF EXIF & XMP chunk stripper (updates VP8X flags & RIFF size)
    // -------------------------------------------------------------------------
    private fun processWebp(bytes: ByteArray, emitClean: Boolean): Pair<MetadataInspection, ByteArray?> {
        val subChunksOut = if (emitClean) ByteArrayOutputStream(bytes.size) else null
        var pos = 12
        var hasExif = false
        var hasGps = false
        var hasXmp = false
        var strippedBytes = 0
        val fields = linkedSetOf<String>()

        while (pos + 8 <= bytes.size) {
            val chunkFourCc = bytes.decodeAscii(pos, 4)
            val chunkSize = bytes.readLeInt32(pos + 4)
            val paddedSize = chunkSize + (chunkSize and 1)
            val totalBytes = 8 + paddedSize
            if (chunkSize < 0 || pos + 8 + chunkSize > bytes.size) {
                subChunksOut?.write(bytes, pos, bytes.size - pos)
                break
            }

            val payloadStart = pos + 8
            when (chunkFourCc) {
                "EXIF" -> {
                    hasExif = true
                    fields += "WebP EXIF Chunk"
                    val tiffOffset = if (chunkSize >= 6 && bytes.decodeAscii(payloadStart, 4) == "Exif") 6 else 0
                    val tiffTags = inspectTiffTags(bytes, payloadStart + tiffOffset, chunkSize - tiffOffset)
                    if (tiffTags.first) hasGps = true
                    fields.addAll(tiffTags.second)
                    strippedBytes += minOf(totalBytes, bytes.size - pos)
                }
                "XMP " -> {
                    hasXmp = true
                    fields += "WebP XMP Chunk"
                    strippedBytes += minOf(totalBytes, bytes.size - pos)
                }
                "VP8X" -> {
                    if (subChunksOut != null && chunkSize >= 10) {
                        val copyLen = minOf(totalBytes, bytes.size - pos)
                        val patched = bytes.copyOfRange(pos, pos + copyLen)
                        // Clear EXIF (0x08) and XMP (0x04) feature flags in VP8X flags byte
                        patched[8] = (patched[8].toInt() and 0xF3).toByte()
                        subChunksOut.write(patched)
                    }
                }
                else -> {
                    val copyLen = minOf(totalBytes, bytes.size - pos)
                    subChunksOut?.write(bytes, pos, copyLen)
                }
            }

            pos += totalBytes
        }

        val cleanedFile = if (subChunksOut != null) {
            val body = subChunksOut.toByteArray()
            val riffPayloadSize = 4 + body.size // "WEBP" + subchunks
            ByteArrayOutputStream(12 + body.size).apply {
                write("RIFF".toByteArray(Charsets.US_ASCII))
                write(
                    byteArrayOf(
                        (riffPayloadSize and 0xFF).toByte(),
                        ((riffPayloadSize ushr 8) and 0xFF).toByte(),
                        ((riffPayloadSize ushr 16) and 0xFF).toByte(),
                        ((riffPayloadSize ushr 24) and 0xFF).toByte()
                    )
                )
                write("WEBP".toByteArray(Charsets.US_ASCII))
                write(body)
            }.toByteArray()
        } else {
            null
        }

        val inspection = MetadataInspection(
            format = ImageContainerFormat.WEBP,
            hasExif = hasExif,
            hasGps = hasGps,
            hasXmpOrIptc = hasXmp,
            metadataBytes = strippedBytes,
            detectedFields = fields.toList()
        )
        return inspection to cleanedFile
    }

    /**
     * Parses TIFF IFD0 directory entries inside an EXIF block to detect GPS (`0x8825`),
     * Camera Make/Model (`0x010F`/`0x0110`), Serial/MakerNote, Author, and Timestamps.
     */
    private fun inspectTiffTags(bytes: ByteArray, tiffStart: Int, tiffLen: Int): Pair<Boolean, List<String>> {
        if (tiffLen < 8 || tiffStart + tiffLen > bytes.size) return false to emptyList()
        val byteOrder = bytes.decodeAscii(tiffStart, 2)
        val littleEndian = when (byteOrder) {
            "II" -> true
            "MM" -> false
            else -> return false to emptyList()
        }
        val magic = readUInt16(bytes, tiffStart + 2, littleEndian)
        if (magic != 42) return false to emptyList()

        val ifd0RelOffset = readInt32(bytes, tiffStart + 4, littleEndian)
        if (ifd0RelOffset < 8 || ifd0RelOffset + 2 > tiffLen) return false to emptyList()

        var hasGps = false
        val detected = linkedSetOf<String>()

        fun scanIfd(relOffset: Int) {
            val abs = tiffStart + relOffset
            if (relOffset < 8 || abs + 2 > tiffStart + tiffLen) return
            val entryCount = readUInt16(bytes, abs, littleEndian).coerceAtMost(128)
            var entryPos = abs + 2
            for (i in 0 until entryCount) {
                if (entryPos + 12 > tiffStart + tiffLen) break
                val tag = readUInt16(bytes, entryPos, littleEndian)
                when (tag) {
                    0x8825 -> {
                        hasGps = true
                        detected += "GPS Coordinates"
                    }
                    0x010F, 0x0110 -> detected += "Device Make & Model"
                    0x0131 -> detected += "Capture Software"
                    0x0132, 0x9003, 0x9004 -> detected += "Capture Timestamp"
                    0x013B, 0x8298 -> detected += "Author / Owner"
                    0x927C, 0xA431, 0xA434 -> detected += "Camera Serial / Lens Info"
                    0x8769 -> {
                        detected += "EXIF Camera SubIFD"
                        val subOffset = readInt32(bytes, entryPos + 8, littleEndian)
                        if (subOffset != relOffset) {
                            scanIfd(subOffset)
                        }
                    }
                }
                entryPos += 12
            }
        }

        scanIfd(ifd0RelOffset)
        return hasGps to detected.toList()
    }

    private val PNG_SIGNATURE = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    private fun ByteArray.decodeAscii(offset: Int, length: Int): String {
        if (offset < 0 || length <= 0 || offset + length > size) return ""
        return String(this, offset, length, Charsets.ISO_8859_1)
    }

    private fun ByteArray.readBeInt32(offset: Int): Int {
        return ((this[offset].toInt() and 0xFF) shl 24) or
            ((this[offset + 1].toInt() and 0xFF) shl 16) or
            ((this[offset + 2].toInt() and 0xFF) shl 8) or
            (this[offset + 3].toInt() and 0xFF)
    }

    private fun ByteArray.readLeInt32(offset: Int): Int {
        return (this[offset].toInt() and 0xFF) or
            ((this[offset + 1].toInt() and 0xFF) shl 8) or
            ((this[offset + 2].toInt() and 0xFF) shl 16) or
            ((this[offset + 3].toInt() and 0xFF) shl 24)
    }

    private fun readUInt16(bytes: ByteArray, offset: Int, littleEndian: Boolean): Int {
        return if (littleEndian) {
            (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
        } else {
            ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
        }
    }

    private fun readInt32(bytes: ByteArray, offset: Int, littleEndian: Boolean): Int {
        return if (littleEndian) bytes.readLeInt32(offset) else bytes.readBeInt32(offset)
    }
}
