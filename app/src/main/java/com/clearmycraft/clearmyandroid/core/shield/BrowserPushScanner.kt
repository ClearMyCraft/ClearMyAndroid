package com.clearmycraft.clearmyandroid.core.shield

import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import com.clearmycraft.clearmyandroid.localization.AppStrings

/**
 * Offline Browser Web-Push Origin Extractor & Scareware Heuristic Engine.
 * Parses mobile browser web-push notifications (Chromium `web:` channel IDs, `p#` / `n#`
 * notification tags, and subText/title/body fields) and scores scareware / spam lures locally.
 */
object BrowserPushScanner {

    val SUPPORTED_BROWSERS: Map<String, String> = mapOf(
        "com.android.chrome" to "Chrome",
        "com.chrome.beta" to "Chrome Beta",
        "com.chrome.dev" to "Chrome Dev",
        "com.sec.android.app.sbrowser" to "Samsung Internet",
        "com.microsoft.emmx" to "Edge",
        "com.brave.browser" to "Brave",
        "org.mozilla.firefox" to "Firefox",
        "org.mozilla.fenix" to "Firefox Nightly",
        "com.opera.browser" to "Opera",
        "com.vivaldi.browser" to "Vivaldi",
        "com.duckduckgo.mobile.android" to "DuckDuckGo",
        "com.kiwibrowser.browser" to "Kiwi Browser"
    )

    private val INTERNAL_BROWSER_CHANNELS = setOf(
        "browser",
        "downloads",
        "incognito",
        "media",
        "webrtc_cam_and_mic",
        "screen_capture",
        "sharing",
        "updates",
        "completed_downloads",
        "active_downloads"
    )

    private val HIGH_ABUSE_TLDS = setOf(
        "xyz", "top", "click", "buzz", "loan", "work", "gq", "cf",
        "tk", "ml", "icu", "monster", "rest", "cam", "win", "vip", "fit"
    )

    private val SCAREWARE_THREAT_PHRASES = listOf(
        "virus",
        "infected",
        "trojan",
        "malware",
        "spyware",
        "ransomware",
        "security alert",
        "system warning",
        "threat detected",
        "device compromised",
        "device protection",
        "renew protection",
        "subscription expired",
        "hacked",
        "critical alert"
    )

    private val FAKE_CLEANER_STORAGE_PHRASES = listOf(
        "storage full",
        "memory full",
        "phone slow",
        "cleaner required",
        "clean your phone",
        "ram full",
        "battery damaged",
        "cpu overheating"
    )

    private val PRIZE_PHISHING_CAPTCHA_PHRASES = listOf(
        "you won",
        "won a",
        "claim prize",
        "unclaimed reward",
        "gift card",
        "bitcoin",
        "crypto payout",
        "verify human",
        "verify you are human",
        "robot check",
        "captcha",
        "account locked",
        "urgent action"
    )

    private val DECEPTIVE_DOMAIN_TOKENS = listOf(
        "captcha",
        "verify",
        "alert",
        "renew",
        "virus",
        "threat",
        "push-",
        "notify-",
        "cdn-push",
        "security-check"
    )

    private val UNSUBSCRIBE_LABELS = listOf(
        "unsubscribe",
        "cancelar suscripción",
        "cancelar la suscripción",
        "anular suscripción",
        "abmelden",
        "abbestellen",
        "désabonner",
        "désinscrire",
        "登録解除",
        "登録を解除",
        "配信停止",
        "退订",
        "取消订阅"
    )

    private val WEB_CHANNEL_REGEX = Regex(
        """^(?:web:|site_|web_push:)([^\s;]+)(?:;.*)?$""",
        RegexOption.IGNORE_CASE
    )
    private val CHROMIUM_TAG_ORIGIN_REGEX = Regex(
        """(?:^|#)(?:[pn]#)?(https?://[^#;\s]+)""",
        RegexOption.IGNORE_CASE
    )
    private val URL_OR_DOMAIN_TOKEN_REGEX = Regex(
        """(?:https?://)?([a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?(?:\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?)+)(?::\d+)?(?:/[^\s]*)?""",
        RegexOption.IGNORE_CASE
    )

