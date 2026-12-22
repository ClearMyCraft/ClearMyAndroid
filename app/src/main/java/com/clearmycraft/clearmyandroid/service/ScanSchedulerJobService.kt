package com.clearmycraft.clearmyandroid.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.clearmycraft.clearmyandroid.MainActivity
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.automation.PreviewScheduleStore
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.safety.ExclusionStore
import com.clearmycraft.clearmyandroid.core.scanner.CorpseScanner
import com.clearmycraft.clearmyandroid.core.scanner.MessagingCleanerScanner
import com.clearmycraft.clearmyandroid.core.scanner.SmartCareScanner
import com.clearmycraft.clearmyandroid.localization.AppStrings
import com.clearmycraft.clearmyandroid.widget.ClearMyAppWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Pure platform `JobScheduler` service for Daily / Weekly Read-Only Preview Scans
 * and Low-Storage Alerts. Zero proprietary cloud services, zero network, and NEVER deletes
 * or modifies files unattended.
 */
class ScanSchedulerJobService : JobService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        activeJob = serviceScope.launch {
            runCatching {
                executeReadOnlyPreviewScan(applicationContext)
            }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        activeJob?.cancel()
        return true
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val PREVIEW_SCAN_JOB_ID = 4102
        private const val ALERT_CHANNEL_ID = "clearmy_preview_alerts"
        private const val ALERT_NOTIFICATION_ID = 4103

        fun syncSchedule(context: Context, cadence: ScanScheduleCadence) {
            val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
                ?: return
            if (cadence == ScanScheduleCadence.OFF) {
                scheduler.cancel(PREVIEW_SCAN_JOB_ID)
                return
            }

            val component = ComponentName(context, ScanSchedulerJobService::class.java)
            val jobInfo = JobInfo.Builder(PREVIEW_SCAN_JOB_ID, component)
                .setPeriodic(cadence.intervalMillis)
                .setPersisted(true)
                .setRequiresBatteryNotLow(true)
                .build()
            scheduler.schedule(jobInfo)
        }

        fun executeReadOnlyPreviewScan(context: Context) {
            val strings = AppStrings.fromContext(context)
            val root = AndroidPlatformAdapters.sharedStorageRoot()
            val overview = AndroidPlatformAdapters.readStorageOverview(root)
            val exclusions = ExclusionStore(AndroidPlatformAdapters.exclusionsFile(context))
            val apkReader = AndroidPlatformAdapters.apkMetadataReader(context)
            val pkgProvider = AndroidPlatformAdapters.installedPackagesProvider(context)

            val reclaimableBytes = if (
                AndroidPlatformAdapters.hasFullStorageAccess(context) ||
                AndroidPlatformAdapters.hasPartialMediaAccess(context)
            ) {
                val smart = SmartCareScanner(apkReader, pkgProvider, exclusions, strings)
                    .scan(root, seesAllFiles = AndroidPlatformAdapters.hasFullStorageAccess(context))
                    .filter { it.checkedByDefault }
                    .sumOf { it.sizeBytes }
                val corpses = CorpseScanner(pkgProvider, exclusions, strings)
                    .scan(root)
                    .filter { it.checkedByDefault }
                    .sumOf { it.sizeBytes }
                val chatSafe = MessagingCleanerScanner(exclusions, strings = strings)
                    .scan(root)
                    .filter { it.checkedByDefault }
                    .sumOf { it.sizeBytes }
                smart + corpses + chatSafe
            } else {
                0L
            }

            val store = PreviewScheduleStore(AndroidPlatformAdapters.scheduleConfigFile(context))
            val updated = store.recordPreviewResult(
                reclaimableBytes = reclaimableBytes,
                freeBytes = overview.freeBytes,
                totalBytes = overview.totalBytes
            )

            ClearMyAppWidgetProvider.updateAllWidgets(context)

            val decision = PreviewScheduleStore.evaluateAlert(
                reclaimableBytes = reclaimableBytes,
                freeBytes = overview.freeBytes,
                threshold = updated.lowStorageThreshold,
                strings = strings
            )
            if (decision.shouldNotify) {
                postLocalPreviewNotification(context, decision.title, decision.message, strings)
            }
        }

        private fun postLocalPreviewNotification(
            context: Context,
            title: String,
            message: String,
            strings: AppStrings
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                ALERT_CHANNEL_ID,
                strings.get(R.string.notif_channel_preview_name, "notif_channel_preview_name"),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = strings.get(R.string.notif_channel_preview_desc, "notif_channel_preview_desc")
            }
            nm.createNotificationChannel(channel)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setContentIntent(pending)
                .setAutoCancel(true)
                .build()

            nm.notify(ALERT_NOTIFICATION_ID, notification)
        }
    }
}
