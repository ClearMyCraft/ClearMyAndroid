package com.clearmycraft.clearmyandroid.core.shield

import android.app.PendingIntent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local bridge connecting `PushShieldService` to the Compose UI so cached
 * browser `"Unsubscribe"` `PendingIntent`s can be invoked in 1 tap and live push
 * interceptions refresh the Shield tab immediately.
 */
object PushActionBridge {

    private val unsubscribeIntents = ConcurrentHashMap<String, PendingIntent>()
    private val _revision = MutableStateFlow(0L)
    val revision: StateFlow<Long> = _revision.asStateFlow()

    fun cacheUnsubscribeIntent(recordId: String, pendingIntent: PendingIntent) {
        unsubscribeIntents[recordId] = pendingIntent
        notifyChanged()
    }

    fun availableUnsubscribeIds(): Set<String> = unsubscribeIntents.keys.toSet()

    fun triggerUnsubscribe(recordId: String): Boolean {
        val intent = unsubscribeIntents.remove(recordId) ?: return false
        return runCatching {
            intent.send()
            notifyChanged()
            true
        }.getOrDefault(false)
    }

    fun notifyChanged() {
        _revision.value = System.currentTimeMillis()
    }
}