    data class PushHeuristicVerdict(
        val domain: String,
        val browserName: String,
        val riskScore: Int,
        val severity: PushRiskSeverity,
        val reasons: List<String>,
        val canonicalReasons: List<String> = reasons
    )

    /** Whether a notification button stops the website's notifications, in the app's six languages. */
    fun isUnsubscribeLabel(label: CharSequence?): Boolean {
        val clean = label?.toString()?.trim()?.lowercase().orEmpty()
        return clean == "turn off" || clean == "block" || UNSUBSCRIBE_LABELS.any { it in clean }
    }

    fun isSupportedBrowser(packageName: String): Boolean {
        return SUPPORTED_BROWSERS.containsKey(packageName.trim().lowercase())
    }

    fun browserDisplayName(packageName: String): String {
        return SUPPORTED_BROWSERS[packageName.trim().lowercase()] ?: packageName.substringAfterLast('.')
    }

    /**
     * Extracts the normalized website origin hostname from Chromium channel IDs (`web:<origin>;<ts>`),
     * notification tags (`p#<origin>#...` / `n#<origin>#...`), or notification subText/title/text.
     * Returns null for internal browser system notifications (downloads, media, incognito).
     */
    fun extractOriginDomain(
        channelId: String?,
        notificationTag: String?,
        subText: String?,
        title: String?,
        bodyText: String?
    ): String? {
        channelId?.trim()?.let { ch ->
            if (ch.lowercase() in INTERNAL_BROWSER_CHANNELS) {
                // Only fall through if tag explicitly carries a web push origin
            } else {
                WEB_CHANNEL_REGEX.find(ch)?.groupValues?.getOrNull(1)?.let { rawOrigin ->
                    normalizeHost(rawOrigin)?.let { return it }
                }
            }
        }

        notificationTag?.trim()?.let { tag ->
            CHROMIUM_TAG_ORIGIN_REGEX.find(tag)?.groupValues?.getOrNull(1)?.let { rawUrl ->
                normalizeHost(rawUrl)?.let { return it }
            }
            if (tag.startsWith("p#", ignoreCase = true) || tag.startsWith("n#", ignoreCase = true)) {
                val secondSegment = tag.split('#').getOrNull(1)
                if (!secondSegment.isNullOrBlank()) {
                    normalizeHost(secondSegment)?.let { return it }
                }
            }
        }

        if (channelId?.trim()?.lowercase() in INTERNAL_BROWSER_CHANNELS) {
            return null
        }

        subText?.trim()?.takeIf { it.isNotBlank() }?.let { sub ->
            extractDomainToken(sub)?.let { return it }
        }

        title?.trim()?.takeIf { it.isNotBlank() }?.let { t ->
            if (t.contains("http://", true) || t.contains("https://", true) || looksLikeBareDomain(t)) {
                extractDomainToken(t)?.let { return it }
            }
        }
        bodyText?.trim()?.takeIf { it.isNotBlank() }?.let { b ->
            if (b.contains("http://", true) || b.contains("https://", true)) {
                extractDomainToken(b)?.let { return it }
            }
        }

        return null
    }

    fun analyzeNotification(
        browserPackage: String,
        channelId: String?,
        notificationTag: String?,
        subText: String?,
        title: String?,
        bodyText: String?,
        priorPushCountForDomain: Int = 0,
        strings: AppStrings = AppStrings.DefaultEnglish
    ): PushHeuristicVerdict? {
        val domain = extractOriginDomain(
            channelId = channelId,
            notificationTag = notificationTag,
            subText = subText,
            title = title,
            bodyText = bodyText
        ) ?: return null

        return scoreDomainAndContent(
            browserPackage = browserPackage,
            domain = domain,
            title = title.orEmpty(),
            bodyText = bodyText.orEmpty(),
            totalPushCount = priorPushCountForDomain + 1,
            strings = strings
        )
    }

