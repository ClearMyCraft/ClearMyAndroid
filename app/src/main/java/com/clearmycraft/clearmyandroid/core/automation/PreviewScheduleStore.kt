package com.clearmycraft.clearmyandroid.core.automation

import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

enum class ScanScheduleCadence(val label: String, val intervalMillis: Long) {
    OFF("Off", 0L),
    DAILY("Daily", 24L * 3_600_000L),
    WEEKLY("Weekly", 7L * 24L * 3_600_000L)
}

enum class LowStorageThreshold(val label: String, val thresholdBytes: Long) {
    GB_5("5 GB", 5L * 1024L * 1024L * 1024L),
    GB_10("10 GB", 10L * 1024L * 1024L * 1024L),
    GB_20("20 GB", 20L * 1024L * 1024L * 1024L)
}

data class PreviewScheduleSnapshot(
    val cadence: ScanScheduleCadence = ScanScheduleCadence.OFF,
    val lowStorageThreshold: LowStorageThreshold = LowStorageThreshold.GB_10,
    val lastPreviewReclaimableBytes: Long = 0L,
    val lastFreeBytes: Long = 0L,
    val lastTotalBytes: Long = 0L,
    val lastRunEpochMs: Long = 0L
)

data class PreviewAlertDecision(
    val shouldNotify: Boolean,
    val isLowStorageAlert: Boolean,
    val title: String,
    val message: String
)

/**
 * Local JSON configuration store for JobScheduler read-only preview scans, low-storage
 * alert thresholds, and Home-Screen AppWidget metrics.
 */
class PreviewScheduleStore(private val backingFile: File) {

    private val lock = Any()

    fun read(): PreviewScheduleSnapshot = synchronized(lock) {
        if (!backingFile.exists()) return@synchronized PreviewScheduleSnapshot()
        runCatching {
            val map = MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8)).firstOrNull()
                ?: return@runCatching PreviewScheduleSnapshot()
            val cadence = runCatching {
                ScanScheduleCadence.valueOf(map["cadence"].orEmpty())
            }.getOrDefault(ScanScheduleCadence.OFF)
            val threshold = runCatching {
                LowStorageThreshold.valueOf(map["lowStorageThreshold"].orEmpty())
            }.getOrDefault(LowStorageThreshold.GB_10)
            PreviewScheduleSnapshot(
                cadence = cadence,
                lowStorageThreshold = threshold,
                lastPreviewReclaimableBytes = map["lastPreviewReclaimableBytes"]?.toLongOrNull() ?: 0L,
                lastFreeBytes = map["lastFreeBytes"]?.toLongOrNull() ?: 0L,
                lastTotalBytes = map["lastTotalBytes"]?.toLongOrNull() ?: 0L,
                lastRunEpochMs = map["lastRunEpochMs"]?.toLongOrNull() ?: 0L
            )
        }.getOrDefault(PreviewScheduleSnapshot())
    }

    fun updatePreferences(
        cadence: ScanScheduleCadence,
        threshold: LowStorageThreshold
    ): PreviewScheduleSnapshot = synchronized(lock) {
        val updated = read().copy(
            cadence = cadence,
            lowStorageThreshold = threshold
        )
        writeLocked(updated)
        updated
    }

    fun recordPreviewResult(
        reclaimableBytes: Long,
        freeBytes: Long,
        totalBytes: Long,
        timestampEpochMs: Long = System.currentTimeMillis()
    ): PreviewScheduleSnapshot = synchronized(lock) {
        val updated = read().copy(
            lastPreviewReclaimableBytes = reclaimableBytes.coerceAtLeast(0L),
            lastFreeBytes = freeBytes.coerceAtLeast(0L),
            lastTotalBytes = totalBytes.coerceAtLeast(0L),
            lastRunEpochMs = timestampEpochMs
        )
        writeLocked(updated)
        updated
    }

    private fun writeLocked(snap: PreviewScheduleSnapshot) {
        backingFile.parentFile?.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            listOf(
                linkedMapOf(
                    "cadence" to snap.cadence.name,
                    "lowStorageThreshold" to snap.lowStorageThreshold.name,
                    "lastPreviewReclaimableBytes" to snap.lastPreviewReclaimableBytes,
                    "lastFreeBytes" to snap.lastFreeBytes,
                    "lastTotalBytes" to snap.lastTotalBytes,
                    "lastRunEpochMs" to snap.lastRunEpochMs
                )
            )
        )
        backingFile.writeText(encoded, Charsets.UTF_8)
    }

    companion object {
        private const val MIN_WORTHWHILE_RECLAIM_BYTES = 100L * 1024L * 1024L // 100 MB

        /**
         * Pure read-only notification decision for scheduled preview scans.
         * Never mutates or deletes files; only informs the user.
         */
        fun evaluateAlert(
            reclaimableBytes: Long,
            freeBytes: Long,
            threshold: LowStorageThreshold,
            strings: AppStrings = AppStrings.DefaultEnglish
        ): PreviewAlertDecision {
            val isLowStorage = freeBytes in 1L until threshold.thresholdBytes
            val hasReclaimable = reclaimableBytes >= MIN_WORTHWHILE_RECLAIM_BYTES
            val formattedFree = ByteFormatter.format(freeBytes)
            val formattedReclaim = ByteFormatter.format(reclaimableBytes)

            return when {
                isLowStorage -> PreviewAlertDecision(
                    shouldNotify = true,
                    isLowStorageAlert = true,
                    title = strings.get(R.string.notif_low_storage_title_format, "notif_low_storage_title_format", formattedFree),
                    message = strings.get(R.string.notif_low_storage_body_format, "notif_low_storage_body_format", formattedReclaim)
                )
                hasReclaimable -> PreviewAlertDecision(
                    shouldNotify = true,
                    isLowStorageAlert = false,
                    title = strings.get(R.string.notif_preview_title_format, "notif_preview_title_format", formattedReclaim),
                    message = strings.get(R.string.notif_preview_body_format, "notif_preview_body_format", formattedFree)
                )
                else -> PreviewAlertDecision(
                    shouldNotify = false,
                    isLowStorageAlert = false,
                    title = strings.get(R.string.notif_healthy_title, "notif_healthy_title"),
                    message = strings.get(R.string.notif_healthy_body_format, "notif_healthy_body_format", formattedFree)
                )
            }
        }
    }
}
