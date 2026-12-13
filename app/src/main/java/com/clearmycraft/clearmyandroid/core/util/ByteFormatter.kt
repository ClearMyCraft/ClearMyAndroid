package com.clearmycraft.clearmyandroid.core.util

import java.util.Locale

object ByteFormatter {
    private const val KB = 1024.0
    private const val MB = KB * 1024.0
    private const val GB = MB * 1024.0
    private const val TB = GB * 1024.0

    fun format(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= TB -> String.format(Locale.US, "%.2f TB", safe / TB)
            safe >= GB -> String.format(Locale.US, "%.2f GB", safe / GB)
            safe >= MB -> String.format(Locale.US, "%.1f MB", safe / MB)
            safe >= KB -> String.format(Locale.US, "%.0f KB", safe / KB)
            else -> "$safe B"
        }
    }

    fun formatHeroPair(bytes: Long): Pair<String, String> {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe >= TB -> String.format(Locale.US, "%.2f", safe / TB) to "TB"
            safe >= GB -> String.format(Locale.US, "%.2f", safe / GB) to "GB"
            safe >= MB -> String.format(Locale.US, "%.1f", safe / MB) to "MB"
            safe >= KB -> String.format(Locale.US, "%.0f", safe / KB) to "KB"
            else -> safe.toString() to "B"
        }
    }

    fun shortenPath(
        path: String,
        rootPrefix: String = "/storage/emulated/0",
        rootLabel: String = "Internal Storage"
    ): String {
        val normalized = path.replace('\\', '/')
        return if (normalized.startsWith("$rootPrefix/")) {
            normalized.removePrefix("$rootPrefix/")
        } else if (normalized == rootPrefix) {
            rootLabel
        } else {
            normalized
        }
    }
}
