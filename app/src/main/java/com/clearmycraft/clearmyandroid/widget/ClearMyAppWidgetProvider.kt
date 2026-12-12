package com.clearmycraft.clearmyandroid.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.clearmycraft.clearmyandroid.MainActivity
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.automation.PreviewScheduleStore
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter

/**
 * Native Home-Screen Storage & Preview Scan AppWidget.
 * Displays live free storage, last preview scan reclaimable bytes, and a 1-tap Scan Now launcher.
 */
class ClearMyAppWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            appWidgetManager.updateAppWidget(widgetId, buildRemoteViews(context))
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, ClearMyAppWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    val views = buildRemoteViews(context)
                    for (id in ids) {
                        manager.updateAppWidget(id, views)
                    }
                }
            }
        }

        private fun buildRemoteViews(context: Context): RemoteViews {
            val overview = AndroidPlatformAdapters.readStorageOverview()
            val scheduleSnap = PreviewScheduleStore(AndroidPlatformAdapters.scheduleConfigFile(context)).read()

            val freeBytes = if (overview.freeBytes > 0L) overview.freeBytes else scheduleSnap.lastFreeBytes
            val freeLabel = if (freeBytes > 0L) {
                "${ByteFormatter.format(freeBytes)} free"
            } else {
                "Tap Scan Now"
            }

            val reclaimLabel = if (scheduleSnap.lastPreviewReclaimableBytes > 0L) {
                "${ByteFormatter.format(scheduleSnap.lastPreviewReclaimableBytes)} ready to review"
            } else {
                "100% offline phone cleaner"
            }

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                4105,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return RemoteViews(context.packageName, R.layout.widget_clearmy_storage).apply {
                setTextViewText(R.id.widget_free_space, freeLabel)
                setTextViewText(R.id.widget_reclaimable, reclaimLabel)
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
                setOnClickPendingIntent(R.id.widget_scan_button, pendingIntent)
            }
        }
    }
}
