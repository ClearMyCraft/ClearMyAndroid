package com.clearmycraft.clearmyandroid.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.clearmycraft.clearmyandroid.core.automation.LowStorageThreshold
import com.clearmycraft.clearmyandroid.core.automation.PreviewScheduleSnapshot
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.model.AppsFilterMode
import com.clearmycraft.clearmyandroid.core.model.SpaceLensSubTab
import com.clearmycraft.clearmyandroid.core.safety.CleanupSessionRecord
import com.clearmycraft.clearmyandroid.core.scanner.StorageBugFinding
import com.clearmycraft.clearmyandroid.core.scanner.StorageTrendReport
import com.clearmycraft.clearmyandroid.core.scanner.SystemBucketExplanation
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.ui.ClearMyUiState
import com.clearmycraft.clearmyandroid.ui.components.GlassCard
import com.clearmycraft.clearmyandroid.ui.components.StatusPill
import com.clearmycraft.clearmyandroid.ui.theme.AuroraPalette
import com.clearmycraft.clearmyandroid.ui.theme.TextMuted
import com.clearmycraft.clearmyandroid.ui.theme.TextPrimary
import com.clearmycraft.clearmyandroid.ui.theme.TextSecondary

@Composable
fun SpaceLensSegmentedBar(
    active: SpaceLensSubTab,
    palette: AuroraPalette,
    onSelect: (SpaceLensSubTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SpaceLensSubTab.entries.forEach { tab ->
            val selected = tab == active
            val tabLabel = when (tab) {
                SpaceLensSubTab.FOLDER_TREE -> stringResource(R.string.lens_tab_folders)
                SpaceLensSubTab.OTHER_EXPLAINER -> stringResource(R.string.lens_tab_other)
                SpaceLensSubTab.TRENDS -> stringResource(R.string.lens_tab_trends)
            }
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(selected = selected, role = Role.Tab) { onSelect(tab) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) palette.primary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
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
fun SystemBucketExplainerCard(
    bucket: SystemBucketExplanation,
    palette: AuroraPalette
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = if (bucket.isActionable) palette.primary else Color.White,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = bucket.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = ByteFormatter.format(bucket.estimatedBytes).let { size ->
                        if (bucket.isGuess) stringResource(R.string.lens_bucket_estimate_format, size) else size
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (bucket.isActionable) palette.primary else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = bucket.plainExplanation,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            StatusPill(
                text = if (bucket.isActionable) {
                    stringResource(R.string.lens_bucket_actionable)
                } else {
                    stringResource(R.string.lens_bucket_protected)
                },
                accent = if (bucket.isActionable) Color(0xFF34D399) else TextMuted
            )
            Text(
                text = stringResource(R.string.lens_bucket_whats_safe_format, bucket.safeActionAdvice),
                style = MaterialTheme.typography.bodySmall,
                color = if (bucket.isActionable) Color(0xFF34D399) else TextMuted
            )
        }
    }
}

@Composable
fun KnownStorageBugCard(
    bug: StorageBugFinding,
    palette: AuroraPalette
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = Color(0xFFF59E0B),
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BugReport,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = bug.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusPill(
                    text = stringResource(
                        R.string.lens_bug_pill_format,
                        ByteFormatter.format(bug.affectedBytes),
                        bug.affectedCount
                    ),
                    accent = Color(0xFFF59E0B)
                )
            }
            Text(text = bug.explanation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            Text(
                text = stringResource(R.string.lens_bug_fix_format, bug.recommendedAction),
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondary
            )
        }
    }
}

