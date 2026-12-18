package com.clearmycraft.clearmyandroid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPasteOff
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.model.AdwareSuspectEntry
import com.clearmycraft.clearmyandroid.core.model.ForegroundPopupEvent
import com.clearmycraft.clearmyandroid.core.model.PushRiskSeverity
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.model.ShieldSubTab
import com.clearmycraft.clearmyandroid.core.model.WebApkEntry
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.ui.ClearMyUiState
import com.clearmycraft.clearmyandroid.ui.components.GlassCard
import com.clearmycraft.clearmyandroid.ui.components.StatusPill
import com.clearmycraft.clearmyandroid.ui.theme.AuroraPalette
import com.clearmycraft.clearmyandroid.ui.theme.TextMuted
import com.clearmycraft.clearmyandroid.ui.theme.TextPrimary
import com.clearmycraft.clearmyandroid.ui.theme.TextSecondary

fun LazyListScope.shieldTabItems(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onSelectSubTab: (ShieldSubTab) -> Unit,
    onEnableNotificationShield: () -> Unit,
    onToggleAutoSilenceScareware: (Boolean) -> Unit,
    onToggleSiteMute: (PushSiteAuditRecord, Boolean) -> Unit,
    onInvokeUnsubscribe: (PushSiteAuditRecord) -> Unit,
    onOpenChannelKillSwitch: (String, String?) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onUninstallPackage: (String) -> Unit,
    onGrantUsageAccess: () -> Unit,
    onRunScan: () -> Unit,
    onPickPhotoForExifScrub: () -> Unit,
    onSimulateDemoPhotoScrub: () -> Unit,
    onScrubAndShareCurrentPhoto: () -> Unit,
    onSanitizeClipboard: () -> Unit,
    onSanitizeCustomUrl: (String) -> Unit,
    onWipeClipboard: () -> Unit
) {
    item(key = "shield-segmented-pills") {
        ShieldSegmentedSubBar(
            active = state.activeShieldSubTab,
            palette = palette,
            onSelect = onSelectSubTab
        )
    }

    when (state.activeShieldSubTab) {
        ShieldSubTab.PUSH_SHIELD -> {
            item(key = "push-shield-header") {
                PushShieldOverviewCard(
                    state = state,
                    palette = palette,
                    onEnableNotificationShield = onEnableNotificationShield,
                    onToggleAutoSilence = onToggleAutoSilenceScareware
                )
            }

            if (state.pushAuditRecords.isEmpty()) {
                item(key = "push-empty") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.shield_push_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = stringResource(R.string.shield_push_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(state.pushAuditRecords, key = { "push-${it.id}" }) { rec ->
                    PushDomainAuditCard(
                        record = rec,
                        palette = palette,
                        onToggleMute = { muted -> onToggleSiteMute(rec, muted) },
                        onUnsubscribe = { onInvokeUnsubscribe(rec) },
                        onOpenChannelKillSwitch = {
                            onOpenChannelKillSwitch(rec.browserPackage, rec.channelId)
                        }
                    )
                }
            }

            val webApks = state.snapshot?.webApks.orEmpty()
            item(key = "webapk-section-title") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.shield_webapk_header_format, webApks.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    if (state.snapshot == null) {
                        StatusPill(
                            text = stringResource(R.string.shield_tap_scan),
                            accent = palette.primary,
                            modifier = Modifier.clickable(onClick = onRunScan)
                        )
                    }
                }
            }

            if (webApks.isEmpty()) {
                item(key = "webapk-clean") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = Color(0xFF34D399)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF34D399)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.shield_webapk_clean_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.shield_webapk_clean_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(webApks, key = { "webapk-${it.packageName}" }) { webApk ->
                    WebApkScamCard(
                        entry = webApk,
                        palette = palette,
                        onUninstall = { onUninstallPackage(webApk.packageName) }
                    )
                }
            }
        }

        ShieldSubTab.POPUP_DETECTIVE -> {
            item(key = "detective-intro") {
                PopupDetectiveHeroCard(
                    hasUsageAccess = state.hasUsageStatsAccess || state.isDemoMode,
                    suspectCount = state.snapshot?.adwareSuspects?.size ?: 0,
                    palette = palette,
                    onGrantUsageAccess = onGrantUsageAccess,
                    onRunScan = onRunScan
                )
            }

            val timeline = state.snapshot?.recentPopupTimeline.orEmpty()
            if (timeline.isNotEmpty()) {
                item(key = "timeline-header") {
                    Text(
                        text = stringResource(R.string.shield_timeline_header),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(timeline, key = { "popup-${it.packageName}-${it.timestampEpochMs}" }) { evt ->
                    ForegroundTimelineCard(
                        event = evt,
                        palette = palette,
                        onOpenSettings = { onOpenAppSettings(evt.packageName) },
                        onUninstall = { onUninstallPackage(evt.packageName) }
                    )
                }
            }

            val suspects = state.snapshot?.adwareSuspects.orEmpty()
            item(key = "suspects-header") {
                Text(
                    text = stringResource(R.string.shield_overlay_audit_header_format, suspects.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (suspects.isEmpty()) {
                item(key = "suspects-clean") {
                    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = Color(0xFF34D399)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = Color(0xFF34D399)
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.shield_overlay_clean_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.shield_overlay_clean_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            } else {
                items(suspects, key = { "suspect-${it.packageName}" }) { suspect ->
                    AdwareSuspectCard(
                        suspect = suspect,
                        palette = palette,
                        onOpenSettings = { onOpenAppSettings(suspect.packageName) },
                        onUninstall = { onUninstallPackage(suspect.packageName) }
                    )
                }
            }
        }

        ShieldSubTab.PRIVACY_LAB -> {
            item(key = "exif-scrubber-card") {
                ExifScrubberCard(
                    state = state,
                    palette = palette,
                    onPickPhoto = onPickPhotoForExifScrub,
                    onSimulateDemo = onSimulateDemoPhotoScrub,
                    onScrubAndShare = onScrubAndShareCurrentPhoto
                )
            }

            item(key = "clipboard-sanitizer-card") {
                ClipboardSanitizerCard(
                    state = state,
                    palette = palette,
                    onSanitizeClipboard = onSanitizeClipboard,
                    onSanitizeCustomUrl = onSanitizeCustomUrl,
                    onWipeClipboard = onWipeClipboard
                )
            }
        }
    }
}

@Composable
private fun ShieldSegmentedSubBar(
    active: ShieldSubTab,
    palette: AuroraPalette,
    onSelect: (ShieldSubTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ShieldSubTab.entries.forEach { tab ->
            val selected = tab == active
            val tabLabel = when (tab) {
                ShieldSubTab.PUSH_SHIELD -> stringResource(R.string.shield_tab_push)
                ShieldSubTab.POPUP_DETECTIVE -> stringResource(R.string.shield_tab_popup)
                ShieldSubTab.PRIVACY_LAB -> stringResource(R.string.shield_tab_privacy)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(selected = selected, role = Role.Tab) { onSelect(tab) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.primary.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(
                    1.dp,
                    if (selected) palette.primary else Color.White.copy(alpha = 0.14f)
                )
            ) {
                Text(
                    text = tabLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) Color.White else TextSecondary,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun PushShieldOverviewCard(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onEnableNotificationShield: () -> Unit,
    onToggleAutoSilence: (Boolean) -> Unit
) {
    val activeListener = state.isNotificationShieldEnabled || state.isDemoMode
    val totalBlocked = state.pushAuditRecords.sumOf { it.blockedCount }
    val criticalDomains = state.pushAuditRecords.count { it.severity == PushRiskSeverity.CRITICAL_SCAREWARE }

    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.shield_push_header),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    Text(
                        text = stringResource(R.string.shield_push_stats_format, criticalDomains, totalBlocked),
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                StatusPill(
                    text = if (activeListener) {
                        stringResource(R.string.shield_status_armed)
                    } else {
                        stringResource(R.string.shield_status_off)
                    },
                    accent = if (activeListener) Color(0xFF34D399) else palette.secondary
                )
            }

            if (!activeListener) {
                Text(
                    text = stringResource(R.string.shield_push_enable_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Button(
                    onClick = onEnableNotificationShield,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_enable_notification_shield))
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.autoSilenceScareware,
                        role = Role.Switch,
                        onValueChange = onToggleAutoSilence
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.shield_auto_silence_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = stringResource(R.string.shield_auto_silence_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = state.autoSilenceScareware,
                    onCheckedChange = null
                )
            }
        }
    }
}

@Composable
private fun PushDomainAuditCard(
    record: PushSiteAuditRecord,
    palette: AuroraPalette,
    onToggleMute: (Boolean) -> Unit,
    onUnsubscribe: () -> Unit,
    onOpenChannelKillSwitch: () -> Unit
) {
    val accent = when (record.severity) {
        PushRiskSeverity.CRITICAL_SCAREWARE -> palette.primary
        PushRiskSeverity.SUSPICIOUS_SPAM -> palette.secondary
        PushRiskSeverity.NORMAL_SITE -> Color(0xFF34D399)
    }

    val severityLabel = when (record.severity) {
        PushRiskSeverity.CRITICAL_SCAREWARE -> stringResource(R.string.push_severity_critical)
        PushRiskSeverity.SUSPICIOUS_SPAM -> stringResource(R.string.push_severity_suspicious)
        PushRiskSeverity.NORMAL_SITE -> stringResource(R.string.push_severity_normal)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = accent,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.domain,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(
                            R.string.shield_push_domain_counts_format,
                            record.browserName,
                            record.pushCount,
                            record.blockedCount
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusPill(
                    text = stringResource(R.string.shield_risk_severity_format, record.riskScore, severityLabel),
                    accent = accent
                )
            }

            if (record.lastTitle.isNotBlank()) {
                Text(
                    text = "\"${record.lastTitle}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            record.reasons.take(2).forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (record.isAutoMuted) {
                            stringResource(R.string.shield_site_auto_muted)
                        } else {
                            stringResource(R.string.shield_site_allowed)
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (record.isAutoMuted) accent else TextSecondary
                    )
                    Switch(
                        checked = record.isAutoMuted,
                        onCheckedChange = onToggleMute
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (record.hasNativeUnsubscribe) {
                        Button(
                            onClick = onUnsubscribe,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                        ) {
                            Text(stringResource(R.string.action_unsubscribe), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenChannelKillSwitch,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = TextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.action_kill_channel), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun WebApkScamCard(
    entry: WebApkEntry,
    palette: AuroraPalette,
    onUninstall: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.shield_webapk_bound_url_format, entry.boundOriginUrl),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                StatusPill(
                    text = stringResource(R.string.shield_webapk_risk_format, entry.riskScore),
                    accent = palette.primary
                )
            }
            entry.riskReasons.take(2).forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onUninstall,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(stringResource(R.string.action_uninstall_webapk), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun PopupDetectiveHeroCard(
    hasUsageAccess: Boolean,
    suspectCount: Int,
    palette: AuroraPalette,
    onGrantUsageAccess: () -> Unit,
    onRunScan: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.shield_popup_header),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = stringResource(R.string.shield_popup_suspects_count, suspectCount),
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.shield_popup_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasUsageAccess) {
                    Button(
                        onClick = onGrantUsageAccess,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Text(stringResource(R.string.action_grant_usage_access), style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onRunScan,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Text(stringResource(R.string.action_refresh_audit), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun ForegroundTimelineCard(
    event: ForegroundPopupEvent,
    palette: AuroraPalette,
    onOpenSettings: () -> Unit,
    onUninstall: () -> Unit
) {
    val minsAgo = ((System.currentTimeMillis() - event.timestampEpochMs).coerceAtLeast(0L) / 60_000L)
    val ageText = if (minsAgo <= 1L) {
        stringResource(R.string.shield_time_just_now)
    } else {
        stringResource(R.string.shield_time_mins_ago_format, minsAgo.toInt())
    }
    val isHighRisk = event.riskScore >= 50

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = if (isHighRisk) palette.primary else Color.White,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = event.appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = event.className ?: event.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                StatusPill(
                    text = stringResource(R.string.shield_timeline_age_risk_format, ageText, event.riskScore),
                    accent = if (isHighRisk) palette.primary else palette.secondary
                )
            }
            event.riskBadges.forEach { badge ->
                Text("• $badge", style = MaterialTheme.typography.bodySmall, color = TextMuted)
            }
            if (event.riskScore >= 25) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                    ) {
                        Text(stringResource(R.string.action_app_info), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Button(
                        onClick = onUninstall,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Text(stringResource(R.string.action_uninstall), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdwareSuspectCard(
    suspect: AdwareSuspectEntry,
    palette: AuroraPalette,
    onOpenSettings: () -> Unit,
    onUninstall: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GppBad,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = suspect.displayLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${suspect.packageName} · ${ByteFormatter.format(suspect.apkSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                StatusPill(
                    text = stringResource(R.string.shield_suspect_risk_score_format, suspect.riskScore),
                    accent = palette.primary
                )
            }

            suspect.riskReasons.forEach { reason ->
                Text(
                    text = "• $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Text(stringResource(R.string.action_app_info_revoke), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                Button(
                    onClick = onUninstall,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(stringResource(R.string.action_uninstall), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ExifScrubberCard(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onPickPhoto: () -> Unit,
    onSimulateDemo: () -> Unit,
    onScrubAndShare: () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.shield_exif_header),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = stringResource(R.string.shield_exif_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.shield_exif_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPickPhoto,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_pick_photo), style = MaterialTheme.typography.labelMedium)
                }
                if (state.isDemoMode) {
                    OutlinedButton(
                        onClick = onSimulateDemo,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Text(stringResource(R.string.action_preview_sample_exif), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }

            state.inspectedPhoto?.let { photo ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = photo.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            StatusPill(
                                text = if (photo.inspection.hasGps) {
                                    stringResource(
                                        R.string.shield_exif_status_gps_format,
                                        ByteFormatter.format(photo.inspection.metadataBytes.toLong())
                                    )
                                } else if (!photo.inspection.isClean) {
                                    stringResource(
                                        R.string.shield_exif_status_metadata_format,
                                        ByteFormatter.format(photo.inspection.metadataBytes.toLong())
                                    )
                                } else {
                                    stringResource(R.string.shield_exif_status_clean)
                                },
                                accent = if (photo.inspection.isClean) Color(0xFF34D399) else palette.primary
                            )
                        }

                        if (photo.localizedDetectedFields.isNotEmpty()) {
                            Text(
                                text = stringResource(
                                    R.string.shield_exif_found_fields_format,
                                    photo.localizedDetectedFields.joinToString(" · ")
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        photo.lastActionSummary?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF34D399)
                            )
                        }

                        Button(
                            onClick = onScrubAndShare,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_scrub_and_share))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClipboardSanitizerCard(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onSanitizeClipboard: () -> Unit,
    onSanitizeCustomUrl: (String) -> Unit,
    onWipeClipboard: () -> Unit
) {
    var testUrlInput by remember { mutableStateOf("") }

    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.secondary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.shield_clipboard_header),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = stringResource(R.string.shield_clipboard_title),
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = stringResource(R.string.shield_clipboard_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onSanitizeClipboard,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Icon(Icons.Outlined.LinkOff, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_clean_copied_link), style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onWipeClipboard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Icon(
                        Icons.Outlined.ContentPasteOff,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_wipe_clipboard), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }

            OutlinedTextField(
                value = testUrlInput,
                onValueChange = {
                    testUrlInput = it
                    onSanitizeCustomUrl(it)
                },
                placeholder = {
                    Text(
                        stringResource(R.string.shield_clipboard_placeholder),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.primary,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )

            state.clipboardPreviewResult?.let { res ->
                Spacer(modifier = Modifier.height(2.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (res.removedParameters.isNotEmpty()) {
                                stringResource(
                                    R.string.shield_clipboard_stripped_format,
                                    res.removedParameters.size,
                                    res.removedParameters.joinToString(", ")
                                )
                            } else {
                                stringResource(R.string.shield_clipboard_already_clean)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF34D399)
                        )
                        Text(
                            text = res.cleanedText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
