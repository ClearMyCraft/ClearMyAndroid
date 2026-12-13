package com.clearmycraft.clearmyandroid.core.shield

import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.util.MiniJson
import com.clearmycraft.clearmyandroid.localization.AppStrings
import java.io.File

/**
 * Local JSON store persisting audited browser web-push domains, push counts, risk reasons,
 * per-site auto-mute rules, and the global Scareware Auto-Silence toggle.
 */
class PushAuditStore(
    private val backingFile: File,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private val configFile = File(backingFile.parentFile ?: File("."), "${backingFile.nameWithoutExtension}_config.json")
    private val records = linkedMapOf<String, PushSiteAuditRecord>()
    private var autoSilenceScareware: Boolean = true

    init {
        load()
    }

    fun isAutoSilenceScarewareEnabled(): Boolean = synchronized(lock) {
        reloadConfigLocked()
        autoSilenceScareware
    }

    fun setAutoSilenceScarewareEnabled(enabled: Boolean) = synchronized(lock) {
        autoSilenceScareware = enabled
        persistConfigLocked()
    }

    fun listRecords(
        availableUnsubscribeIds: Set<String> = emptySet(),
        strings: AppStrings = AppStrings.DefaultEnglish
    ): List<PushSiteAuditRecord> = synchronized(lock) {
        loadRecordsLocked()
        records.values
            .map { rec ->
                val withUnsub = if (rec.id in availableUnsubscribeIds) {
                    rec.copy(hasNativeUnsubscribe = true)
                } else {
                    rec
                }
                withUnsub.relocalize(strings)
            }
            .sortedWith(
                compareByDescending<PushSiteAuditRecord> { it.riskScore }
                    .thenByDescending { it.pushCount }
                    .thenByDescending { it.lastSeenEpochMs }
            )
    }

    fun recordNotification(
        browserPackage: String,
        channelId: String?,
        notificationTag: String?,
        subText: String?,
        title: String?,
        bodyText: String?,
        hasNativeUnsubscribe: Boolean = false,
        strings: AppStrings = AppStrings.DefaultEnglish
    ): Pair<PushSiteAuditRecord, Boolean>? = synchronized(lock) {
        loadRecordsLocked()
        reloadConfigLocked()

        val domain = BrowserPushScanner.extractOriginDomain(
            channelId = channelId,
            notificationTag = notificationTag,
            subText = subText,
            title = title,
            bodyText = bodyText
        ) ?: return null

        val cleanBrowser = browserPackage.trim().lowercase()
        val id = buildRecordId(cleanBrowser, domain)
        val existing = records[id]
        val priorCount = existing?.pushCount ?: 0

        val verdict = BrowserPushScanner.scoreDomainAndContent(
            browserPackage = cleanBrowser,
            domain = domain,
            title = title.orEmpty(),
            bodyText = bodyText.orEmpty(),
            totalPushCount = priorCount + 1,
            strings = strings
        )

        val shouldAutoSilence = (existing?.isAutoMuted == true) ||
            (autoSilenceScareware && verdict.severity == PushRiskSeverity.CRITICAL_SCAREWARE)

        val mergedScore = maxOf(verdict.riskScore, existing?.riskScore ?: 0)
        val mergedSeverity = when {
            mergedScore >= 60 -> PushRiskSeverity.CRITICAL_SCAREWARE
            mergedScore >= 30 -> PushRiskSeverity.SUSPICIOUS_SPAM
            else -> PushRiskSeverity.NORMAL_SITE
        }
        val mergedCanonicalReasons = ((existing?.canonicalReasons.orEmpty()) + verdict.canonicalReasons)
            .distinct()
            .take(4)

        val updated = PushSiteAuditRecord(
            id = id,
            domain = domain,
            browserPackage = cleanBrowser,
            browserName = verdict.browserName,
            channelId = channelId?.takeIf { it.isNotBlank() } ?: existing?.channelId,
            pushCount = priorCount + 1,
            blockedCount = (existing?.blockedCount ?: 0) + if (shouldAutoSilence) 1 else 0,
            riskScore = mergedScore,
            severity = mergedSeverity,
            reasons = mergedCanonicalReasons.map { strings.localizePushReason(it) },
            lastTitle = title?.trim().orEmpty().ifBlank { existing?.lastTitle ?: domain },
            lastBody = bodyText?.trim().orEmpty().ifBlank { existing?.lastBody.orEmpty() },
            lastSeenEpochMs = clockMs(),
            isAutoMuted = existing?.isAutoMuted ?: (verdict.severity == PushRiskSeverity.CRITICAL_SCAREWARE && autoSilenceScareware),
            hasNativeUnsubscribe = hasNativeUnsubscribe || (existing?.hasNativeUnsubscribe == true),
            canonicalReasons = mergedCanonicalReasons
        )

        records[id] = updated
        persistRecordsLocked()
        updated to shouldAutoSilence
    }

    fun setSiteAutoMuted(recordId: String, muted: Boolean) = synchronized(lock) {
        loadRecordsLocked()
        val current = records[recordId] ?: return@synchronized
        records[recordId] = current.copy(isAutoMuted = muted)
        persistRecordsLocked()
    }

    fun removeRecord(recordId: String) = synchronized(lock) {
        loadRecordsLocked()
        if (records.remove(recordId) != null) {
            persistRecordsLocked()
        }
    }

    fun clearAll() = synchronized(lock) {
        records.clear()
        persistRecordsLocked()
    }

    private fun load() = synchronized(lock) {
        reloadConfigLocked()
        loadRecordsLocked()
    }

    private fun reloadConfigLocked() {
        if (!configFile.exists()) return
        runCatching {
            val decoded = MiniJson.decodeObjectList(configFile.readText(Charsets.UTF_8))
            decoded.firstOrNull()?.get("autoSilenceScareware")?.toBooleanStrictOrNull()?.let {
                autoSilenceScareware = it
            }
        }
    }

    private fun persistConfigLocked() {
        configFile.parentFile?.mkdirs()
        val payload = MiniJson.encodeObjectList(
            listOf(mapOf("autoSilenceScareware" to autoSilenceScareware))
        )
        configFile.writeText(payload, Charsets.UTF_8)
    }

    private fun loadRecordsLocked() {
        if (!backingFile.exists()) return
        runCatching {
            val list = MiniJson.decodeObjectList(backingFile.readText(Charsets.UTF_8))
            records.clear()
            for (map in list) {
                val id = map["id"]?.takeIf { it.isNotBlank() } ?: continue
                val domain = map["domain"]?.takeIf { it.isNotBlank() } ?: continue
                val pkg = map["browserPackage"]?.takeIf { it.isNotBlank() } ?: continue
                val score = map["riskScore"]?.toIntOrNull() ?: 0
                val severity = runCatching {
                    PushRiskSeverity.valueOf(map["severity"].orEmpty())
                }.getOrElse {
                    when {
                        score >= 60 -> PushRiskSeverity.CRITICAL_SCAREWARE
                        score >= 30 -> PushRiskSeverity.SUSPICIOUS_SPAM
                        else -> PushRiskSeverity.NORMAL_SITE
                    }
                }
                val canonicalReasons = map["reasons"]
                    ?.split("||")
                    ?.map { it.trim() }
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                records[id] = PushSiteAuditRecord(
                    id = id,
                    domain = domain,
                    browserPackage = pkg,
                    browserName = map["browserName"] ?: BrowserPushScanner.browserDisplayName(pkg),
                    channelId = map["channelId"]?.takeIf { it.isNotBlank() },
                    pushCount = map["pushCount"]?.toIntOrNull() ?: 1,
                    blockedCount = map["blockedCount"]?.toIntOrNull() ?: 0,
                    riskScore = score,
                    severity = severity,
                    reasons = canonicalReasons,
                    lastTitle = map["lastTitle"].orEmpty(),
                    lastBody = map["lastBody"].orEmpty(),
                    lastSeenEpochMs = map["lastSeenEpochMs"]?.toLongOrNull() ?: 0L,
                    isAutoMuted = map["isAutoMuted"]?.toBooleanStrictOrNull() ?: false,
                    hasNativeUnsubscribe = map["hasNativeUnsubscribe"]?.toBooleanStrictOrNull() ?: false,
                    canonicalReasons = canonicalReasons
                )
            }
        }
    }

    private fun persistRecordsLocked() {
        backingFile.parentFile?.mkdirs()
        val encoded = MiniJson.encodeObjectList(
            records.values.map { r ->
                linkedMapOf(
                    "id" to r.id,
                    "domain" to r.domain,
                    "browserPackage" to r.browserPackage,
                    "browserName" to r.browserName,
                    "channelId" to (r.channelId ?: ""),
                    "pushCount" to r.pushCount,
                    "blockedCount" to r.blockedCount,
                    "riskScore" to r.riskScore,
                    "severity" to r.severity.name,
                    "reasons" to r.canonicalReasons.joinToString("||"),
                    "lastTitle" to r.lastTitle,
                    "lastBody" to r.lastBody,
                    "lastSeenEpochMs" to r.lastSeenEpochMs,
                    "isAutoMuted" to r.isAutoMuted,
                    "hasNativeUnsubscribe" to r.hasNativeUnsubscribe
                )
            }
        )
        val tmp = File(backingFile.parentFile, "${backingFile.name}.tmp")
        tmp.writeText(encoded, Charsets.UTF_8)
        if (!tmp.renameTo(backingFile)) {
            backingFile.writeText(encoded, Charsets.UTF_8)
            tmp.delete()
        }
    }

    companion object {
        fun buildRecordId(browserPackage: String, domain: String): String {
            return "${browserPackage.trim().lowercase()}|${domain.trim().lowercase()}"
        }
    }
}