@Composable
fun StorageTrendCard(
    trend: StorageTrendReport?,
    palette: AuroraPalette
) {
    GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.AutoMirrored.Outlined.TrendingUp, contentDescription = null, tint = palette.primary)
                Text(
                    text = stringResource(R.string.lens_trends_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondary
                )
            }

            if (trend == null) {
                Text(
                    text = stringResource(R.string.lens_trends_baseline_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = stringResource(R.string.lens_trends_baseline_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            } else {
                val sign = if (trend.totalUsedDeltaBytes >= 0L) "+" else "-"
                val deltaAbs = kotlin.math.abs(trend.totalUsedDeltaBytes)
                Text(
                    text = stringResource(R.string.lens_trends_delta_format, "$sign${ByteFormatter.format(deltaAbs)}"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )

                trend.fastestGrowingBuckets.forEach { delta ->
                    val prefix = if (delta.deltaBytes >= 0L) "+" else "-"
                    val color = if (delta.deltaBytes > 0L) Color(0xFFFB7185) else Color(0xFF34D399)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = delta.bucketName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "${ByteFormatter.format(delta.previousBytes)} → ${ByteFormatter.format(delta.currentBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        StatusPill(
                            text = "$prefix${ByteFormatter.format(kotlin.math.abs(delta.deltaBytes))}",
                            accent = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MediaSqueezerCard(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onPickPhotoToSqueeze: () -> Unit,
    onSimulateDemoSqueeze: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.secondary,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.declutter_squeezer_header),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondary
                )
                StatusPill(text = stringResource(R.string.declutter_squeezer_pill), accent = Color(0xFF34D399))
            }
            Text(
                text = stringResource(R.string.declutter_squeezer_desc),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPickPhotoToSqueeze,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Icon(Icons.Outlined.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_squeeze_photo), style = MaterialTheme.typography.labelMedium)
                }
                if (state.isDemoMode) {
                    OutlinedButton(
                        onClick = onSimulateDemoSqueeze,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Text(stringResource(R.string.action_demo_squeeze), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                    }
                }
            }
            state.lastSqueezeSummary?.let { sq ->
                Text(
                    text = stringResource(
                        R.string.declutter_squeezer_saved_format,
                        sq.savedPercent,
                        sq.fileName,
                        ByteFormatter.format(sq.beforeBytes),
                        ByteFormatter.format(sq.afterBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF34D399)
                )
            }
        }
    }
}

@Composable
fun AppsFilterAndExperimentalCacheBar(
    state: ClearMyUiState,
    unusedCount: Int,
    palette: AuroraPalette,
    onSelectFilter: (AppsFilterMode) -> Unit,
    onToggleExperimentalOptIn: (Boolean) -> Unit,
    onEnableAccessibility: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onStartCacheSweep: () -> Unit,
    onStopCacheSweep: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppsFilterMode.entries.forEach { mode ->
                val selected = state.activeAppsFilter == mode
                val label = when (mode) {
                    AppsFilterMode.ALL -> stringResource(R.string.apps_filter_all)
                    AppsFilterMode.UNUSED_60_DAYS -> if (unusedCount > 0) {
                        stringResource(R.string.apps_filter_unused_count, unusedCount)
                    } else {
                        stringResource(R.string.apps_filter_unused)
                    }
                    AppsFilterMode.EXPERIMENTAL_CACHE -> stringResource(R.string.apps_filter_exp_cache)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(selected = selected, role = Role.RadioButton) { onSelectFilter(mode) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) palette.primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) palette.primary else Color.White.copy(alpha = 0.14f)
                    )
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) Color.White else TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                    )
                }
            }
        }

        if (state.activeAppsFilter == AppsFilterMode.UNUSED_60_DAYS &&
            !state.hasUsageStatsAccess && !state.isDemoMode
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.vault_unused_grant_prompt),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Button(
                        onClick = onGrantUsageAccess,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Text(stringResource(R.string.action_grant_usage_access), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (state.activeAppsFilter == AppsFilterMode.EXPERIMENTAL_CACHE) {
            GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.secondary) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPill(text = stringResource(R.string.vault_exp_cache_pill), accent = palette.secondary)
                        StatusPill(
                            text = if (state.isShizukuInstalled) {
                                stringResource(R.string.vault_exp_mode_privileged)
                            } else {
                                stringResource(R.string.vault_exp_mode_a11y_guard)
                            },
                            accent = if (state.isShizukuInstalled) Color(0xFF34D399) else TextMuted
                        )
                    }

                    Text(
                        text = stringResource(R.string.vault_exp_cache_disclosure),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = state.experimentalCacheOptIn,
                                role = Role.Switch,
                                onValueChange = onToggleExperimentalOptIn
                            ),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.vault_exp_cache_enable_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Switch(
                            checked = state.experimentalCacheOptIn,
                            onCheckedChange = null
                        )
                    }

                    if (state.experimentalCacheOptIn) {
                        if (state.cacheAutomationSession?.isActive == true) {
                            Button(
                                onClick = onStopCacheSweep,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE11D48))
                            ) {
                                Text(stringResource(R.string.action_stop_active_sweep))
                            }
                        } else if (!state.isCacheAccessibilityEnabled && !state.isDemoMode) {
                            Button(
                                onClick = onEnableAccessibility,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                            ) {
                                Text(stringResource(R.string.action_enable_accessibility_step))
                            }
                        } else {
                            Button(
                                onClick = onStartCacheSweep,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                            ) {
                                Text(stringResource(R.string.action_auto_clear_top5))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CleanupHistorySection(
    sessions: List<CleanupSessionRecord>,
    activeQuarantineIds: Set<String>,
    palette: AuroraPalette,
    onExportPlainTextLog: () -> Unit,
    onRestoreSession: (CleanupSessionRecord) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GlassCard(modifier = Modifier.fillMaxWidth(), accentColor = palette.primary) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.vault_history_header),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                    Text(
                        text = stringResource(R.string.vault_history_sessions_format, sessions.size),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onExportPlainTextLog,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_export_log), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }

        sessions.forEach { session ->
            val restorableCount = session.items.count { it.quarantineId in activeQuarantineIds }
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
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.vault_history_session_title_format,
                                    session.sectionTitle,
                                    session.items.size
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(
                                    R.string.vault_history_still_in_trash_format,
                                    restorableCount,
                                    session.items.size
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Text(
                            text = ByteFormatter.format(session.totalBytes),
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    session.items.take(3).forEach { item ->
                        Text(
                            text = "• ${ByteFormatter.shortenPath(item.originalPath)} (${ByteFormatter.format(item.sizeBytes)})",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (restorableCount > 0) {
                        Button(
                            onClick = { onRestoreSession(session) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                        ) {
                            Icon(Icons.Outlined.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                stringResource(R.string.action_one_tap_restore_count, restorableCount),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScheduleSettingsControls(
    schedule: PreviewScheduleSnapshot,
    palette: AuroraPalette,
    onUpdateSchedule: (ScanScheduleCadence, LowStorageThreshold) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.settings_schedule_title),
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ScanScheduleCadence.entries.forEach { cadence ->
                val selected = schedule.cadence == cadence
                val cadenceLabel = when (cadence) {
                    ScanScheduleCadence.OFF -> stringResource(R.string.settings_schedule_off)
                    ScanScheduleCadence.DAILY -> stringResource(R.string.settings_schedule_daily)
                    ScanScheduleCadence.WEEKLY -> stringResource(R.string.settings_schedule_weekly)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected = selected, role = Role.RadioButton) { onUpdateSchedule(cadence, schedule.lowStorageThreshold) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.primary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (selected) palette.primary else Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = cadenceLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.settings_low_storage_threshold),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LowStorageThreshold.entries.forEach { thresh ->
                val selected = schedule.lowStorageThreshold == thresh
                val threshLabel = when (thresh) {
                    LowStorageThreshold.GB_5 -> stringResource(R.string.threshold_5gb)
                    LowStorageThreshold.GB_10 -> stringResource(R.string.threshold_10gb)
                    LowStorageThreshold.GB_20 -> stringResource(R.string.threshold_20gb)
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .selectable(selected = selected, role = Role.RadioButton) { onUpdateSchedule(schedule.cadence, thresh) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) palette.secondary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, if (selected) palette.secondary else Color.White.copy(alpha = 0.14f))
                ) {
                    Text(
                        text = stringResource(R.string.settings_threshold_less_than_format, threshLabel),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else TextSecondary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
