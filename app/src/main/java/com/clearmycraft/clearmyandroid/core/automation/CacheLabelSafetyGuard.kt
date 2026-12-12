package com.clearmycraft.clearmyandroid.core.automation

/**
 * Hard-coded safety guard for Opt-In Experimental Accessibility Cache Clearing.
 * Guarantees that ClearMyAndroid can ONLY ever tap a "Clear cache" control and is
 * mathematically blocked from tapping "Clear data", "Clear storage", "Manage space",
 * "Uninstall", "Force stop", or "Reset" across any Android OEM skin.
 */
object CacheLabelSafetyGuard {

    private val FORBIDDEN_DESTRUCTIVE_TOKENS = listOf(
        "data",
        "storage",
        "manage",
        "space",
        "uninstall",
        "remove",
        "delete",
        "archive",
        "reset",
        "force",
        "stop",
        "disable",
        "permission",
        "default",
        "battery",
        "notification",
        "restore",
        "account",
        "wipe",
        "all"
    )

    private val ALLOWED_EXACT_CLEAR_CACHE_LABELS = setOf(
        "clear cache"
    )

    /**
     * Returns true ONLY when the node text or contentDescription unambiguously represents
     * "Clear cache" and contains ZERO destructive tokens ("data", "storage", "manage", etc.).
     */
    fun isSafeClearCacheAction(
        nodeText: CharSequence?,
        contentDescription: CharSequence? = null
    ): Boolean {
        val primary = normalize(nodeText)
        val secondary = normalize(contentDescription)

        if (primary.isEmpty() && secondary.isEmpty()) return false

        // Both text AND contentDescription (when present) must pass the hard-coded denylist!
        if (containsForbiddenToken(primary) || containsForbiddenToken(secondary)) {
            return false
        }

        val candidate = if (primary.isNotEmpty()) primary else secondary
        return candidate in ALLOWED_EXACT_CLEAR_CACHE_LABELS
    }

    /**
     * Returns true ONLY for navigating from the top-level App Info page into the
     * "Storage & cache" / "Storage" sub-page (never matches any "Clear ..." button).
     */
    fun isSafeStorageSubmenuRow(nodeText: CharSequence?): Boolean {
        val clean = normalize(nodeText)
        if (clean.isEmpty()) return false
        if (clean.contains("clear") ||
            clean.contains("data") ||
            clean.contains("manage") ||
            clean.contains("delete") ||
            clean.contains("reset") ||
            clean.contains("uninstall") ||
            clean.contains("force")
        ) {
            return false
        }
        return clean == "storage & cache" ||
            clean == "storage and cache" ||
            clean == "storage" ||
            clean == "storage usage"
    }

    private fun containsForbiddenToken(normalizedText: String): Boolean {
        if (normalizedText.isEmpty()) return false
        return FORBIDDEN_DESTRUCTIVE_TOKENS.any { token ->
            normalizedText.contains(token)
        }
    }

    private fun normalize(raw: CharSequence?): String {
        if (raw == null) return ""
        return raw.toString()
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
