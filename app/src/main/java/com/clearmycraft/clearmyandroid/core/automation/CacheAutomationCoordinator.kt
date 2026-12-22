package com.clearmycraft.clearmyandroid.core.automation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CacheAutomationSessionState(
    val pendingPackages: List<String>,
    val currentPackage: String?,
    val completedPackages: List<String> = emptyList(),
    val openedStorageSubmenuForCurrent: Boolean = false,
    val expiresAtMs: Long = Long.MAX_VALUE
) {
    val isActive: Boolean
        get() = currentPackage != null
}

/**
 * Explicit opt-in session coordinator for `CacheAutomationAccessibilityService`.
 * When `session.value` is null, the AccessibilityService immediately no-ops with 0% CPU.
 */
object CacheAutomationCoordinator {

    /** After this long without progress the person has moved on, and so must the helper. */
    const val STEP_TIMEOUT_MS = 20_000L

    private val _session = MutableStateFlow<CacheAutomationSessionState?>(null)
    val session: StateFlow<CacheAutomationSessionState?> = _session.asStateFlow()

    fun startSession(packages: List<String>, nowMs: Long = System.currentTimeMillis()): String? {
        val clean = packages.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return null
        val first = clean.first()
        _session.value = CacheAutomationSessionState(
            pendingPackages = clean.drop(1),
            currentPackage = first,
            completedPackages = emptyList(),
            openedStorageSubmenuForCurrent = false,
            expiresAtMs = nowMs + STEP_TIMEOUT_MS
        )
        return first
    }

    /** The running session, or null when there is none or it stalled. */
    fun currentSession(nowMs: Long = System.currentTimeMillis()): CacheAutomationSessionState? {
        val session = _session.value ?: return null
        if (nowMs < session.expiresAtMs) return session
        cancelSession()
        return null
    }

    fun markStorageSubmenuOpened() {
        _session.update { cur ->
            cur?.copy(openedStorageSubmenuForCurrent = true)
        }
    }

    fun markCurrentPackageClearedAndAdvance(nowMs: Long = System.currentTimeMillis()): String? {
        var nextPkg: String? = null
        _session.update { cur ->
            if (cur == null || cur.currentPackage == null) {
                null
            } else {
                val done = cur.completedPackages + cur.currentPackage
                nextPkg = cur.pendingPackages.firstOrNull()
                if (nextPkg == null) {
                    null
                } else {
                    CacheAutomationSessionState(
                        pendingPackages = cur.pendingPackages.drop(1),
                        currentPackage = nextPkg,
                        completedPackages = done,
                        openedStorageSubmenuForCurrent = false,
                        expiresAtMs = nowMs + STEP_TIMEOUT_MS
                    )
                }
            }
        }
        return nextPkg
    }

    fun cancelSession() {
        _session.value = null
    }
}
