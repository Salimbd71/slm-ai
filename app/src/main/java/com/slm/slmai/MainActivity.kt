package com.slm.slmai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.slm.slmai.domain.model.AssistantGender
import com.slm.slmai.platform.AdMobBannerBar
import com.slm.slmai.platform.AdMobManager
import com.slm.slmai.platform.findActivity
import com.slm.slmai.ui.components.FuturisticBackdrop
import com.slm.slmai.ui.navigation.SlmRoute
import com.slm.slmai.ui.screens.HistoryScreen
import com.slm.slmai.ui.screens.HomeScreen
import com.slm.slmai.ui.screens.LanguageScreen
import com.slm.slmai.ui.screens.OnboardingPermissionsScreen
import com.slm.slmai.ui.screens.PermissionsScreen
import com.slm.slmai.ui.screens.SettingsScreen
import com.slm.slmai.ui.screens.SplashScreen
import com.slm.slmai.ui.screens.VoiceSelectionScreen
import com.slm.slmai.ui.theme.LocalSlmColors
import com.slm.slmai.ui.theme.SlmAiTheme
import com.slm.slmai.ui.viewmodel.AssistantViewModel

private data class TopLevelTab(
    val route: SlmRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        AdMobManager.initialize(this)
        setContent {
            SlmAiApp()
        }
    }
}

