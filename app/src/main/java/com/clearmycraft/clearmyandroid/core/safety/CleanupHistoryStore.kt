package com.clearmycraft.clearmyandroid.core.safety

import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CleanedHistoryItem(
    val quarantineId: String,
    val originalPath: String,
    val title: String,
    val sizeBytes: Long
)

data class CleanupSessionRecord(
    val sessionId: String,
    val timestampEpochMs: Long,
    val sectionTitle: String,
    val totalBytes: Long,
    val items: List<CleanedHistoryItem>
)

/**
 * Persistent Cleanup History Store recording every quarantine session with exact file paths,
 * timestamps, 1-tap session restore linkage to `.ClearMyTrash`, and plain-text `.txt` log export.
 */
class CleanupHistoryStore(private val backingFile: File) {

    private val lock = Any()

    fun listSessions(): List<CleanupSessionRecord> = synchronized(lock) {
        readLocked().sortedByDescending { it.timestampEpochMs }
    }

    fun recordSession(session: CleanupSessionRecord) = synchronized(lock) {
        val current = readLocked().toMutableList()
        current.add(0, session)
        writeLocked(current.take(50))
    }

    fun formatPlainTextLog(
        sessions: List<CleanupSessionRecord> = listSessions(),
        activeQuarantineIds: Set<String> = emptySet()
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val sb = StringBuilder()
        sb.appendLine("ClearMyAndroid — Offline Cleanup Audit Log")
        sb.appendLine("Network Policy: ZERO android.permission.INTERNET (100% On-Device)")
        sb.appendLine("Sessions Recorded: ${sessions.size}")
        sb.appendLine("================================================================")
        if (sessions.isEmpty()) {
            sb.appendLine("No cleanup sessions recorded yet.")
            return sb.toString()
        }

        for (session in sessions) {
            val restorableCount = session.items.count { it.quarantineId in activeQuarantineIds }
            sb.appendLine()
            sb.appendLine(
                "[${fmt.format(Date(session.timestampEpochMs))}] ${session.sectionTitle} · " +
                    "${session.items.size} items (${ByteFormatter.format(session.totalBytes)}) · " +
                    "$restorableCount currently in .ClearMyTrash"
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
                    items = parsedItems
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
                    "totalBytes" to s.totalBytes,
                    "itemsEncoded" to itemsBlob
                )
            }
        )
        backingFile.writeText(encoded, Charsets.UTF_8)
    }
}
