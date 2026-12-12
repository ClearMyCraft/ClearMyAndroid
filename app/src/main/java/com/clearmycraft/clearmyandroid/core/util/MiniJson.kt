package com.clearmycraft.clearmyandroid.core.util

/**
 * Lightweight, zero-dependency RFC-8259 JSON codec for quarantine manifests and exclusion stores.
 * Works identically on Android runtime and pure JVM JUnit4 tests (without Android org.json stubs).
 */
object MiniJson {

    fun escapeString(value: String): String {
        val sb = StringBuilder(value.length + 8)
        sb.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> {
                    if (ch.code < 0x20) {
                        sb.append(String.format("\\u%04x", ch.code))
                    } else {
                        sb.append(ch)
                    }
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    fun encodeObjectList(records: List<Map<String, Any?>>): String {
        val sb = StringBuilder()
        sb.append("[\n")
        records.forEachIndexed { idx, map ->
            sb.append("  {")
            val entries = map.entries.toList()
            entries.forEachIndexed { eIdx, (k, v) ->
                sb.append(escapeString(k)).append(": ")
                when (v) {
                    null -> sb.append("null")
                    is Boolean -> sb.append(v)
                    is Number -> sb.append(v)
                    else -> sb.append(escapeString(v.toString()))
                }
                if (eIdx < entries.lastIndex) sb.append(", ")
            }
            sb.append("}")
            if (idx < records.lastIndex) sb.append(",")
            sb.append("\n")
        }
        sb.append("]")
        return sb.toString()
    }

    fun decodeObjectList(json: String): List<Map<String, String>> {
        val parser = Parser(json)
        return parser.parseArrayOfObjects()
    }

    private class Parser(private val src: String) {
        private var pos = 0

        fun parseArrayOfObjects(): List<Map<String, String>> {
            skipWs()
            if (pos >= src.length) return emptyList()
            expect('[')
            val list = mutableListOf<Map<String, String>>()
            skipWs()
            if (peek() == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                skipWs()
                list.add(parseObject())
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    ']' -> {
                        pos++
                        break
                    }
                    else -> break
                }
            }
            return list
        }

        private fun parseObject(): Map<String, String> {
            expect('{')
            val map = linkedMapOf<String, String>()
            skipWs()
            if (peek() == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                expect(':')
                skipWs()
                val value = parsePrimitiveAsString()
                map[key] = value
                skipWs()
                when (peek()) {
                    ',' -> pos++
                    '}' -> {
                        pos++
                        break
                    }
                    else -> break
                }
            }
            return map
        }

        private fun parsePrimitiveAsString(): String {
            skipWs()
            return when (peek()) {
                '"' -> parseString()
                else -> {
                    val start = pos
                    while (pos < src.length && src[pos] !in charArrayOf(',', '}', ']', ' ', '\n', '\r', '\t')) {
                        pos++
                    }
                    val token = src.substring(start, pos)
                    if (token == "null") "" else token
                }
            }
        }

        private fun parseString(): String {
            expect('"')
            val sb = StringBuilder()
            while (pos < src.length) {
                val c = src[pos++]
                if (c == '"') return sb.toString()
                if (c == '\\' && pos < src.length) {
                    when (val esc = src[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            if (pos + 4 <= src.length) {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }

        private fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) {
                pos++
            }
        }

        private fun peek(): Char? = if (pos < src.length) src[pos] else null

        private fun expect(expected: Char) {
            skipWs()
            if (pos < src.length && src[pos] == expected) {
                pos++
            } else {
                throw IllegalArgumentException("Expected '$expected' at position $pos")
            }
        }
    }
}
