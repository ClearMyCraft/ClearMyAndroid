package com.clearmycraft.clearmyandroid.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ByteFormatterAndJsonTest {

    @Test
    fun `ByteFormatter formats bytes across KB MB GB and shortens paths`() {
        assertEquals("512 B", ByteFormatter.format(512L))
        assertEquals("64 KB", ByteFormatter.format(64L * 1024L))
        assertEquals("428.0 MB", ByteFormatter.format(428L * 1024L * 1024L))
        assertEquals("6.42 GB", ByteFormatter.format((6.42 * 1024 * 1024 * 1024).toLong()))
        assertEquals(
            "Android/media/com.whatsapp",
            ByteFormatter.shortenPath("/storage/emulated/0/Android/media/com.whatsapp")
        )
    }

    @Test
    fun `MiniJson round-trips escaped paths quotes and numbers`() {
        val records = listOf(
            mapOf(
                "id" to "q-01",
                "originalPath" to "/storage/emulated/0/Download/file \"quoted\" \\ test\nline.apk",
                "sizeBytes" to 88_080_384L,
                "isDirectory" to false
            )
        )
        val encoded = MiniJson.encodeObjectList(records)
        val decoded = MiniJson.decodeObjectList(encoded)
        assertEquals(1, decoded.size)
        assertEquals("q-01", decoded[0]["id"])
        assertEquals(
            "/storage/emulated/0/Download/file \"quoted\" \\ test\nline.apk",
            decoded[0]["originalPath"]
        )
        assertEquals("88080384", decoded[0]["sizeBytes"])
        assertEquals("false", decoded[0]["isDirectory"])
    }
}
