package com.clearmycraft.clearmyandroid.core.scanner

import com.clearmycraft.clearmyandroid.core.model.SpaceNode
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import java.io.File

data class StorageTrendPoint(
    val timestampEpochMs: Long,
    val usedBytes: Long,
    val bucketBytes: Map<String, Long>
)

data class FolderGrowthDelta(
    val bucketName: String,
    val previousBytes: Long,
    val currentBytes: Long,
    val deltaBytes: Long
)

data class StorageTrendReport(
    val previousScanEpochMs: Long,
    val currentScanEpochMs: Long,
    val totalUsedDeltaBytes: Long,
    val fastestGrowingBuckets: List<FolderGrowthDelta>
)

/**
 * Local Storage Trend Store ("What Grew Since Last Scan").
 * Saves lightweight per-scan folder/category byte snapshots locally and computes exact
 * growth deltas so users immediately spot which directory or app cache expanded.
 */
class StorageTrendStore(private val backingFile: File) {

    private val lock = Any()

    fun recordAndComputeTrend(
        usedBytes: Long,
        spaceRoot: SpaceNode,
        timestampEpochMs: Long = System.currentTimeMillis()
    ): StorageTrendReport? = synchronized(lock) {
        val buckets = spaceRoot.children.associate { child -> child.name to child.sizeBytes }
        return recordBucketsAndComputeTrend(usedBytes, buckets, timestampEpochMs)
    }

    fun recordBucketsAndComputeTrend(
        usedBytes: Long,
        bucketBytes: Map<String, Long>,
        timestampEpochMs: Long = System.currentTimeMillis()
    ): StorageTrendReport? = synchronized(lock) {
        val history = readHistoryLocked().toMutableList()
        val currentPoint = StorageTrendPoint(
            timestampEpochMs = timestampEpochMs,
            usedBytes = usedBytes,
            bucketBytes = bucketBytes
        )
        val baseline = history.lastOrNull()
        history.add(currentPoint)
        writeHistoryLocked(history.takeLast(14))

        if (baseline == null) return@synchronized null
        return computeDelta(baseline, currentPoint)
    }

    fun latestTrendReport(): StorageTrendReport? = synchronized(lock) {
        val history = readHistoryLocked()
        if (history.size < 2) return@synchronized null
        return computeDelta(history[history.size - 2], history.last())
    }

    private fun readHistoryLocked(): List<StorageTrendPoint> {
        if (!backingFile.exists()) return emptyList()
        return runCatching {
            MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8)).mapNotNull { map ->
                val ts = map["timestampEpochMs"]?.toLongOrNull() ?: return@mapNotNull null
                val used = map["usedBytes"]?.toLongOrNull() ?: 0L
                val rawBuckets = map["buckets"].orEmpty()
                val parsedBuckets = linkedMapOf<String, Long>()
                if (rawBuckets.isNotBlank()) {
                    for (entry in rawBuckets.split("||")) {
                        val name = entry.substringBefore('=', "")
                        val size = entry.substringAfter('=', "0").toLongOrNull() ?: 0L
                        if (name.isNotBlank()) {
                            parsedBuckets[name] = size
                        }
                    }
                }
                StorageTrendPoint(ts, used, parsedBuckets)
            }
        }.getOrDefault(emptyList())
    }

    private fun writeHistoryLocked(points: List<StorageTrendPoint>) {
        backingFile.parentFile?.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            points.map { pt ->
                val serializedBuckets = pt.bucketBytes.entries.joinToString("||") { (k, v) ->
                    "${k.replace("=", "_").replace("||", "_")}=$v"
                }
                linkedMapOf(
                    "timestampEpochMs" to pt.timestampEpochMs,
                    "usedBytes" to pt.usedBytes,
                    "buckets" to serializedBuckets
                )
            }
        )
        backingFile.writeText(encoded, Charsets.UTF_8)
    }

    companion object {
        fun computeDelta(previous: StorageTrendPoint, current: StorageTrendPoint): StorageTrendReport {
            val allKeys = (previous.bucketBytes.keys + current.bucketBytes.keys).distinct()
            val deltas = allKeys.map { key ->
                val prevVal = previous.bucketBytes[key] ?: 0L
                val currVal = current.bucketBytes[key] ?: 0L
                FolderGrowthDelta(
                    bucketName = key,
                    previousBytes = prevVal,
                    currentBytes = currVal,
                    deltaBytes = currVal - prevVal
                )
            }.sortedByDescending { kotlin.math.abs(it.deltaBytes) }

            return StorageTrendReport(
                previousScanEpochMs = previous.timestampEpochMs,
                currentScanEpochMs = current.timestampEpochMs,
                totalUsedDeltaBytes = current.usedBytes - previous.usedBytes,
                fastestGrowingBuckets = deltas
            )
        }
    }
}
