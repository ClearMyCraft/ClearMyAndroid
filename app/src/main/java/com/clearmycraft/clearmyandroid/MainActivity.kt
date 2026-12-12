package com.clearmycraft.clearmyandroid

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.clearmycraft.clearmyandroid.core.automation.ScanScheduleCadence
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
import com.clearmycraft.clearmyandroid.localization.LocalizedAppContainer
import com.clearmycraft.clearmyandroid.ui.ClearMyViewModel
import com.clearmycraft.clearmyandroid.ui.screens.ClearMyAppScreen
import com.clearmycraft.clearmyandroid.ui.theme.ClearMyAndroidTheme

class MainActivity : ComponentActivity() {

    private val viewModel: ClearMyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)

        val forceDemo = intent?.getBooleanExtra("demo", false) == true

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val legacyPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.refreshPermissionsAndStores()
                viewModel.runScan()
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                viewModel.refreshPermissionsAndStores()
            }

            val allFilesSettingsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshPermissionsAndStores()
                if (AndroidPlatformAdapters.hasFullStorageAccess(this@MainActivity)) {
                    viewModel.runScan()
                }
            }

            val exifPhotoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri != null) {
                    viewModel.inspectSelectedPhoto(uri)
                }
            }

            val squeezePhotoPickerLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.GetContent()
            ) { uri ->
                if (uri != null) {
                    viewModel.squeezeSelectedPhoto(uri)
                }
            }

            LaunchedEffect(forceDemo) {
                viewModel.applyLaunchIntent(forceDemo = forceDemo)
            }

            LocalizedAppContainer(language = state.selectedLanguage) {
                ClearMyAndroidTheme(
                    section = state.activeSection,
                    vaultSubTab = state.activeVaultSubTab
                ) {
                    ClearMyAppScreen(
                        state = state,
                        onSelectSection = viewModel::selectSection,
                        onSelectShieldSubTab = viewModel::selectShieldSubTab,
                        onSelectSpaceLensSubTab = viewModel::selectSpaceLensSubTab,
                        onSelectVaultSubTab = viewModel::selectVaultSubTab,
                        onSelectAppsFilter = viewModel::selectAppsFilter,
                        onOpenTrashDirectly = viewModel::openTrashDirectly,
                        onRunScan = viewModel::runScan,
                        onRequestStorageAccess = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                runCatching {
                                    allFilesSettingsLauncher.launch(
                                        AndroidPlatformAdapters.manageAllFilesIntent(this@MainActivity)
                                    )
                                }
                            } else {
                                legacyPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        },
                        onEnableNotificationShield = {
                            runCatching {
                                startActivity(AndroidPlatformAdapters.notificationListenerSettingsIntent())
                            }
                        },
                        onGrantUsageAccess = {
                            runCatching {
                                startActivity(AndroidPlatformAdapters.usageAccessSettingsIntent())
                            }
                        },
                        onEnableAccessibilityService = {
                            runCatching {
                                startActivity(AndroidPlatformAdapters.accessibilitySettingsIntent())
                            }
                        },
                        onToggleExperimentalCacheOptIn = viewModel::setExperimentalCacheOptIn,
                        onStartExperimentalCacheSweep = {
                            viewModel.startExperimentalCacheSweep { firstIntent ->
                                runCatching { startActivity(firstIntent) }
                            }
                        },
                        onStopExperimentalCacheSweep = viewModel::stopExperimentalCacheSweep,
                        onUpdatePreviewSchedule = { cadence, threshold ->
                            if (cadence != ScanScheduleCadence.OFF && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                runCatching {
                                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            }
                            viewModel.updatePreviewSchedule(cadence, threshold)
                        },
                        onToggleDemoMode = viewModel::setDemoMode,
                        onToggleAutoSilenceScareware = viewModel::setAutoSilenceScareware,
                        onTogglePushSiteMute = viewModel::togglePushSiteMute,
                        onInvokePushUnsubscribe = viewModel::invokeNativeUnsubscribe,
                        onOpenWebsiteChannelKillSwitch = { browserPkg, channelId ->
                            runCatching {
                                startActivity(
                                    AndroidPlatformAdapters.websiteChannelKillSwitchIntent(
                                        context = this@MainActivity,
                                        browserPackage = browserPkg,
                                        channelId = channelId
                                    )
                                )
                            }
                        },
                        onPickPhotoForExifScrub = {
                            runCatching { exifPhotoPickerLauncher.launch("image/*") }
                        },
                        onSimulateDemoPhotoScrub = viewModel::simulateDemoPhotoScrub,
                        onScrubAndShareCurrentPhoto = {
                            viewModel.scrubInspectedPhotoAndBuildChooser { chooser ->
                                runCatching { startActivity(chooser) }
                            }
                        },
                        onPickPhotoToSqueeze = {
                            runCatching { squeezePhotoPickerLauncher.launch("image/*") }
                        },
                        onSimulateDemoPhotoSqueeze = viewModel::simulateDemoPhotoSqueeze,
                        onSanitizeClipboard = viewModel::sanitizeSystemClipboard,
                        onSanitizeCustomUrl = viewModel::sanitizeCustomText,
                        onWipeClipboard = viewModel::wipeSystemClipboard,
                        onExportHistoryPlainTextLog = {
                            viewModel.exportCleanupHistoryLog { chooser ->
                                runCatching { startActivity(chooser) }
                            }
                        },
                        onRestoreHistorySession = viewModel::restoreHistorySession,
                        onToggleCategoryFilter = viewModel::toggleCategoryFilter,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onToggleItemChecked = viewModel::toggleItemChecked,
                        onExcludeItem = viewModel::excludeItem,
                        onQuarantineSelected = viewModel::quarantineSelectedForSection,
                        onNavigateSpaceLens = viewModel::navigateSpaceLens,
                        onOpenAppSettings = { pkg ->
                            runCatching {
                                startActivity(AndroidPlatformAdapters.appDetailsSettingsIntent(pkg))
                            }
                        },
                        onUninstallApp = { pkg ->
                            runCatching {
                                startActivity(AndroidPlatformAdapters.uninstallPackageIntent(pkg))
                            }
                        },
                        onRestoreQuarantine = viewModel::restoreFromTrash,
                        onDeleteQuarantinePermanently = viewModel::deleteQuarantineEntryPermanently,
                        onEmptyTrash = viewModel::emptyTrash,
                        onDismissBanner = viewModel::dismissBannerMessage,
                        onOpenSettingsSheet = viewModel::setSettingsSheetVisible,
                        onOpenLanguageDialog = viewModel::setLanguageDialogVisible,
                        onSelectLanguage = viewModel::setLanguage,
                        onAddManualExclusion = viewModel::addManualPathExclusion,
                        onRemovePathExclusion = viewModel::removePathExclusion,
                        onRemovePackageExclusion = viewModel::removePackageExclusion
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndStores()
    }
}
