package com.clearmycraft.clearmyandroid.core.privacy

/**
 * Pure-Kotlin offline Clipboard Tracking-URL Sanitizer.
 * Strips ad-click IDs and campaign tracking parameters (`utm_*`, `fbclid`, `gclid`,
 * `igshid`, `si`, `mc_eid`, `_hsenc`, `mkt_tok`, etc.) from URLs inside copied text
 * while preserving functional query parameters and fragments.
 */
object ClipboardSanitizer {

    data class SanitizeResult(
        val originalText: String,
        val cleanedText: String,
        val removedParameters: List<String>,
        val cleanedUrlCount: Int
    ) {
        val wasModified: Boolean
            get() = cleanedText != originalText
    }

    private val EXACT_TRACKING_PARAMS = setOf(
        "fbclid",
        "gclid",
        "dclid",
        "gbraid",
        "wbraid",
        "msclkid",
        "twclid",
        "ttclid",
        "yclid",
        "li_fat_id",
        "igshid",
        "igsh",
        "si",
        "mc_cid",
        "mc_eid",
        "_hsenc",
        "_hsmi",
        "mkt_tok",
        "oly_anon_id",
        "oly_enc_id",
        "vero_id",
        "rb_clickid",
        "s_kwcid",
        "wickedid",
        "ref_src",
        "ref_url",
        "spm",
        "scm"
    )

    private val PREFIX_TRACKING_PATTERNS = listOf(
        "utm_",
        "hsa_",
        "pk_",
        "matomo_",
        "mtm_",
        "ga_"
    )

    private val URL_IN_TEXT_REGEX = Regex("""https?://[^\s<>"')\]}]+""", RegexOption.IGNORE_CASE)

    fun isTrackingParameter(paramName: String): Boolean {
        val lower = paramName.trim().lowercase()
        if (lower.isEmpty()) return false
        if (lower in EXACT_TRACKING_PARAMS) return true
        return PREFIX_TRACKING_PATTERNS.any { lower.startsWith(it) }
    }

    fun sanitizeText(rawText: String): SanitizeResult {
        if (rawText.isBlank()) {
            return SanitizeResult(rawText, rawText, emptyList(), 0)
        }

        val removed = mutableListOf<String>()
        var urlModifiedCount = 0

        val cleaned = URL_IN_TEXT_REGEX.replace(rawText) { match ->
            val originalUrl = match.value
            val (sanitizedUrl, strippedForUrl) = sanitizeSingleUrl(originalUrl)
            if (strippedForUrl.isNotEmpty()) {
                removed += strippedForUrl
                urlModifiedCount++
            }
            sanitizedUrl
        }

        return SanitizeResult(
            originalText = rawText,
            cleanedText = cleaned,
            removedParameters = removed.distinct(),
            cleanedUrlCount = urlModifiedCount
        )
    }

    fun sanitizeSingleUrl(url: String): Pair<String, List<String>> {
        val qIndex = url.indexOf('?')
        if (qIndex < 0) return url to emptyList()

        val hashIndex = url.indexOf('#', startIndex = qIndex)
        val basePart = url.substring(0, qIndex)
        val queryPart = if (hashIndex >= 0) url.substring(qIndex + 1, hashIndex) else url.substring(qIndex + 1)
        val fragmentPart = if (hashIndex >= 0) url.substring(hashIndex) else ""

        if (queryPart.isEmpty()) return url to emptyList()

        val keptPairs = mutableListOf<String>()
        val removedNames = mutableListOf<String>()

        for (pair in queryPart.split('&')) {
            if (pair.isEmpty()) continue
            val key = pair.substringBefore('=')
            if (isTrackingParameter(key)) {
                removedNames += key
            } else {
                keptPairs += pair
            }
        }

        if (removedNames.isEmpty()) return url to emptyList()

        val rebuiltQuery = if (keptPairs.isEmpty()) "" else "?${keptPairs.joinToString("&")}"
        return "$basePart$rebuiltQuery$fragmentPart" to removedNames
    }
}
