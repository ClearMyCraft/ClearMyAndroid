package com.clearmycraft.clearmyandroid.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.core.shield.BrowserPushScanner
import com.clearmycraft.clearmyandroid.core.shield.PushActionBridge
import com.clearmycraft.clearmyandroid.core.shield.PushAuditStore

/**
 * Offline Browser Scam Push Notification Shield.
 * Audits mobile browser web-push notifications locally, extracts exact website origins,
 * caches native browser "Unsubscribe" actions, and auto-silences critical scareware pushes.
 */
class PushShieldService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            activeNotifications?.forEach { sbn ->
                inspectStatusBarNotification(sbn, allowAutoCancel = true)
            }
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        inspectStatusBarNotification(sbn, allowAutoCancel = true)
    }

    private fun inspectStatusBarNotification(
        sbn: StatusBarNotification,
        allowAutoCancel: Boolean
    ) {
        val pkg = sbn.packageName ?: return
        if (!BrowserPushScanner.isSupportedBrowser(pkg)) return

        val notification = sbn.notification ?: return
        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            ?: extras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()

        val unsubscribeAction = notification.actions?.firstOrNull { action ->
            val label = action.title?.toString()?.trim()?.lowercase().orEmpty()
            action.actionIntent != null && (
                label.contains("unsubscribe") ||
                    label == "turn off" ||
                    label == "block"
                )
        }

        val store = PushAuditStore(AndroidPlatformAdapters.pushAuditFile(applicationContext))
        val outcome = store.recordNotification(
            browserPackage = pkg,
            channelId = notification.channelId,
            notificationTag = sbn.tag,
            subText = subText,
            title = title,
            bodyText = text,
            hasNativeUnsubscribe = unsubscribeAction?.actionIntent != null
        ) ?: return

        val (record, shouldAutoSilence) = outcome
        unsubscribeAction?.actionIntent?.let { pendingIntent ->
            PushActionBridge.cacheUnsubscribeIntent(record.id, pendingIntent)
        }

        if (allowAutoCancel && shouldAutoSilence) {
            runCatching { cancelNotification(sbn.key) }
        }

        PushActionBridge.notifyChanged()
    }
}
