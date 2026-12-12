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
import com.clearmycraft.clearmyandroid.core.platform.AndroidPlatformAdapters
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

            val allFilesSettingsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                viewModel.refreshPermissionsAndStores()
                if (AndroidPlatformAdapters.hasFullStorageAccess(this@MainActivity)) {
                    viewModel.runScan()
                }
            }

            LaunchedEffect(forceDemo) {
                viewModel.applyLaunchIntent(forceDemo = forceDemo)
            }

            ClearMyAndroidTheme(section = state.activeSection) {
                ClearMyAppScreen(
                    state = state,
                    onSelectSection = viewModel::selectSection,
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
                    onToggleDemoMode = viewModel::setDemoMode,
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
                    onAddManualExclusion = viewModel::addManualPathExclusion,
                    onRemovePathExclusion = viewModel::removePathExclusion,
                    onRemovePackageExclusion = viewModel::removePackageExclusion
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndStores()
    }
}
