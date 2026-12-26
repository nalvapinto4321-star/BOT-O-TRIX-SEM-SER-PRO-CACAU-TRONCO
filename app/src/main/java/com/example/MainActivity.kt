package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.SensitivityProfile
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.components.CyberBackground
import com.example.ui.screens.CalibratorScreen
import com.example.ui.screens.LabScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SavedProfilesScreen
import com.example.ui.theme.CarbonNavy
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.CyberCyanContainer
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TrickSensiTheme
import com.example.ui.theme.VoidObsidian

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val appDestinations = listOf(
    NavDestination(AppTab.CALIBRATOR, R.string.nav_calibrator, Icons.Rounded.TouchApp, Icons.Outlined.TouchApp, "nav_calibrator"),
    NavDestination(AppTab.RESULT, R.string.nav_result, Icons.Rounded.GpsFixed, Icons.Outlined.GpsFixed, "nav_result"),
    NavDestination(AppTab.SAVED, R.string.nav_saved, Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks, "nav_saved"),
    NavDestination(AppTab.LAB, R.string.nav_lab, Icons.Rounded.Speed, Icons.Outlined.Speed, "nav_lab"),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        setContent {
            TrickSensiTheme {
                TrickSensiApp()
            }
        }
    }
}

@Composable
private fun TrickSensiApp(
    viewModel: MainViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedProfiles by viewModel.savedProfiles.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    if (uiState.selectedTab != AppTab.CALIBRATOR && !uiState.isFullScreenArenaOpen) {
        BackHandler {
            viewModel.selectTab(AppTab.CALIBRATOR)
        }
    }

    val copyProfileToClipboard: (SensitivityProfile) -> Unit = { profile ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("TrickSensi AI", profile.toShareText()))
        viewModel.showMessage("Sensibilidade \"${profile.codename}\" copiada!")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        CyberBackground {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = CarbonNavy,
                            contentColor = CyberCyan,
                            shape = RoundedCornerShape(14.dp),
                        )
                    }
                },
                bottomBar = {
                    if (!useNavRail && !uiState.isFullScreenArenaOpen) {
                        NavigationBar(
                            containerColor = CarbonNavy.copy(alpha = 0.96f),
                            contentColor = CyberCyan,
                            windowInsets = WindowInsets.navigationBars,
                            tonalElevation = 8.dp,
                        ) {
                            appDestinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    modifier = Modifier.testTag(dest.tag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CyberCyan,
                                        selectedTextColor = CyberCyan,
                                        indicatorColor = CyberCyanContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavRail && !uiState.isFullScreenArenaOpen) {
                        NavigationRail(
                            containerColor = VoidObsidian.copy(alpha = 0.92f),
                        ) {
                            appDestinations.forEach { dest ->
                                val selected = uiState.selectedTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    modifier = Modifier.testTag(dest.tag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = CyberCyan,
                                        selectedTextColor = CyberCyan,
                                        indicatorColor = CyberCyanContainer,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxSize(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        when (uiState.selectedTab) {
                            AppTab.CALIBRATOR -> CalibratorScreen(
                                uiState = uiState,
                                onFireButtonSizeChange = viewModel::updateFireButtonSize,
                                onPlayStyleSelect = viewModel::selectPlayStyle,
                                onSampleRecorded = viewModel::recordDragSample,
                                onClearSamples = viewModel::clearDragSamples,
                                onOpenFullScreen = { viewModel.setFullScreenArenaOpen(true) },
                                onCloseFullScreen = { viewModel.setFullScreenArenaOpen(false) },
                                onGenerateClick = viewModel::generateSensitivityWithAi,
                                onDismissError = viewModel::dismissAiError,
                            )

                            AppTab.RESULT -> ResultScreen(
                                profile = uiState.activeProfile,
                                isSaved = uiState.isCurrentProfileSaved,
                                onCopyClick = copyProfileToClipboard,
                                onSaveClick = viewModel::saveActiveProfile,
                                onGoCalibrate = { viewModel.selectTab(AppTab.CALIBRATOR) },
                                onTweakProfile = viewModel::updateActiveProfileValue,
                            )

                            AppTab.SAVED -> SavedProfilesScreen(
                                profiles = savedProfiles,
                                onOpenProfile = viewModel::openSavedProfile,
                                onCopyProfile = copyProfileToClipboard,
                                onDeleteProfile = viewModel::deleteSavedProfile,
                                onGoCalibrate = { viewModel.selectTab(AppTab.CALIBRATOR) },
                            )

                            AppTab.LAB -> LabScreen(
                                device = uiState.device,
                                checklistItems = uiState.checklistItems,
                                onToggleChecklist = viewModel::toggleChecklistItem,
                            )
                        }
                    }
                }
            }
        }
    }
}