    fun scoreDomainAndContent(
        browserPackage: String,
        domain: String,
        title: String,
        bodyText: String,
        totalPushCount: Int = 1,
        strings: AppStrings = AppStrings.DefaultEnglish
    ): PushHeuristicVerdict {
        val normalizedDomain = normalizeHost(domain) ?: domain.trim().lowercase()
        val combinedText = "$title $bodyText".lowercase()
        var score = 0
        val canonicalReasons = mutableListOf<String>()

        val matchedScareware = SCAREWARE_THREAT_PHRASES.firstOrNull { combinedText.contains(it) }
        if (matchedScareware != null) {
            score += 48
            canonicalReasons += "Scareware threat lure (\"$matchedScareware\")"
        }

        val matchedCleaner = FAKE_CLEANER_STORAGE_PHRASES.firstOrNull { combinedText.contains(it) }
        if (matchedCleaner != null) {
            score += 36
            canonicalReasons += "Fake storage/system lure (\"$matchedCleaner\")"
        }

        val matchedPrize = PRIZE_PHISHING_CAPTCHA_PHRASES.firstOrNull { combinedText.contains(it) }
        if (matchedPrize != null) {
            score += 36
            canonicalReasons += "Phishing, prize, or captcha-trap lure (\"$matchedPrize\")"
        }

        val tld = normalizedDomain.substringAfterLast('.', "")
        if (tld in HIGH_ABUSE_TLDS) {
            score += 30
            canonicalReasons += "High-abuse push domain TLD (.$tld)"
        }

        val matchedDomainToken = DECEPTIVE_DOMAIN_TOKENS.firstOrNull { normalizedDomain.contains(it) }
        val hyphenCount = normalizedDomain.count { it == '-' }
        if (matchedDomainToken != null || hyphenCount >= 2) {
            score += 16
            canonicalReasons += "Deceptive notification domain pattern ($normalizedDomain)"
        }

        if (totalPushCount >= 10) {
            score += 28
            canonicalReasons += "Aggressive push spam ($totalPushCount notifications)"
        } else if (totalPushCount >= 5) {
            score += 18
            canonicalReasons += "High push frequency ($totalPushCount notifications)"
        }

        val cappedScore = score.coerceIn(0, 100)
        val severity = when {
            cappedScore >= 60 -> PushRiskSeverity.CRITICAL_SCAREWARE
            cappedScore >= 30 -> PushRiskSeverity.SUSPICIOUS_SPAM
            else -> PushRiskSeverity.NORMAL_SITE
        }

        if (canonicalReasons.isEmpty()) {
            canonicalReasons += "Standard website push channel"
        }

        val localizedReasons = canonicalReasons.map { strings.localizePushReason(it) }

        return PushHeuristicVerdict(
            domain = normalizedDomain,
            browserName = browserDisplayName(browserPackage),
            riskScore = cappedScore,
            severity = severity,
            reasons = localizedReasons,
            canonicalReasons = canonicalReasons
        )
    }

    fun normalizeHost(raw: String): String? {
        val trimmed = raw.trim().trim('"', '\'', '(', ')', '[', ']', '<', '>', ',', ';')
        if (trimmed.isBlank()) return null
        val withoutScheme = trimmed
            .removePrefix("web:")
            .removePrefix("https://")
            .removePrefix("http://")
        val authority = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#').substringBefore(';')
        val host = authority.substringBefore(':').trim().trim('.').lowercase()
        if (!host.contains('.')) return null
        val labels = host.split('.')
        if (labels.any { it.isBlank() || !it.all { ch -> ch.isLetterOrDigit() || ch == '-' } }) {
            return null
        }
        val tld = labels.last()
        if (tld.length < 2 || !tld.all { it.isLetter() }) return null
        return host
    }

    private fun looksLikeBareDomain(text: String): Boolean {
        val token = text.trim().substringBefore(' ')
        return token.contains('.') && !token.endsWith('.') && normalizeHost(token) != null
    }

    private fun extractDomainToken(text: String): String? {
        for (match in URL_OR_DOMAIN_TOKEN_REGEX.findAll(text)) {
            val candidate = match.groupValues.getOrNull(1) ?: continue
            val normalized = normalizeHost(candidate)
            if (normalized != null) return normalized
        }
        return null
    }
}
