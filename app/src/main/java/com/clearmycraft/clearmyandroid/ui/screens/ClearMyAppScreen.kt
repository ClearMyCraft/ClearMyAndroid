package com.clearmycraft.clearmyandroid.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.clearmycraft.clearmyandroid.R
import com.clearmycraft.clearmyandroid.core.automation.LowStorageThreshold
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.model.AppSection
import com.clearmycraft.clearmyandroid.core.model.AppsFilterMode
import com.clearmycraft.clearmyandroid.core.model.CleanupCategory
import com.clearmycraft.clearmyandroid.core.model.CleanupItem
import com.clearmycraft.clearmyandroid.core.model.InstalledAppEntry
import com.clearmycraft.clearmyandroid.core.model.PushSiteAuditRecord
import com.clearmycraft.clearmyandroid.core.model.QuarantineEntry
import com.clearmycraft.clearmyandroid.core.model.ShieldSubTab
import com.clearmycraft.clearmyandroid.core.model.SpaceLensSubTab
import com.clearmycraft.clearmyandroid.core.model.SpaceNode
import com.clearmycraft.clearmyandroid.core.model.VaultSubTab
import com.clearmycraft.clearmyandroid.core.safety.CleanupSessionRecord
import com.clearmycraft.clearmyandroid.core.scanner.SpaceLensScanner
import com.clearmycraft.clearmyandroid.core.util.ByteFormatter
import com.clearmycraft.clearmyandroid.localization.AppLanguage
import com.clearmycraft.clearmyandroid.ui.ClearMyUiState
import com.clearmycraft.clearmyandroid.ui.components.AuroraBackdrop
import com.clearmycraft.clearmyandroid.ui.components.GlassCard
import com.clearmycraft.clearmyandroid.ui.components.GradientByteHero
import com.clearmycraft.clearmyandroid.ui.components.HeaderLanguageChip
import com.clearmycraft.clearmyandroid.ui.components.LanguageInlineSelector
import com.clearmycraft.clearmyandroid.ui.components.LanguageSwitcherDialog
import com.clearmycraft.clearmyandroid.ui.components.ProportionalUsageBar
import com.clearmycraft.clearmyandroid.ui.components.ScanOrbButton
import com.clearmycraft.clearmyandroid.ui.components.StatusPill
import com.clearmycraft.clearmyandroid.ui.theme.AuroraPalette
import com.clearmycraft.clearmyandroid.ui.theme.ObsidianElevated
import com.clearmycraft.clearmyandroid.ui.theme.TextMuted
import com.clearmycraft.clearmyandroid.ui.theme.TextPrimary
import com.clearmycraft.clearmyandroid.ui.theme.TextSecondary
import com.clearmycraft.clearmyandroid.ui.theme.auroraPaletteFor

private val PermanentDeleteRed = Color(0xFFE11D48)

