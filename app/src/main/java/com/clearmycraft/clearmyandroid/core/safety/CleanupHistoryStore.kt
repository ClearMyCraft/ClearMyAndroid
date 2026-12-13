package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CleanedHistoryItem(
    val quarantineId: String,
    val originalPath: String,
    val title: String,
    val sizeBytes: Long,
    val leftoverAppLabel: String? = null
) {
    fun relocalize(strings: AppStrings): CleanedHistoryItem {
        return if (!leftoverAppLabel.isNullOrBlank()) {
            copy(
                title = strings.get(
                    R.string.item_title_leftover_media_format,
                    "item_title_leftover_media_format",
                    leftoverAppLabel
                )
            )
        } else {
            this
        }
    }
}

data class CleanupSessionRecord(
    val sessionId: String,
    val timestampEpochMs: Long,
    val sectionTitle: String,
    val totalBytes: Long,
    val items: List<CleanedHistoryItem>,
    val sectionKey: String? = null
) {
    fun relocalize(strings: AppStrings): CleanupSessionRecord {
        return copy(
            sectionTitle = strings.localizePersistedSectionTitle(sectionTitle, sectionKey),
            items = items.map { it.relocalize(strings) }
        )
    }
}

/**
 * Persistent Cleanup History Store recording every quarantine session with exact file paths,
 * timestamps, 1-tap session restore linkage to `.ClearMyTrash`, and plain-text `.txt` log export.
 */
class CleanupHistoryStore(private val backingFile: File) {

    private val lock = Any()

    fun listSessions(strings: AppStrings = AppStrings.DefaultEnglish): List<CleanupSessionRecord> = synchronized(lock) {
        readLocked()
            .map { it.relocalize(strings) }
            .sortedByDescending { it.timestampEpochMs }
    }

    fun recordSession(session: CleanupSessionRecord) = synchronized(lock) {
        val current = readLocked().toMutableList()
        current.add(0, session)
        writeLocked(current.take(50))
    }

    fun formatPlainTextLog(
        sessions: List<CleanupSessionRecord> = listSessions(),
        activeQuarantineIds: Set<String> = emptySet(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine(strings.get(R.string.log_export_header_title, "log_export_header_title"))
        sb.appendLine(strings.get(R.string.log_export_network_policy, "log_export_network_policy"))
        sb.appendLine(strings.get(R.string.log_export_sessions_count_format, "log_export_sessions_count_format", sessions.size))
        sb.appendLine("================================================================")
        if (sessions.isEmpty()) {
            sb.appendLine(strings.get(R.string.log_export_empty, "log_export_empty"))
            return sb.toString()
        }

        for (rawSession in sessions) {
            val session = rawSession.relocalize(strings)
            val restorableCount = session.items.count { it.quarantineId in activeQuarantineIds }
            sb.appendLine()
            sb.appendLine(
                strings.get(
                    R.string.log_export_session_line_format,
                    "log_export_session_line_format",
                    fmt.format(Date(session.timestampEpochMs)),
                    session.sectionTitle,
                    session.items.size,
                    ByteFormatter.format(session.totalBytes),
                    restorableCount
                )
            )
            for (item in session.items) {
                val status = if (item.quarantineId in activeQuarantineIds) "IN_TRASH" else "PURGED_OR_RESTORED"
                sb.appendLine("  - [${ByteFormatter.format(item.sizeBytes)}] ${item.originalPath} ($status)")
            }
        }
        return sb.toString()
    }

    private fun readLocked(): List<CleanupSessionRecord> {
        if (!backingFile.exists()) return emptyList()
        return runCatching {
            MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8)).mapNotNull { map ->
                val sid = map["sessionId"]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val rawItems = map["itemsEncoded"].orEmpty()
                val parsedItems = if (rawItems.isBlank()) {
                    emptyList()
                } else {
                    rawItems.split("\n").mapNotNull { line ->
                        val parts = line.split("\t")
                        if (parts.size >= 4) {
                            CleanedHistoryItem(
                                quarantineId = parts[0],
                                sizeBytes = parts[1].toLongOrNull() ?: 0L,
                                title = parts[2],
                                originalPath = parts[3]
                            )
                        } else null
                    }
                }
                CleanupSessionRecord(
                    sessionId = sid,
                    timestampEpochMs = map["timestampEpochMs"]?.toLongOrNull() ?: 0L,
                    sectionTitle = map["sectionTitle"] ?: "Smart Care",
                    totalBytes = map["totalBytes"]?.toLongOrNull() ?: parsedItems.sumOf { it.sizeBytes },
                    items = parsedItems,
                    sectionKey = map["sectionKey"]?.takeIf { it.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun writeLocked(sessions: List<CleanupSessionRecord>) {
        backingFile.parentFile?.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            sessions.map { s ->
                val itemsBlob = s.items.joinToString("\n") { item ->
                    val cleanTitle = item.title.replace('\t', ' ').replace('\n', ' ')
                    val cleanPath = item.originalPath.replace('\t', ' ').replace('\n', ' ')
                    "${item.quarantineId}\t${item.sizeBytes}\t$cleanTitle\t$cleanPath"
                }
                linkedMapOf(
                    "sessionId" to s.sessionId,
                    "timestampEpochMs" to s.timestampEpochMs,
                    "sectionTitle" to s.sectionTitle,
                    "sectionKey" to (s.sectionKey ?: ""),
                    "totalBytes" to s.totalBytes,
                    "itemsEncoded" to itemsBlob
                )
            }
        )
        backingFile.writeText(encoded, Charsets.UTF_8)
    }
}