@Composable
fun SlmAiApp(
    viewModel: AssistantViewModel = viewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val voices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val apiKeyTestState by viewModel.apiKeyTestState.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppPaused()
            } else if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSystemStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    SlmAiTheme(themeStyle = settings.themeStyle) {
        val navController = rememberNavController()
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination
        val slmColors = LocalSlmColors.current

        val tabs = listOf(
            TopLevelTab(
                route = SlmRoute.Home,
                label = "Assistant",
                selectedIcon = Icons.Rounded.Mic,
                unselectedIcon = Icons.Outlined.Mic,
                testTag = "nav_tab_home",
            ),
            TopLevelTab(
                route = SlmRoute.History,
                label = "History",
                selectedIcon = Icons.Rounded.History,
                unselectedIcon = Icons.Outlined.History,
                testTag = "nav_tab_history",
            ),
            TopLevelTab(
                route = SlmRoute.Settings,
                label = "Settings",
                selectedIcon = Icons.Rounded.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_tab_settings",
            ),
        )

        val context = LocalContext.current
        val activity = context.findActivity()

        val isTopLevel = currentDestination?.let { dest ->
            dest.hasRoute<SlmRoute.Home>() ||
                dest.hasRoute<SlmRoute.History>() ||
                dest.hasRoute<SlmRoute.Settings>()
        } ?: false

        val isSplashOrOnboarding = currentDestination?.let { dest ->
            dest.hasRoute<SlmRoute.Splash>() ||
                dest.hasRoute<SlmRoute.OnboardingPermissions>()
        } ?: true

        fun navigateTopLevel(route: SlmRoute) {
            AdMobManager.maybeShowInterstitial(activity) {
                navController.navigate(route) {
                    popUpTo(navController.graph.findStartDestination().id) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }

        fun navigateSecondary(route: SlmRoute) {
            AdMobManager.maybeShowInterstitial(activity) {
                navController.navigate(route)
            }
        }

        FuturisticBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 720.dp
                val showBottomNav = isTopLevel && !useNavRail
                val showBottomBanner = BuildConfig.ENABLE_ADMOB && !isSplashOrOnboarding

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    bottomBar = {
                        if (showBottomBanner || showBottomNav) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                if (showBottomBanner) {
                                    AdMobBannerBar(applyNavBarPadding = !showBottomNav)
                                }
                                if (showBottomNav) {
                                    NavigationBar(
                                        containerColor = slmColors.glassFill,
                                    ) {
                                        tabs.forEach { tab ->
                                            val selected = currentDestination?.hasRoute(tab.route::class) == true
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTopLevel(tab.route) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag(tab.testTag),
                                            )
                                        }
                                    }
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
                        if (isTopLevel && useNavRail) {
                            NavigationRail(
                                containerColor = slmColors.glassFill,
                            ) {
                                tabs.forEach { tab ->
                                    val selected = currentDestination?.hasRoute(tab.route::class) == true
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag),
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f)) {
                            NavHost(
                                navController = navController,
                                startDestination = SlmRoute.Splash,
                            ) {
                                composable<SlmRoute.Splash> {
                                    SplashScreen(
                                        settingsLoaded = uiState.settingsLoaded,
                                        onboardingCompleted = settings.onboardingCompleted,
                                        onNavigateToOnboarding = {
                                            navController.navigate(SlmRoute.OnboardingPermissions) {
                                                popUpTo<SlmRoute.Splash> { inclusive = true }
                                            }
                                        },
                                        onNavigateToHome = {
                                            navController.navigate(SlmRoute.Home) {
                                                popUpTo<SlmRoute.Splash> { inclusive = true }
                                            }
                                        },
                                    )
                                }

                                composable<SlmRoute.OnboardingPermissions> {
                                    OnboardingPermissionsScreen(
                                        accessibilityEnabled = uiState.accessibilityEnabled,
                                        speechRecognitionAvailable = uiState.speechRecognitionAvailable,
                                        onRefreshStatus = viewModel::refreshSystemStatus,
                                        onCompleteOnboarding = {
                                            viewModel.completeOnboarding()
                                            navController.navigate(SlmRoute.Home) {
                                                popUpTo<SlmRoute.OnboardingPermissions> { inclusive = true }
                                            }
                                        },
                                    )
                                }

                                composable<SlmRoute.Home> {
                                    HomeScreen(
                                        uiState = uiState,
                                        settings = settings,
                                        rmsLevel = rmsLevel,
                                        partialTranscript = partialTranscript,
                                        isSpeaking = isSpeaking,
                                        launchSystemVoiceEvent = viewModel.launchSystemVoiceEvent,
                                        onSystemVoiceResults = viewModel::onSystemVoiceResults,
                                        onLaunchSystemVoiceDialog = viewModel::launchSystemVoiceDialog,
                                        onMicClick = viewModel::toggleVoiceListening,
                                        onStopSpeaking = viewModel::stopSpeaking,
                                        onTextChange = viewModel::onTextInputChange,
                                        onSubmitText = viewModel::submitTextCommand,
                                        onQuickCommand = viewModel::runQuickCommand,
                                        onToggleGender = {
                                            val next = if (settings.gender == AssistantGender.FEMALE) {
                                                AssistantGender.MALE
                                            } else {
                                                AssistantGender.FEMALE
                                            }
                                            viewModel.setGender(next)
                                        },
                                        onReplayEntry = viewModel::replayReply,
                                        onNavigateLanguage = {
                                            navigateSecondary(SlmRoute.Language)
                                        },
                                        onNavigateHistory = {
                                            navigateTopLevel(SlmRoute.History)
                                        },
                                        onNavigateSettings = {
                                            navigateTopLevel(SlmRoute.Settings)
                                        },
                                        onNavigatePermissions = {
                                            navigateSecondary(SlmRoute.Permissions)
                                        },
                                    )
                                }

                                composable<SlmRoute.History> {
                                    HistoryScreen(
                                        entries = history,
                                        onBack = { navController.popBackStack() },
                                        onReplayEntry = viewModel::replayReply,
                                        onRerunCommand = { cmd ->
                                            navigateTopLevel(SlmRoute.Home)
                                            viewModel.runQuickCommand(cmd)
                                        },
                                        onDeleteEntry = viewModel::deleteHistoryItem,
                                        onClearAll = viewModel::clearAllHistory,
                                    )
                                }

                                composable<SlmRoute.Settings> {
                                    SettingsScreen(
                                        settings = settings,
                                        apiKeyTestState = apiKeyTestState,
                                        onBack = { navController.popBackStack() },
                                        onSaveApiKey = viewModel::saveGeminiApiKey,
                                        onSelectGeminiModel = viewModel::setGeminiModel,
                                        onTestApiKey = viewModel::testGeminiApiKey,
                                        onGenderSelected = viewModel::setGender,
                                        onThemeSelected = viewModel::setThemeStyle,
                                        onSpeedChanged = viewModel::setSpeakingSpeed,
                                        onAutoSpeakChanged = viewModel::setAutoSpeak,
                                        onLocalFirstChanged = viewModel::setLocalCommandsFirst,
                                        onHapticChanged = viewModel::setHapticFeedback,
                                        onNavigateVoiceSelection = {
                                            navigateSecondary(SlmRoute.VoiceSelection)
                                        },
                                        onNavigateLanguage = {
                                            navigateSecondary(SlmRoute.Language)
                                        },
                                        onNavigatePermissions = {
                                            navigateSecondary(SlmRoute.Permissions)
                                        },
                                    )
                                }

                                composable<SlmRoute.VoiceSelection> {
                                    VoiceSelectionScreen(
                                        settings = settings,
                                        voices = voices,
                                        onBack = { navController.popBackStack() },
                                        onGenderSelected = viewModel::setGender,
                                        onVoiceSelected = viewModel::setSelectedVoice,
                                        onSpeedChanged = viewModel::setSpeakingSpeed,
                                        onPitchOffsetChanged = viewModel::setVoicePitchOffset,
                                        onPreviewVoice = viewModel::previewVoice,
                                        onRefreshVoices = viewModel::refreshTtsVoices,
                                    )
                                }

                                composable<SlmRoute.Language> {
                                    LanguageScreen(
                                        selectedLanguage = settings.language,
                                        onBack = { navController.popBackStack() },
                                        onLanguageSelected = viewModel::setLanguage,
                                    )
                                }

                                composable<SlmRoute.Permissions> {
                                    PermissionsScreen(
                                        installedAppsCount = uiState.installedAppsCount,
                                        speechRecognitionAvailable = uiState.speechRecognitionAvailable,
                                        accessibilityEnabled = uiState.accessibilityEnabled,
                                        onBack = { navController.popBackStack() },
                                        onRefreshDiagnostics = viewModel::refreshSystemStatus,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
