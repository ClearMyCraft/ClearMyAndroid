package com.clearmycraft.clearmyandroid.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.clearmycraft.clearmyandroid.core.automation.CacheAutomationCoordinator
import com.clearmycraft.clearmyandroid.core.automation.CacheLabelSafetyGuard
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters

/**
 * Opt-In Experimental Per-App Cache Clearing AccessibilityService.
 * - Immediately returns on line 1 unless an explicit user-started session is active (`0%` background CPU).
 * - Enforces `CacheLabelSafetyGuard.isSafeClearCacheAction` so destructive buttons
 *   ("Clear data", "Clear storage", "Manage space", "Uninstall", "Reset") can NEVER be tapped.
 */
class CacheAutomationAccessibilityService : AccessibilityService() {

    private val appInfoPackage: String by lazy {
        AndroidPlatformAdapters.appDetailsSettingsIntent(packageName)
            .resolveActivity(packageManager)?.packageName ?: "com.android.settings"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Inert 0% CPU guard outside an explicit user-triggered session
        val session = CacheAutomationCoordinator.currentSession() ?: return
        if (!session.isActive) return

        // Only the app that shows App info on this phone, not any app with "settings" in its name.
        if (event?.packageName?.toString() != appInfoPackage) return

        val root = rootInActiveWindow ?: return

        // Step 1: Look for an unambiguous "Clear cache" button passing CacheLabelSafetyGuard
        val clearCacheNode = findClickableClearCacheNode(root)
        if (clearCacheNode != null) {
            if (clearCacheNode.isEnabled) {
                clearCacheNode.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            val nextPackage = CacheAutomationCoordinator.markCurrentPackageClearedAndAdvance()
            performGlobalAction(GLOBAL_ACTION_BACK)
            if (nextPackage != null) {
                runCatching {
                    startActivity(AndroidPlatformAdapters.appDetailsSettingsIntent(nextPackage))
                }
            }
            return
        }

        // Step 2: If on top-level App Info page, open "Storage & cache" / "Storage" submenu once
        if (!session.openedStorageSubmenuForCurrent) {
            val storageRow = findClickableStorageSubmenuNode(root)
            if (storageRow != null) {
                CacheAutomationCoordinator.markStorageSubmenuOpened()
                storageRow.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
        }
    }

    override fun onInterrupt() {
        CacheAutomationCoordinator.cancelSession()
    }

    private fun findClickableClearCacheNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (CacheLabelSafetyGuard.isSafeClearCacheAction(node.text, node.contentDescription)) {
            return resolveClickableSelfOrParent(node)
                ?.takeIf { CacheLabelSafetyGuard.isSafeClickTarget(labelsIn(it)) }
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findClickableClearCacheNode(child)
            if (match != null) return match
        }
        return null
    }

    private fun findClickableStorageSubmenuNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (CacheLabelSafetyGuard.isSafeStorageSubmenuRow(node.text)) {
            return resolveClickableSelfOrParent(node)
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val match = findClickableStorageSubmenuNode(child)
            if (match != null) return match
        }
        return null
    }

    private fun labelsIn(node: AccessibilityNodeInfo): List<CharSequence?> =
        listOf(node.text, node.contentDescription) +
            (0 until node.childCount).mapNotNull { node.getChild(it) }.flatMap(::labelsIn)

    private fun resolveClickableSelfOrParent(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var cursor: AccessibilityNodeInfo? = node
        var hops = 0
        while (cursor != null && hops < 4) {
            if (cursor.isClickable) return cursor
            cursor = cursor.parent
            hops++
        }
        return null
    }
}
