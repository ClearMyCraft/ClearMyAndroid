package com.clearmycraft.clearmyandroid.core.privacy

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class PrivacyScrubberAndClipboardTest {

    private fun buildTiffWithGpsAndModel(): ByteArray {
        // Little-endian TIFF header ("II", 42, offset=8) + IFD0 with 2 tags:
        //   0x0110 (Model) and 0x8825 (GPSInfo IFD pointer)
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf('I'.code.toByte(), 'I'.code.toByte(), 0x2A, 0x00, 0x08, 0x00, 0x00, 0x00))
        // Entry count = 2 (LE)
        out.write(byteArrayOf(0x02, 0x00))
        // Entry 1: Tag 0x0110 (Model), Type 2 (ASCII), Count 4, Value "PXL\0"
        out.write(
            byteArrayOf(
                0x10, 0x01, 0x02, 0x00,
                0x04, 0x00, 0x00, 0x00,
                'P'.code.toByte(), 'X'.code.toByte(), 'L'.code.toByte(), 0x00
            )
        )
        // Entry 2: Tag 0x8825 (GPS IFD), Type 4 (LONG), Count 1, Offset 38
        out.write(
            byteArrayOf(
                0x25, 0x88.toByte(), 0x04, 0x00,
                0x01, 0x00, 0x00, 0x00,
                0x26, 0x00, 0x00, 0x00
            )
        )
        // Next IFD = 0
        out.write(byteArrayOf(0x00, 0x00, 0x00, 0x00))
        return out.toByteArray()
    }

    @Test
    fun `PrivacyScrubber strips JPEG APP1 EXIF GPS APP13 IPTC and COM losslessly`() {
        val jfifPayload = byteArrayOf(
            'J'.code.toByte(), 'F'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 0x00,
            0x01, 0x02, 0x00, 0x00, 0x48, 0x00, 0x48, 0x00, 0x00
        )
        val exifPayload = ByteArrayOutputStream().apply {
            write("Exif\u0000\u0000".toByteArray(Charsets.US_ASCII))
            write(buildTiffWithGpsAndModel())
        }.toByteArray()
        val iptcPayload = "Photoshop 3.0\u00008BIM".toByteArray(Charsets.US_ASCII)
        val commentPayload = "Shot at secret GPS coordinates".toByteArray(Charsets.US_ASCII)
        val compressedScan = byteArrayOf(
            0xFF.toByte(), 0xDA.toByte(), 0x00, 0x08, 0x01, 0x01, 0x00, 0x00, 0x3F, 0x00,
            0xA5.toByte(), 0x5A, 0xFF.toByte(), 0x00, 0x7E,
            0xFF.toByte(), 0xD9.toByte()
        )

        fun writeSegment(out: ByteArrayOutputStream, marker: Int, payload: ByteArray) {
            val len = payload.size + 2
            out.write(0xFF)
            out.write(marker)
            out.write((len ushr 8) and 0xFF)
            out.write(len and 0xFF)
            out.write(payload)
        }

        val rawJpeg = ByteArrayOutputStream().apply {
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
            writeSegment(this, 0xE0, jfifPayload) // APP0 JFIF (keep)
            writeSegment(this, 0xE1, exifPayload) // APP1 EXIF+GPS (strip)
            writeSegment(this, 0xED, iptcPayload) // APP13 IPTC (strip)
            writeSegment(this, 0xFE, commentPayload) // COM (strip)
            write(compressedScan) // SOS + pixels + EOI (keep exact)
        }.toByteArray()

        val before = PrivacyScrubber.inspect(rawJpeg)
        assertTrue(before.hasExif)
        assertTrue(before.hasGps)
        assertTrue(before.hasXmpOrIptc)
        assertTrue(before.detectedFields.contains("GPS Coordinates"))

        val scrubbed = PrivacyScrubber.scrubBytes(rawJpeg)
        assertTrue(scrubbed.strippedByteCount > exifPayload.size)

        val after = PrivacyScrubber.inspect(scrubbed.cleanedBytes)
        assertTrue("Scrubbed JPEG must contain zero EXIF/GPS/IPTC segments", after.isClean)

        // Expected clean JPEG is SOI + APP0(JFIF) + compressedScan byte-for-byte
        val expectedClean = ByteArrayOutputStream().apply {
            write(byteArrayOf(0xFF.toByte(), 0xD8.toByte()))
            writeSegment(this, 0xE0, jfifPayload)
            write(compressedScan)
        }.toByteArray()
        assertArrayEquals(expectedClean, scrubbed.cleanedBytes)
    }

    @Test
    fun `PrivacyScrubber strips PNG eXIf tEXt and tIME chunks while preserving IHDR IDAT IEND`() {
        fun pngChunk(type: String, data: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            val len = data.size
            out.write(byteArrayOf(((len ushr 24) and 0xFF).toByte(), ((len ushr 16) and 0xFF).toByte(), ((len ushr 8) and 0xFF).toByte(), (len and 0xFF).toByte()))
            out.write(type.toByteArray(Charsets.US_ASCII))
            out.write(data)
            out.write(byteArrayOf(0x11, 0x22, 0x33, 0x44)) // synthetic 4-byte CRC slot
            return out.toByteArray()
        }

        val sig = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val ihdr = pngChunk("IHDR", ByteArray(13) { 1 })
        val exif = pngChunk("eXIf", buildTiffWithGpsAndModel())
        val text = pngChunk("tEXt", "Author\u0000Jane Doe".toByteArray(Charsets.US_ASCII))
        val time = pngChunk("tIME", ByteArray(7) { 2 })
        val idat = pngChunk("IDAT", byteArrayOf(0x78, 0x9C.toByte(), 0x03, 0x00, 0x00, 0x00, 0x01))
        val iend = pngChunk("IEND", ByteArray(0))

        val rawPng = ByteArrayOutputStream().apply {
            write(sig); write(ihdr); write(exif); write(text); write(time); write(idat); write(iend)
        }.toByteArray()

        val before = PrivacyScrubber.inspect(rawPng)
        assertTrue(before.hasExif)
        assertTrue(before.hasGps)

        val scrubbed = PrivacyScrubber.scrubBytes(rawPng)
        assertTrue(PrivacyScrubber.inspect(scrubbed.cleanedBytes).isClean)

        val expectedClean = ByteArrayOutputStream().apply {
            write(sig); write(ihdr); write(idat); write(iend)
        }.toByteArray()
        assertArrayEquals(expectedClean, scrubbed.cleanedBytes)
    }

    @Test
    fun `PrivacyScrubber strips WebP EXIF and XMP chunks clears VP8X flags and updates RIFF size`() {
        fun riffChunk(fourCc: String, payload: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            out.write(fourCc.toByteArray(Charsets.US_ASCII))
            val s = payload.size
            out.write(byteArrayOf((s and 0xFF).toByte(), ((s ushr 8) and 0xFF).toByte(), ((s ushr 16) and 0xFF).toByte(), ((s ushr 24) and 0xFF).toByte()))
            out.write(payload)
            if (s % 2 == 1) out.write(0)
            return out.toByteArray()
        }

        // VP8X flags byte with EXIF (0x08) | XMP (0x04) | Alpha (0x10) = 0x1C
        val vp8x = riffChunk("VP8X", byteArrayOf(0x1C, 0, 0, 0, 15, 0, 0, 15, 0, 0))
        val vp8 = riffChunk("VP8 ", byteArrayOf(0x30, 0x01, 0x00, 0x9D.toByte(), 0x01, 0x2A))
        val exif = riffChunk("EXIF", buildTiffWithGpsAndModel())
        val xmp = riffChunk("XMP ", "<x:xmpmeta/>".toByteArray(Charsets.US_ASCII))

        val body = ByteArrayOutputStream().apply {
            write(vp8x); write(vp8); write(exif); write(xmp)
        }.toByteArray()
        val riffLen = 4 + body.size
        val rawWebp = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray(Charsets.US_ASCII))
            write(byteArrayOf((riffLen and 0xFF).toByte(), ((riffLen ushr 8) and 0xFF).toByte(), ((riffLen ushr 16) and 0xFF).toByte(), ((riffLen ushr 24) and 0xFF).toByte()))
            write("WEBP".toByteArray(Charsets.US_ASCII))
            write(body)
        }.toByteArray()

        val before = PrivacyScrubber.inspect(rawWebp)
        assertTrue(before.hasExif)
        assertTrue(before.hasGps)
        assertTrue(before.hasXmpOrIptc)

        val scrubbed = PrivacyScrubber.scrubBytes(rawWebp)
        assertTrue(PrivacyScrubber.inspect(scrubbed.cleanedBytes).isClean)
        // Verify VP8X flags byte (at offset 12 + 8 = 20) kept Alpha (0x10) while clearing EXIF (0x08) & XMP (0x04)
        assertEquals(0x10, scrubbed.cleanedBytes[20].toInt() and 0xFF)
    }

    @Test
    fun `ClipboardSanitizer strips tracking parameters while preserving real query parameters and fragments`() {
        val dirtyText = "Check this clip https://video.example.com/watch?v=9bZkp7q19f0&utm_source=share&fbclid=IwAR123&t=48s&igshid=abc99&gclid=xyz#comments right now!"
        val res = ClipboardSanitizer.sanitizeText(dirtyText)

        assertTrue(res.wasModified)
        assertEquals(1, res.cleanedUrlCount)
        assertEquals(
            "Check this clip https://video.example.com/watch?v=9bZkp7q19f0&t=48s#comments right now!",
            res.cleanedText
        )
        assertEquals(listOf("utm_source", "fbclid", "igshid", "gclid"), res.removedParameters)

        val alreadyClean = ClipboardSanitizer.sanitizeText("https://clearmycraft.com/clearmyandroid?tab=shield")
        assertFalse(alreadyClean.wasModified)
    }
}
