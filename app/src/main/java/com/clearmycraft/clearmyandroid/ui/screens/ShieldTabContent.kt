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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
                                text = "Zero browser scam pushes recorded yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Once Notification Shield is enabled, web-push spam from Chrome, Samsung Internet, Edge, Brave, Firefox, Opera, Vivaldi, DuckDuckGo, and Kiwi appears here with 1-tap domain channel kill-switches.",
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
                        text = "SNEAKY WEBAPK & FAKE PWA SCANNER (${webApks.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    if (state.snapshot == null) {
                        StatusPill(
                            text = "Tap Scan",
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
                                    text = "No sneaky WebAPK / PWA wrappers installed",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Checked org.chromium.webapk.* and sbrowser.webapk.* shell packages.",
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
                        text = "RECENT POP-UP & FOREGROUND TIMELINE (LAST 30 MINS)",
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
                    text = "HIGH-RISK OVERLAY & STEALTH APK AUDIT (${suspects.size})",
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
                                    text = "No hidden launcher-less or ghost-label adware found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Audited blank labels, hidden icons, SYSTEM_ALERT_WINDOW, full-screen intents & sideloads.",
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
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(tab) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.primary.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.06f),
                border = BorderStroke(
                    1.dp,
                    if (selected) palette.primary else Color.White.copy(alpha = 0.14f)
                )
            ) {
                Text(
                    text = tab.title,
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
                        text = "SCAM PUSH NOTIFICATION SHIELD",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    Text(
                        text = "$criticalDomains scam domains · $totalBlocked silenced",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                }
                StatusPill(
                    text = if (activeListener) "Shield Armed" else "Listener Off",
                    accent = if (activeListener) Color(0xFF34D399) else palette.secondary
                )
            }

            if (!activeListener) {
                Text(
                    text = "Grant local Notification Access so ClearMyAndroid can extract website origins from browser web-pushes and auto-cancel fake virus scareware offline.",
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
                    Text("Enable Notification Shield")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Auto-Silence Scareware Pushes",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = "Instantly cancel fake virus, captcha-trap & prize pushes",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Switch(
                    checked = state.autoSilenceScareware,
                    onCheckedChange = onToggleAutoSilence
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
                        text = "${record.browserName} · ${record.pushCount} pushes (${record.blockedCount} silenced)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                StatusPill(
                    text = "Risk ${record.riskScore} · ${record.severity.label}",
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
                        text = if (record.isAutoMuted) "Auto-Muted" else "Allowed",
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
                            Text("Unsubscribe", style = MaterialTheme.typography.labelMedium)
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
                        Text("Kill Channel", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
                        text = "Bound URL: ${entry.boundOriginUrl}",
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
                    text = "WebAPK · Risk ${entry.riskScore}",
                    accent = palette.primary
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
                    Text("Uninstall WebAPK", style = MaterialTheme.typography.labelMedium)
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
                text = "WHO JUST POPPED UP THAT AD?",
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = "$suspectCount high-risk overlay / stealth suspects",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Combines the last 30 minutes of foreground UsageStats events with static APK inspection for blank app names, hidden launcher icons, Draw-Over-Apps overlays, and sideloads.",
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
                        Text("Grant Usage Access", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = onRunScan,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                ) {
                    Text("Refresh Audit", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
    val ageText = if (minsAgo <= 1L) "Just now" else "${minsAgo}m ago"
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
                    text = "$ageText · Risk ${event.riskScore}",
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
                        Text("App Info", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                    Button(
                        onClick = onUninstall,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Text("Uninstall", style = MaterialTheme.typography.labelMedium)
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
                StatusPill(text = "Risk ${suspect.riskScore}/100", accent = palette.primary)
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
                    Text("App Info & Revoke", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                Button(
                    onClick = onUninstall,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text("Uninstall", style = MaterialTheme.typography.labelMedium)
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
                text = "LOSSLESS EXIF & GPS METADATA SCRUBBER",
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = "Strip GPS, Camera Serial & Device Tags",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Removes APP1 EXIF/GPS/XMP, IPTC, PNG eXIf/tEXt, and WebP EXIF chunks at the binary container level without re-compressing pixels. Also available in any Gallery app via Share → \"Share Clean (Strip EXIF)\".",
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
                    Text("Pick Photo", style = MaterialTheme.typography.labelMedium)
                }
                if (state.isDemoMode) {
                    OutlinedButton(
                        onClick = onSimulateDemo,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Text("Preview Sample EXIF", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
                                    "GPS Exposed (${ByteFormatter.format(photo.inspection.metadataBytes.toLong())})"
                                } else if (!photo.inspection.isClean) {
                                    "${ByteFormatter.format(photo.inspection.metadataBytes.toLong())} Metadata"
                                } else {
                                    "Verified Clean"
                                },
                                accent = if (photo.inspection.isClean) Color(0xFF34D399) else palette.primary
                            )
                        }

                        if (photo.inspection.detectedFields.isNotEmpty()) {
                            Text(
                                text = "Found: ${photo.inspection.detectedFields.joinToString(" · ")}",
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
                            Text("Scrub EXIF & Share Clean Copy")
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
                text = "CLIPBOARD TRACKING-URL SANITIZER",
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Text(
                text = "Strip utm_*, fbclid, gclid, igshid & Click Trackers",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Cleans copied links in 1 tap offline while keeping real query parameters (like video IDs, timestamps, or search terms) intact.",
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
                    Text("Clean Copied Link", style = MaterialTheme.typography.labelMedium)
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
                    Text("Wipe Clipboard", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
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
                        "Or paste a URL here to preview stripped trackers…",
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
                                "Stripped ${res.removedParameters.size} trackers: ${res.removedParameters.joinToString(", ")}"
                            } else {
                                "Link is already clean (0 trackers)"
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