@Composable
fun ClearMyAppScreen(
    state: ClearMyUiState,
    onSelectSection: (AppSection) -> Unit,
    onSelectShieldSubTab: (ShieldSubTab) -> Unit,
    onSelectSpaceLensSubTab: (SpaceLensSubTab) -> Unit,
    onSelectVaultSubTab: (VaultSubTab) -> Unit,
    onSelectAppsFilter: (AppsFilterMode) -> Unit,
    onOpenTrashDirectly: () -> Unit,
    onRunScan: () -> Unit,
    onRequestStorageAccess: () -> Unit,
    onEnableNotificationShield: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onEnableAccessibilityService: () -> Unit,
    onToggleExperimentalCacheOptIn: (Boolean) -> Unit,
    onStartExperimentalCacheSweep: () -> Unit,
    onStopExperimentalCacheSweep: () -> Unit,
    onUpdatePreviewSchedule: (ScanScheduleCadence, LowStorageThreshold) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onToggleAutoSilenceScareware: (Boolean) -> Unit,
    onTogglePushSiteMute: (PushSiteAuditRecord, Boolean) -> Unit,
    onInvokePushUnsubscribe: (PushSiteAuditRecord) -> Unit,
    onOpenWebsiteChannelKillSwitch: (String, String?) -> Unit,
    onPickPhotoForExifScrub: () -> Unit,
    onSimulateDemoPhotoScrub: () -> Unit,
    onScrubAndShareCurrentPhoto: () -> Unit,
    onPickPhotoToSqueeze: () -> Unit,
    onSimulateDemoPhotoSqueeze: () -> Unit,
    onSanitizeClipboard: () -> Unit,
    onSanitizeCustomUrl: (String) -> Unit,
    onWipeClipboard: () -> Unit,
    onExportHistoryPlainTextLog: () -> Unit,
    onRestoreHistorySession: (CleanupSessionRecord) -> Unit,
    onToggleCategoryFilter: (CleanupCategory?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleItemChecked: (String) -> Unit,
    onExcludeItem: (CleanupItem) -> Unit,
    onQuarantineSelected: (AppSection) -> Unit,
    onNavigateSpaceLens: (String) -> Unit,
    onOpenAppSettings: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onRestoreQuarantine: (QuarantineEntry) -> Unit,
    onDeleteQuarantinePermanently: (QuarantineEntry) -> Unit,
    onEmptyTrash: () -> Unit,
    onDismissBanner: () -> Unit,
    onOpenSettingsSheet: (Boolean) -> Unit,
    onOpenLanguageDialog: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAddManualExclusion: (String) -> Unit,
    onRemovePathExclusion: (String) -> Unit,
    onRemovePackageExclusion: (String) -> Unit
) {
    val palette = auroraPaletteFor(state.activeSection, state.activeVaultSubTab)
    var confirmEmptyTrash by remember { mutableStateOf(false) }
    var confirmMoveToTrash by remember { mutableStateOf(false) }
    var entryToDelete by remember { mutableStateOf<QuarantineEntry?>(null) }

    val activeCleanupItems = when (state.activeSection) {
        AppSection.SMART_CARE -> state.snapshot?.smartCareItems.orEmpty()
        AppSection.DECLUTTER -> state.snapshot?.declutterItems.orEmpty()
        else -> emptyList()
    }
    val selectedInSection = activeCleanupItems.filter { it.id in state.checkedItemIds }
    val selectedBytes = selectedInSection.sumOf { it.sizeBytes }

    AuroraBackdrop(section = state.activeSection, vaultSubTab = state.activeVaultSubTab) {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopHeaderBar(
                    isDemoMode = state.isDemoMode,
                    trashCount = state.quarantineEntries.size,
                    currentLanguage = state.selectedLanguage,
                    palette = palette,
                    onOpenTrash = onOpenTrashDirectly,
                    onToggleDemo = { onToggleDemoMode(!state.isDemoMode) },
                    onOpenLanguage = { onOpenLanguageDialog(true) },
                    onOpenSettings = { onOpenSettingsSheet(true) }
                )
            },
            bottomBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianElevated.copy(alpha = 0.94f))
                        .navigationBarsPadding()
                ) {
                    AnimatedVisibility(visible = selectedInSection.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            Button(
                                onClick = { confirmMoveToTrash = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.primary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        R.string.action_move_to_trash_format,
                                        selectedInSection.size,
                                        ByteFormatter.format(selectedBytes)
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    BottomAuroraNav(
                        activeSection = state.activeSection,
                        palette = palette,
                        onSelectSection = onSelectSection
                    )
                }
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!state.hasFullStorageAccess && !state.isDemoMode && state.activeSection != AppSection.SHIELD) {
                    item(key = "permission-banner") {
                        PermissionWelcomeBanner(
                            palette = palette,
                            onGrantAccess = onRequestStorageAccess,
                            onEnableDemo = { onToggleDemoMode(true) }
                        )
                    }
                }

                state.statusBannerMessage?.let { msg ->
                    item(key = "status-toast") {
                        GlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            accentColor = palette.primary,
                            cornerRadius = 16.dp,
                            fillAlpha = 0.11f
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onDismissBanner,
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_dismiss),
                                        tint = TextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when (state.activeSection) {
                    AppSection.SMART_CARE -> {
                        val items = state.snapshot?.smartCareItems.orEmpty()
                        val checkedBytes = items.filter { it.id in state.checkedItemIds }.sumOf { it.sizeBytes }
                        item(key = "smart-hero") {
                            SectionScannerHeroCard(
                                title = stringResource(R.string.care_hero_title),
                                heroBytes = if (state.snapshot != null) checkedBytes else 0L,
                                caption = if (state.snapshot != null) {
                                    stringResource(R.string.care_hero_caption_ready)
                                } else {
                                    stringResource(R.string.care_hero_caption_idle)
                                },
                                isScanning = state.isScanning,
                                progress = state.scanProgress?.fraction ?: 0f,
                                progressLabel = state.scanProgress?.stageTitle,
                                palette = palette,
                                onScan = onRunScan
                            )
                        }
                        if (items.isNotEmpty()) {
                            item(key = "smart-bento") {
                                CategoryBentoGrid(
                                    categories = listOf(
                                        CleanupCategory.APP_CORPSES,
                                        CleanupCategory.ORPHANED_APKS,
                                        CleanupCategory.EXPENDABLE_JUNK,
                                        CleanupCategory.EMPTY_FOLDERS
                                    ),
                                    items = items,
                                    selectedCategory = state.selectedCategoryFilter,
                                    palette = palette,
                                    onToggleCategory = onToggleCategoryFilter
                                )
                            }
                            item(key = "smart-search") {
                                GlassSearchField(
                                    query = state.searchQuery,
                                    placeholder = stringResource(R.string.care_search_placeholder),
                                    palette = palette,
                                    onQueryChange = onSearchQueryChange
                                )
                            }
                            val filtered = filterCleanupItems(items, state.selectedCategoryFilter, state.searchQuery)
                            items(filtered, key = { it.id }) { cleanupItem ->
                                CleanupItemRow(
                                    item = cleanupItem,
                                    checked = cleanupItem.id in state.checkedItemIds,
                                    palette = palette,
                                    onToggle = { onToggleItemChecked(cleanupItem.id) },
                                    onExclude = { onExcludeItem(cleanupItem) }
                                )
                            }
                        } else if (!state.isScanning && state.snapshot != null) {
                            item(key = "smart-clean") {
                                EmptyStateGlassCard(
                                    title = stringResource(R.string.care_empty_title),
                                    subtitle = stringResource(R.string.care_empty_subtitle),
                                    palette = palette
                                )
                            }
                        }
                    }

                    AppSection.SHIELD -> {
                        shieldTabItems(
                            state = state,
                            palette = palette,
                            onSelectSubTab = onSelectShieldSubTab,
                            onEnableNotificationShield = onEnableNotificationShield,
                            onToggleAutoSilenceScareware = onToggleAutoSilenceScareware,
                            onToggleSiteMute = onTogglePushSiteMute,
                            onInvokeUnsubscribe = onInvokePushUnsubscribe,
                            onOpenChannelKillSwitch = onOpenWebsiteChannelKillSwitch,
                            onOpenAppSettings = onOpenAppSettings,
                            onUninstallPackage = onUninstallApp,
                            onGrantUsageAccess = onGrantUsageAccess,
                            onRunScan = onRunScan,
                            onPickPhotoForExifScrub = onPickPhotoForExifScrub,
                            onSimulateDemoPhotoScrub = onSimulateDemoPhotoScrub,
                            onScrubAndShareCurrentPhoto = onScrubAndShareCurrentPhoto,
                            onSanitizeClipboard = onSanitizeClipboard,
                            onSanitizeCustomUrl = onSanitizeCustomUrl,
                            onWipeClipboard = onWipeClipboard
                        )
                    }

                    AppSection.DECLUTTER -> {
                        val items = state.snapshot?.declutterItems.orEmpty()
                        val checkedBytes = items.filter { it.id in state.checkedItemIds }.sumOf { it.sizeBytes }
                        item(key = "declutter-hero") {
                            SectionScannerHeroCard(
                                title = stringResource(R.string.declutter_hero_title),
                                heroBytes = if (state.snapshot != null) checkedBytes else 0L,
                                caption = if (state.snapshot != null) {
                                    stringResource(R.string.declutter_hero_caption_ready)
                                } else {
                                    stringResource(R.string.declutter_hero_caption_idle)
                                },
                                isScanning = state.isScanning,
                                progress = state.scanProgress?.fraction ?: 0f,
                                progressLabel = state.scanProgress?.stageTitle,
                                palette = palette,
                                onScan = onRunScan
                            )
                        }
                        item(key = "media-squeezer-card") {
                            MediaSqueezerCard(
                                state = state,
                                palette = palette,
                                onPickPhotoToSqueeze = onPickPhotoToSqueeze,
                                onSimulateDemoSqueeze = onSimulateDemoPhotoSqueeze
                            )
                        }
                        if (items.isNotEmpty()) {
                            item(key = "declutter-bento") {
                                CategoryBentoGrid(
                                    categories = listOf(
                                        CleanupCategory.EXACT_DUPLICATES,
                                        CleanupCategory.SIMILAR_BURSTS,
                                        CleanupCategory.BLURRY_PHOTOS,
                                        CleanupCategory.MESSAGING_MEDIA,
                                        CleanupCategory.SCREENSHOTS,
                                        CleanupCategory.LARGE_VIDEOS
                                    ),
                                    items = items,
                                    selectedCategory = state.selectedCategoryFilter,
                                    palette = palette,
                                    onToggleCategory = onToggleCategoryFilter
                                )
                            }
                            item(key = "declutter-search") {
                                GlassSearchField(
                                    query = state.searchQuery,
                                    placeholder = stringResource(R.string.declutter_search_placeholder),
                                    palette = palette,
                                    onQueryChange = onSearchQueryChange
                                )
                            }
                            val filtered = filterCleanupItems(items, state.selectedCategoryFilter, state.searchQuery)
                            items(filtered, key = { it.id }) { cleanupItem ->
                                CleanupItemRow(
                                    item = cleanupItem,
                                    checked = cleanupItem.id in state.checkedItemIds,
                                    palette = palette,
                                    onToggle = { onToggleItemChecked(cleanupItem.id) },
                                    onExclude = { onExcludeItem(cleanupItem) }
                                )
                            }
                        } else if (!state.isScanning && state.snapshot != null) {
                            item(key = "declutter-clean") {
                                EmptyStateGlassCard(
                                    title = stringResource(R.string.declutter_empty_title),
                                    subtitle = stringResource(R.string.declutter_empty_subtitle),
                                    palette = palette
                                )
                            }
                        }
                    }

                    AppSection.SPACE_LENS -> {
                        val snap = state.snapshot
                        if (snap == null) {
                            item(key = "spacelens-empty-scan") {
                                SectionScannerHeroCard(
                                    title = stringResource(R.string.lens_hero_title),
                                    heroBytes = 0L,
                                    caption = stringResource(R.string.lens_hero_caption_idle),
                                    isScanning = state.isScanning,
                                    progress = state.scanProgress?.fraction ?: 0f,
                                    progressLabel = state.scanProgress?.stageTitle,
                                    palette = palette,
                                    onScan = onRunScan
                                )
                            }
                        } else {
                            item(key = "spacelens-subtabs") {
                                SpaceLensSegmentedBar(
                                    active = state.activeSpaceLensSubTab,
                                    palette = palette,
                                    onSelect = onSelectSpaceLensSubTab
                                )
                            }

                            when (state.activeSpaceLensSubTab) {
                                SpaceLensSubTab.FOLDER_TREE -> {
                                    val currentNode = SpaceLensScanner.findNode(snap.spaceRoot, state.spaceLensCurrentPath)
                                        ?: snap.spaceRoot
                                    val crumbs = SpaceLensScanner.breadcrumbs(snap.spaceRoot, currentNode.path)

                                    item(key = "spacelens-overview") {
                                        GlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            accentColor = palette.primary
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(18.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    GradientByteHero(
                                                        bytes = currentNode.sizeBytes,
                                                        caption = stringResource(
                                                            R.string.lens_files_mapped_format,
                                                            currentNode.name,
                                                            currentNode.itemCount
                                                        ),
                                                        palette = palette
                                                    )
                                                    StatusPill(
                                                        text = stringResource(
                                                            R.string.lens_free_format,
                                                            ByteFormatter.format(snap.storageOverview.freeBytes)
                                                        ),
                                                        accent = palette.secondary
                                                    )
                                                }
                                                if (snap.storageOverview.totalBytes > 0L) {
                                                    ProportionalUsageBar(
                                                        fraction = snap.storageOverview.usedFraction,
                                                        palette = palette,
                                                        modifier = Modifier.fillMaxWidth(),
                                                        height = 9.dp
                                                    )
                                                    Text(
                                                        text = stringResource(
                                                            R.string.lens_used_of_total_format,
                                                            ByteFormatter.format(snap.storageOverview.usedBytes),
                                                            ByteFormatter.format(snap.storageOverview.totalBytes)
                                                        ),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    item(key = "spacelens-breadcrumbs") {
                                        SpaceLensBreadcrumbBar(
                                            crumbs = crumbs,
                                            palette = palette,
                                            onNavigate = onNavigateSpaceLens
                                        )
                                    }

                                    val denom = currentNode.sizeBytes.coerceAtLeast(1L)
                                    items(currentNode.children, key = { it.path }) { child ->
                                        SpaceNodeRow(
                                            node = child,
                                            parentBytes = denom,
                                            palette = palette,
                                            onClick = {
                                                if (child.isDirectory && child.children.isNotEmpty()) {
                                                    onNavigateSpaceLens(child.path)
                                                }
                                            }
                                        )
                                    }
                                }

                                SpaceLensSubTab.OTHER_EXPLAINER -> {
                                    if (snap.storageBugs.isNotEmpty()) {
                                        item(key = "bugs-header") {
                                            Text(
                                                text = stringResource(R.string.lens_bugs_header_format, snap.storageBugs.size),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFF59E0B)
                                            )
                                        }
                                        items(snap.storageBugs, key = { it.id }) { bug ->
                                            KnownStorageBugCard(bug = bug, palette = palette)
                                        }
                                    }

                                    item(key = "other-header") {
                                        Text(
                                            text = stringResource(R.string.lens_other_header),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondary
                                        )
                                    }
                                    items(snap.systemBuckets, key = { it.id }) { bucket ->
                                        SystemBucketExplainerCard(bucket = bucket, palette = palette)
                                    }
                                }

                                SpaceLensSubTab.TRENDS -> {
                                    item(key = "storage-trend-card") {
                                        StorageTrendCard(trend = snap.storageTrend, palette = palette)
                                    }
                                }
                            }
                        }
                    }

                    AppSection.VAULT -> {
                        item(key = "vault-segmented-bar") {
                            VaultSegmentedSubBar(
                                active = state.activeVaultSubTab,
                                appCount = state.snapshot?.installedApps?.size ?: 0,
                                trashCount = state.quarantineEntries.size,
                                historyCount = state.cleanupHistorySessions.size,
                                palette = palette,
                                onSelect = onSelectVaultSubTab
                            )
                        }

                        when (state.activeVaultSubTab) {
                            VaultSubTab.APPS -> {
                                val apps = state.snapshot?.installedApps.orEmpty()
                                val unusedCount = apps.count { it.isUnusedOver60Days }
                                val totalAppsFootprint = apps.sumOf { it.totalVisibleBytes }
                                item(key = "apps-hero") {
                                    SectionScannerHeroCard(
                                        title = stringResource(R.string.vault_apps_hero_title),
                                        heroBytes = totalAppsFootprint,
                                        caption = stringResource(R.string.vault_apps_hero_caption_format, apps.size, unusedCount),
                                        isScanning = state.isScanning,
                                        progress = state.scanProgress?.fraction ?: 0f,
                                        progressLabel = state.scanProgress?.stageTitle,
                                        palette = palette,
                                        onScan = onRunScan
                                    )
                                }
                                item(key = "apps-filters-and-exp-cache") {
                                    AppsFilterAndExperimentalCacheBar(
                                        state = state,
                                        unusedCount = unusedCount,
                                        palette = palette,
                                        onSelectFilter = onSelectAppsFilter,
                                        onToggleExperimentalOptIn = onToggleExperimentalCacheOptIn,
                                        onEnableAccessibility = onEnableAccessibilityService,
                                        onGrantUsageAccess = onGrantUsageAccess,
                                        onStartCacheSweep = onStartExperimentalCacheSweep,
                                        onStopCacheSweep = onStopExperimentalCacheSweep
                                    )
                                }
                                if (apps.isNotEmpty()) {
                                    item(key = "apps-search") {
                                        GlassSearchField(
                                            query = state.searchQuery,
                                            placeholder = stringResource(R.string.vault_apps_search_placeholder),
                                            palette = palette,
                                            onQueryChange = onSearchQueryChange
                                        )
                                    }
                                    val q = state.searchQuery.trim().lowercase()
                                    val baseApps = if (state.activeAppsFilter == AppsFilterMode.UNUSED_60_DAYS) {
                                        apps.filter { it.isUnusedOver60Days }
                                    } else {
                                        apps
                                    }
                                    val filteredApps = if (q.isEmpty()) {
                                        baseApps
                                    } else {
                                        baseApps.filter {
                                            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                                        }
                                    }
                                    items(filteredApps, key = { it.packageName }) { app ->
                                        InstalledAppCard(
                                            app = app,
                                            palette = palette,
                                            onOpenSettings = { onOpenAppSettings(app.packageName) },
                                            onUninstall = { onUninstallApp(app.packageName) }
                                        )
                                    }
                                }
                            }

                            VaultSubTab.TRASH -> {
                                val trashBytes = state.quarantineEntries.sumOf { it.sizeBytes }
                                item(key = "trash-hero") {
                                    GlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        accentColor = palette.primary
                                    ) {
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
                                                GradientByteHero(
                                                    bytes = trashBytes,
                                                    caption = stringResource(
                                                        R.string.vault_trash_caption_format,
                                                        state.quarantineEntries.size
                                                    ),
                                                    palette = palette
                                                )
                                                if (state.quarantineEntries.isNotEmpty()) {
                                                    OutlinedButton(
                                                        onClick = { confirmEmptyTrash = true },
                                                        shape = RoundedCornerShape(14.dp),
                                                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.6f))
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteSweep,
                                                            contentDescription = null,
                                                            tint = palette.primary,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(stringResource(R.string.action_empty_trash), color = TextPrimary)
                                                    }
                                                }
                                            }
                                            Text(
                                                text = stringResource(R.string.vault_trash_safety_desc),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                }

                                if (state.quarantineEntries.isEmpty()) {
                                    item(key = "trash-empty") {
                                        EmptyStateGlassCard(
                                            title = stringResource(R.string.vault_trash_empty_title),
                                            subtitle = stringResource(R.string.vault_trash_empty_subtitle),
                                            palette = palette
                                        )
                                    }
                                } else {
                                    items(state.quarantineEntries, key = { it.id }) { entry ->
                                        QuarantineEntryCard(
                                            entry = entry,
                                            palette = palette,
                                            onRestore = { onRestoreQuarantine(entry) },
                                            onDelete = { entryToDelete = entry }
                                        )
                                    }
                                }
                            }

                            VaultSubTab.HISTORY -> {
                                item(key = "cleanup-history-list") {
                                    val activeIds = state.quarantineEntries.map { it.id }.toSet()
                                    CleanupHistorySection(
                                        sessions = state.cleanupHistorySessions,
                                        activeQuarantineIds = activeIds,
                                        palette = palette,
                                        onExportPlainTextLog = onExportHistoryPlainTextLog,
                                        onRestoreSession = onRestoreHistorySession
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmMoveToTrash) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_move_trash_title),
            body = stringResource(
                R.string.dialog_move_trash_body,
                selectedInSection.size,
                ByteFormatter.format(selectedBytes)
            ),
            confirmLabel = stringResource(R.string.action_move_to_trash),
            confirmColor = palette.primary,
            onConfirm = { onQuarantineSelected(state.activeSection) },
            onDismiss = { confirmMoveToTrash = false }
        )
    }

    entryToDelete?.let { entry ->
        ConfirmDialog(
            title = stringResource(R.string.dialog_delete_entry_title),
            body = stringResource(
                R.string.dialog_delete_entry_body,
                entry.title,
                ByteFormatter.format(entry.sizeBytes)
            ),
            confirmLabel = stringResource(R.string.cd_delete_permanently),
            confirmColor = PermanentDeleteRed,
            onConfirm = { onDeleteQuarantinePermanently(entry) },
            onDismiss = { entryToDelete = null }
        )
    }

    if (confirmEmptyTrash) {
        ConfirmDialog(
            title = stringResource(R.string.dialog_empty_trash_title),
            body = stringResource(
                R.string.dialog_empty_trash_body,
                state.quarantineEntries.size,
                ByteFormatter.format(state.quarantineEntries.sumOf { it.sizeBytes })
            ),
            confirmLabel = stringResource(R.string.action_empty_permanently),
            confirmColor = PermanentDeleteRed,
            onConfirm = onEmptyTrash,
            onDismiss = { confirmEmptyTrash = false }
        )
    }

    if (state.showLanguageDialog) {
        LanguageSwitcherDialog(
            currentLanguage = state.selectedLanguage,
            palette = palette,
            onSelectLanguage = onSelectLanguage,
            onDismiss = { onOpenLanguageDialog(false) }
        )
    }

    if (state.showSettingsSheet) {
        SettingsAndExclusionsDialog(
            state = state,
            palette = palette,
            onDismiss = { onOpenSettingsSheet(false) },
            onSelectLanguage = onSelectLanguage,
            onToggleDemoMode = onToggleDemoMode,
            onUpdateSchedule = onUpdatePreviewSchedule,
            onAddPath = onAddManualExclusion,
            onRemovePath = onRemovePathExclusion,
            onRemovePackage = onRemovePackageExclusion
        )
    }
}

@Composable
private fun VaultSegmentedSubBar(
    active: VaultSubTab,
    appCount: Int,
    trashCount: Int,
    historyCount: Int,
    palette: AuroraPalette,
    onSelect: (VaultSubTab) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VaultSubTab.entries.forEach { tab ->
            val selected = tab == active
            val label = when (tab) {
                VaultSubTab.APPS -> if (appCount > 0) {
                    stringResource(R.string.vault_tab_apps_count, appCount)
                } else {
                    stringResource(R.string.vault_tab_apps)
                }
                VaultSubTab.TRASH -> if (trashCount > 0) {
                    stringResource(R.string.vault_tab_trash_count, trashCount)
                } else {
                    stringResource(R.string.vault_tab_trash)
                }
                VaultSubTab.HISTORY -> if (historyCount > 0) {
                    stringResource(R.string.vault_tab_history_count, historyCount)
                } else {
                    stringResource(R.string.vault_tab_history)
                }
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
                    text = label,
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
private fun TopHeaderBar(
    isDemoMode: Boolean,
    trashCount: Int,
    currentLanguage: AppLanguage,
    palette: AuroraPalette,
    onOpenTrash: () -> Unit,
    onToggleDemo: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Surface(
                modifier = Modifier.size(42.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.10f),
                border = BorderStroke(
                    1.dp,
                    Brush.linearGradient(listOf(Color.White.copy(alpha = 0.35f), palette.primary.copy(alpha = 0.4f)))
                )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.logo_mark),
                    contentDescription = stringResource(R.string.app_name),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp)
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.badge_zero_internet_offline),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF34D399),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (trashCount > 0) {
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onOpenTrash),
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFF34D399).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.45f))
                ) {
                    Text(
                        text = stringResource(R.string.header_trash_count, trashCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF34D399),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
            HeaderLanguageChip(
                currentLanguage = currentLanguage,
                palette = palette,
                onClick = onOpenLanguage
            )
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable(onClick = onToggleDemo),
                shape = RoundedCornerShape(999.dp),
                color = if (isDemoMode) palette.primary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
                border = BorderStroke(
                    1.dp,
                    if (isDemoMode) palette.primary else Color.White.copy(alpha = 0.18f)
                )
            ) {
                Text(
                    text = if (isDemoMode) stringResource(R.string.header_demo_on) else stringResource(R.string.header_demo_off),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDemoMode) Color.White else TextSecondary,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.cd_settings_schedule),
                    tint = TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionWelcomeBanner(
    palette: AuroraPalette,
    onGrantAccess: () -> Unit,
    onEnableDemo: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary,
        fillAlpha = 0.10f
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.perm_banner_title),
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Text(
                text = stringResource(R.string.perm_banner_body),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGrantAccess,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                ) {
                    Text(stringResource(R.string.action_grant_access), style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onEnableDemo,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
                ) {
                    Text(stringResource(R.string.action_preview_demo), style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun SectionScannerHeroCard(
    title: String,
    heroBytes: Long,
    caption: String,
    isScanning: Boolean,
    progress: Float,
    progressLabel: String?,
    palette: AuroraPalette,
    onScan: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = palette.secondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GradientByteHero(
                    bytes = heroBytes,
                    caption = if (isScanning) (progressLabel ?: stringResource(R.string.scanning_storage_default)) else caption,
                    palette = palette,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                ScanOrbButton(
                    isScanning = isScanning,
                    progressFraction = progress,
                    palette = palette,
                    onClick = onScan
                )
            }
        }
    }
}

@Composable
private fun CategoryBentoGrid(
    categories: List<CleanupCategory>,
    items: List<CleanupItem>,
    selectedCategory: CleanupCategory?,
    palette: AuroraPalette,
    onToggleCategory: (CleanupCategory?) -> Unit
) {
    val rows = categories.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (row in rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                for (category in row) {
                    val catItems = items.filter { it.category == category }
                    val catBytes = catItems.sumOf { it.sizeBytes }
                    val isSelected = selectedCategory == category
                    GlassCard(
                        modifier = Modifier.weight(1f),
                        accentColor = if (isSelected) palette.primary else Color.White,
                        cornerRadius = 18.dp,
                        fillAlpha = if (isSelected) 0.16f else 0.07f,
                        onClick = { onToggleCategory(category) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = ByteFormatter.format(catBytes),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) palette.secondary else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = category.localizedTitle(),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.bento_items_count, catItems.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSearchField(
    query: String,
    placeholder: String,
    palette: AuroraPalette,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = TextSecondary
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_clear_search), tint = TextSecondary)
                }
            }
        },
        placeholder = {
            Text(placeholder, style = MaterialTheme.typography.bodySmall, color = TextMuted)
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
            focusedContainerColor = Color.White.copy(alpha = 0.07f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.05f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
}

@Composable
private fun CleanupItemRow(
    item: CleanupItem,
    checked: Boolean,
    palette: AuroraPalette,
    onToggle: () -> Unit,
    onExclude: () -> Unit
) {
    val isPreservedKeep = !item.checkedByDefault && (
        item.category == CleanupCategory.EXACT_DUPLICATES ||
            item.category == CleanupCategory.SIMILAR_BURSTS
        )
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = if (checked) palette.primary else Color.White,
        cornerRadius = 18.dp,
        fillAlpha = if (checked) 0.10f else 0.06f,
        onClick = onToggle
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // The whole card toggles (GlassCard onClick); the checkbox only shows state, so
            // TalkBack announces one "checked / not checked" item instead of two targets.
            Checkbox(
                checked = checked,
                onCheckedChange = null,
                colors = CheckboxDefaults.colors(
                    checkedColor = palette.primary,
                    uncheckedColor = TextMuted
                )
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                item.badge?.let { badgeText ->
                    StatusPill(
                        text = badgeText,
                        accent = if (isPreservedKeep) Color(0xFF34D399) else palette.secondary
                    )
                }
                Text(
                    text = stringResource(R.string.item_why_safe_prefix, item.safetyReason),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ByteFormatter.format(item.sizeBytes),
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onExclude,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = stringResource(R.string.cd_exclude_path),
                        tint = TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpaceLensBreadcrumbBar(
    crumbs: List<SpaceNode>,
    palette: AuroraPalette,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (crumbs.size > 1) {
            IconButton(
                onClick = { onNavigate(crumbs[crumbs.lastIndex - 1].path) },
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.cd_up_one_folder),
                    tint = TextPrimary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        crumbs.forEachIndexed { index, node ->
            val isLast = index == crumbs.lastIndex
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onNavigate(node.path) },
                shape = RoundedCornerShape(999.dp),
                color = if (isLast) palette.primary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.07f),
                border = BorderStroke(
                    1.dp,
                    if (isLast) palette.primary else Color.White.copy(alpha = 0.14f)
                )
            ) {
                Text(
                    text = node.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isLast) Color.White else TextSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun SpaceNodeRow(
    node: SpaceNode,
    parentBytes: Long,
    palette: AuroraPalette,
    onClick: () -> Unit
) {
    val share = (node.sizeBytes.toFloat() / parentBytes.toFloat()).coerceIn(0f, 1f)
    val percentText = "${(share * 100f).toInt()}%"

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary,
        cornerRadius = 18.dp,
        onClick = if (node.isDirectory && node.children.isNotEmpty()) onClick else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (node.isDirectory) Icons.Outlined.FolderOpen else Icons.AutoMirrored.Outlined.InsertDriveFile,
                        contentDescription = null,
                        tint = if (node.isDirectory) palette.primary else TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = node.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (node.isDirectory) {
                                stringResource(R.string.lens_folder_drill_format, node.itemCount)
                            } else {
                                stringResource(R.string.lens_file_single)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = ByteFormatter.format(node.sizeBytes),
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = percentText,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondary
                    )
                }
            }
            ProportionalUsageBar(
                fraction = share,
                palette = palette,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun InstalledAppCard(
    app: InstalledAppEntry,
    palette: AuroraPalette,
    onOpenSettings: () -> Unit,
    onUninstall: () -> Unit
) {
    val supportsAndroid15Archive = Build.VERSION.SDK_INT >= 35
    val primaryBtnLabel = if (app.isUnusedOver60Days && supportsAndroid15Archive) {
        stringResource(R.string.action_archive_info)
    } else if (app.isUnusedOver60Days) {
        stringResource(R.string.action_archive_cache)
    } else {
        stringResource(R.string.action_app_info_cache)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary,
        cornerRadius = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${app.packageName} · v${app.versionName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = ByteFormatter.format(app.totalVisibleBytes),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    text = stringResource(R.string.app_pill_apk_format, ByteFormatter.format(app.apkSizeBytes)),
                    accent = palette.primary
                )
                if (app.sharedMediaBytes > 0L) {
                    StatusPill(
                        text = stringResource(R.string.app_pill_media_format, ByteFormatter.format(app.sharedMediaBytes)),
                        accent = palette.secondary
                    )
                }
                app.daysSinceUsed?.let { days ->
                    if (days >= 60) {
                        StatusPill(
                            text = stringResource(R.string.app_pill_unused_days_format, days),
                            accent = Color(0xFFFB7185)
                        )
                    }
                }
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
                    Text(primaryBtnLabel, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onUninstall,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.secondary.copy(alpha = 0.45f))
                ) {
                    Text(stringResource(R.string.action_uninstall), style = MaterialTheme.typography.labelMedium, color = palette.secondary)
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    confirmColor: Color,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = { Text(title, color = TextPrimary) },
        text = { Text(body, color = TextSecondary) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(containerColor = confirmColor)
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

@Composable
private fun QuarantineEntryCard(
    entry: QuarantineEntry,
    palette: AuroraPalette,
    onRestore: () -> Unit,
    onDelete: () -> Unit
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
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = ByteFormatter.shortenPath(entry.originalPath),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = ByteFormatter.format(entry.sizeBytes),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = entry.categoryName, accent = palette.secondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onRestore,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestoreFromTrash,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(stringResource(R.string.action_restore), style = MaterialTheme.typography.labelMedium)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_permanently),
                            tint = TextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyStateGlassCard(
    title: String,
    subtitle: String,
    palette: AuroraPalette
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        accentColor = palette.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
    }
}

@Composable
private fun BottomAuroraNav(
    activeSection: AppSection,
    palette: AuroraPalette,
    onSelectSection: (AppSection) -> Unit
) {
    NavigationBar(
        containerColor = Color.Transparent,
        tonalElevation = 0.dp
    ) {
        AppSection.entries.forEach { section ->
            val selected = section == activeSection
            val icon: ImageVector = when (section) {
                AppSection.SMART_CARE -> Icons.Outlined.AutoAwesome
                AppSection.SHIELD -> Icons.Outlined.Shield
                AppSection.DECLUTTER -> Icons.Outlined.PhotoLibrary
                AppSection.SPACE_LENS -> Icons.Outlined.DonutLarge
                AppSection.VAULT -> Icons.Outlined.Apps
            }
            val tabTitle = section.localizedTitle()

            NavigationBarItem(
                selected = selected,
                onClick = { onSelectSection(section) },
                icon = { Icon(imageVector = icon, contentDescription = tabTitle) },
                label = {
                    Text(
                        text = tabTitle,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = palette.primary,
                    indicatorColor = palette.primary.copy(alpha = 0.28f),
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}

@Composable
private fun SettingsAndExclusionsDialog(
    state: ClearMyUiState,
    palette: AuroraPalette,
    onDismiss: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleDemoMode: (Boolean) -> Unit,
    onUpdateSchedule: (ScanScheduleCadence, LowStorageThreshold) -> Unit,
    onAddPath: (String) -> Unit,
    onRemovePath: (String) -> Unit,
    onRemovePackage: (String) -> Unit
) {
    var manualPath by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianElevated,
        title = {
            Text(stringResource(R.string.settings_dialog_title), color = TextPrimary)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_zero_telemetry_proof),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF34D399)
                )

                LanguageInlineSelector(
                    currentLanguage = state.selectedLanguage,
                    palette = palette,
                    onSelectLanguage = onSelectLanguage
                )

                ScheduleSettingsControls(
                    schedule = state.scheduleConfig,
                    palette = palette,
                    onUpdateSchedule = onUpdateSchedule
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = state.isDemoMode,
                            role = Role.Switch,
                            onValueChange = onToggleDemoMode
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_demo_mode_title), style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text(stringResource(R.string.settings_demo_mode_subtitle), style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(
                        checked = state.isDemoMode,
                        onCheckedChange = null
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = manualPath,
                        onValueChange = { manualPath = it },
                        placeholder = {
                            Text(
                                stringResource(R.string.settings_exclusion_placeholder),
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (manualPath.isNotBlank()) {
                                onAddPath(manualPath)
                                manualPath = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.primary)
                    ) {
                        Text(stringResource(R.string.action_add))
                    }
                }

                val allExclusions = state.excludedPaths.map { "path" to it } +
                    state.excludedPackages.map { "pkg" to it }

                if (allExclusions.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_exclusions_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        allExclusions.take(6).forEach { (kind, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        if (kind == "path") onRemovePath(value) else onRemovePackage(value)
                                    }
                                ) {
                                    Text(stringResource(R.string.action_remove), color = palette.secondary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_done), color = palette.primary)
            }
        }
    )
}

@Composable
private fun AppSection.localizedTitle(): String = when (this) {
    AppSection.SMART_CARE -> stringResource(R.string.nav_care)
    AppSection.SHIELD -> stringResource(R.string.nav_shield)
    AppSection.DECLUTTER -> stringResource(R.string.nav_declutter)
    AppSection.SPACE_LENS -> stringResource(R.string.nav_lens)
    AppSection.VAULT -> stringResource(R.string.nav_vault)
}

@Composable
private fun CleanupCategory.localizedTitle(): String = when (this) {
    CleanupCategory.ORPHANED_APKS -> stringResource(R.string.cat_orphaned_apks)
    CleanupCategory.EXPENDABLE_JUNK -> stringResource(R.string.cat_expendable_junk)
    CleanupCategory.APP_CORPSES -> stringResource(R.string.cat_app_corpses)
    CleanupCategory.EMPTY_FOLDERS -> stringResource(R.string.cat_empty_folders)
    CleanupCategory.EXACT_DUPLICATES -> stringResource(R.string.cat_exact_duplicates)
    CleanupCategory.SIMILAR_BURSTS -> stringResource(R.string.cat_similar_bursts)
    CleanupCategory.BLURRY_PHOTOS -> stringResource(R.string.cat_blurry_photos)
    CleanupCategory.MESSAGING_MEDIA -> stringResource(R.string.cat_messaging_media)
    CleanupCategory.SCREENSHOTS -> stringResource(R.string.cat_screenshots)
    CleanupCategory.LARGE_VIDEOS -> stringResource(R.string.cat_large_videos)
}

private fun filterCleanupItems(
    items: List<CleanupItem>,
    categoryFilter: CleanupCategory?,
    searchQuery: String
): List<CleanupItem> {
    val q = searchQuery.trim().lowercase()
    return items.filter { item ->
        val matchesCategory = categoryFilter == null || item.category == categoryFilter
        val matchesQuery = q.isEmpty() ||
            item.title.lowercase().contains(q) ||
            item.subtitle.lowercase().contains(q) ||
            item.path.lowercase().contains(q) ||
            (item.badge?.lowercase()?.contains(q) == true)
        matchesCategory && matchesQuery
    }
}
