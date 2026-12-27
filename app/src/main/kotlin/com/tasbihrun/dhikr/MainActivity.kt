package com.tasbihrun.dhikr

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.AppThemeMode
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.engine.FilamentSceneController
import com.tasbihrun.dhikr.engine.FilamentSceneMode
import com.tasbihrun.dhikr.engine.FilamentViewport
import com.tasbihrun.dhikr.ui.components.GuidedFirstRunCoach
import com.tasbihrun.dhikr.ui.components.HadithInfoDialog
import com.tasbihrun.dhikr.ui.components.MonthlySupportDialog
import com.tasbihrun.dhikr.ui.components.OnboardingOverlay
import com.tasbihrun.dhikr.ui.components.PrivacyPolicyDialog
import com.tasbihrun.dhikr.ui.components.SingleBeadTasbihWidget
import com.tasbihrun.dhikr.ui.components.TopRunHud
import com.tasbihrun.dhikr.ui.components.openBuyMeACoffee
import com.tasbihrun.dhikr.ui.components.openOnlinePrivacyPolicy
import com.tasbihrun.dhikr.ui.screens.CompletionReflectionScreen
import com.tasbihrun.dhikr.ui.screens.HomeHubScreen
import com.tasbihrun.dhikr.ui.screens.ProgressStreaksScreen
import com.tasbihrun.dhikr.ui.screens.SanctuaryHudOverlay
import com.tasbihrun.dhikr.ui.screens.SettingsScreen
import com.tasbihrun.dhikr.ui.theme.TasbihRunTheme
import com.tasbihrun.dhikr.ui.theme.TasbihTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TasbihViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        handleDebugLaunchIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsState()
            TasbihRunTheme(themeMode = settings.themeMode) {
                TasbihRunRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDebugLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onActivityResumed()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onActivityPaused()
    }

    private fun handleDebugLaunchIntent(intent: Intent?) {
        if (!BuildConfig.DEBUG || intent == null) return
        val startDest = intent.getStringExtra("debug_dest")
        val startModeId = intent.getStringExtra("debug_run_mode")
        val advanceCount = intent.getIntExtra("debug_advance_count", 0)
        val openOnboarding = intent.getBooleanExtra("debug_onboarding", false)
        val onboardingStepExtra = intent.getIntExtra("debug_onboarding_step", -1)
        val openHadith = intent.getBooleanExtra("debug_hadith", false)
        val openSupportPopup = intent.getBooleanExtra("debug_support_popup", false)
        val openPrivacy = intent.getBooleanExtra("debug_privacy", false)
        val startGuidedTour = intent.getBooleanExtra("debug_guided_tour", false)
        val forceTheme = intent.getStringExtra("debug_theme")

        if (!forceTheme.isNullOrBlank()) {
            runCatching { AppThemeMode.valueOf(forceTheme) }.getOrNull()?.let { tm ->
                viewModel.updateSettings { it.copy(themeMode = tm) }
            }
        }

        if (startGuidedTour) {
            viewModel.startGuidedFirstRun()
            return
        }
        if (!startModeId.isNullOrBlank()) {
            val mode = RunMode.fromId(startModeId)
            viewModel.startRun(mode, debugAdvanceCount = advanceCount)
        } else if (!startDest.isNullOrBlank()) {
            runCatching { AppDestination.valueOf(startDest) }.getOrNull()?.let { dest ->
                viewModel.navigateTo(dest)
            }
        }
        if (openOnboarding) {
            viewModel.replayOnboarding()
            if (onboardingStepExtra in 0..3) {
                viewModel.setOnboardingStep(onboardingStepExtra)
            }
        }
        if (openHadith) {
            viewModel.openHadithDialog()
        }
        if (openSupportPopup) {
            viewModel.showSupportDialogNow()
        }
        if (openPrivacy) {
            viewModel.openPrivacyPolicyDialog()
        }
    }
}

@Composable
private fun TasbihRunRoot(viewModel: TasbihViewModel) {
    val context = LocalContext.current
    val themeColors = TasbihTheme.colors
    val settings by viewModel.settings.collectAsState()
    val progress by viewModel.progressSummary.collectAsState()
    val plantedItems by viewModel.plantedSanctuaryItems.collectAsState()
    val destination by viewModel.destination.collectAsState()
    val showOnboarding by viewModel.showOnboarding.collectAsState()
    val onboardingStep by viewModel.onboardingStep.collectAsState()
    val oasisGrowTrigger by viewModel.oasisGrowSlotTrigger.collectAsState()
    val isGuidedTourActive by viewModel.isGuidedTourActive.collectAsState()
    val hasSwipedLaneInTour by viewModel.hasSwipedLaneInTour.collectAsState()
    val showMonthlySupportDialog by viewModel.showMonthlySupportDialog.collectAsState()
    val showPrivacyPolicyDialog by viewModel.showPrivacyPolicyDialog.collectAsState()
    val hadithDialogPhrase by viewModel.hadithDialogPhrase.collectAsState()
    val activeRun by viewModel.activeRunSnapshot.collectAsState()
    val flowStreak by viewModel.flowStreak.collectAsState()
    val noorOrbsCollected by viewModel.noorOrbsCollected.collectAsState()
    val medallionHitCounter by viewModel.medallionHitCounter.collectAsState()
    val completionSummary by viewModel.completionSummary.collectAsState()
    val leapTrigger by viewModel.leapTriggerCounter.collectAsState()
    val latestFlickSpeed by viewModel.latestFlickSpeedFactor.collectAsState()

    val hostView = LocalView.current
    val useDarkStatusIcons = !themeColors.isDark && !showOnboarding &&
        (destination == AppDestination.PROGRESS_STREAKS || destination == AppDestination.SETTINGS)
    val useDarkNavIcons = !themeColors.isDark && destination != AppDestination.ACTIVE_RUN
    SideEffect {
        val window = (hostView.context as? Activity)?.window ?: return@SideEffect
        val insetsController = WindowCompat.getInsetsController(window, hostView)
        insetsController.isAppearanceLightStatusBars = useDarkStatusIcons
        insetsController.isAppearanceLightNavigationBars = useDarkNavIcons
    }

    var showHomeConfirm by remember { mutableStateOf(false) }

    val filamentController = remember {
        FilamentSceneController(
            context = context,
            onMedallionCollectedCallback = { viewModel.onMedallionCollectedVisualBurst() },
            onNoorOrbCollectedCallback = { viewModel.onNoorOrbCollected() }
        )
    }

    DisposableEffect(filamentController) {
        onDispose {
            filamentController.destroy()
        }
    }

    LaunchedEffect(leapTrigger) {
        if (leapTrigger > 0L) {
            filamentController.triggerBeadLeap(latestFlickSpeed)
        }
    }

    LaunchedEffect(oasisGrowTrigger) {
        val (slotIdx, ts) = oasisGrowTrigger
        if (slotIdx >= 0 && ts > 0L) {
            filamentController.triggerOasisSlotGrowAnimation(slotIdx)
        }
    }

    LaunchedEffect(destination) {
        if (destination != AppDestination.ACTIVE_RUN) {
            showHomeConfirm = false
        }
    }

    BackHandler(
        enabled = showPrivacyPolicyDialog ||
            showMonthlySupportDialog ||
            hadithDialogPhrase != null ||
            showHomeConfirm ||
            destination == AppDestination.ACTIVE_RUN
    ) {
        when {
            showPrivacyPolicyDialog -> viewModel.closePrivacyPolicyDialog()
            showMonthlySupportDialog -> viewModel.dismissMonthlySupportDialog()
            hadithDialogPhrase != null -> viewModel.closeHadithDialog()
            showHomeConfirm -> {
                showHomeConfirm = false
                viewModel.resumeRun()
            }
            destination == AppDestination.ACTIVE_RUN -> {
                val snap = activeRun
                if (snap != null && snap.isPaused) {
                    if (snap.totalCount == 0) {
                        viewModel.returnHomeFromRun(saveProgress = false)
                    } else {
                        showHomeConfirm = true
                    }
                } else {
                    viewModel.pauseRun()
                }
            }
        }
    }

    val sceneMode = when {
        showOnboarding -> FilamentSceneMode.ONBOARDING_STAGE
        destination == AppDestination.ACTIVE_RUN -> FilamentSceneMode.ACTIVE_RUN
        destination == AppDestination.PERSONAL_SANCTUARY -> FilamentSceneMode.PERSONAL_SANCTUARY
        else -> FilamentSceneMode.COURTYARD_PREVIEW
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Persistent Edge-to-Edge Google Filament PBR 3D Viewport
        FilamentViewport(
            controller = filamentController,
            sceneMode = sceneMode,
            onboardingStep = onboardingStep,
            worldProgress = activeRun?.worldProgress ?: 0.06f,
            totalTarget = activeRun?.totalTarget,
            currentDhikr = activeRun?.currentDhikr ?: DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
            mistFactor = activeRun?.mistFactor ?: 0f,
            sproutedCount = activeRun?.sproutedCount ?: 0,
            isRunPaused = activeRun?.isPaused ?: false,
            travelerSilhouette = settings.travelerSilhouette,
            robePalette = settings.robePalette,
            preferredEnvironment = settings.preferredEnvironment,
            weatherMood = settings.weatherMood,
            uiAndCardScale = settings.uiAndCardScale,
            isDarkTheme = themeColors.isDark,
            medallionScript = settings.medallionScript,
            showEnglishMeaning = settings.showEnglishMeaning,
            sanctuaryAtmosphere = settings.sanctuaryAtmosphere,
            plantedSanctuaryItems = plantedItems
        )

        // Screen-Specific Compose UI Layer
        when (destination) {
            AppDestination.HOME_HUB -> {
                if (!showOnboarding) {
                    HomeHubScreen(
                        progress = progress,
                        settings = settings,
                        onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                        onStartRun = { mode -> viewModel.startRun(mode) },
                        onStartGuidedTourRun = { viewModel.startGuidedFirstRun() },
                        onSelectEndlessDhikr = { phrase -> viewModel.setEndlessChosenDhikr(phrase) },
                        onOpenHadith = { phrase -> viewModel.openHadithDialog(phrase) },
                        onReplayOnboarding = { viewModel.replayOnboarding() },
                        onSupportClick = { openBuyMeACoffee(context) },
                        onNavigate = { dest -> viewModel.navigateTo(dest) }
                    )
                }
            }

            AppDestination.ACTIVE_RUN -> {
                val snap = activeRun
                if (snap != null) {
                    val overlaysClear = !snap.isPaused && !snap.isCompleted && !showHomeConfirm && hadithDialogPhrase == null

                    if (overlaysClear) {
                        var accumDragX by remember { mutableFloatStateOf(0f) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectHorizontalDragGestures(
                                        onDragStart = { accumDragX = 0f },
                                        onHorizontalDrag = { _, dragAmount ->
                                            accumDragX += dragAmount
                                            if (accumDragX > 64f) {
                                                filamentController.shiftLane(1)
                                                viewModel.onLaneSwipedInRun()
                                                accumDragX = 0f
                                            } else if (accumDragX < -64f) {
                                                filamentController.shiftLane(-1)
                                                viewModel.onLaneSwipedInRun()
                                                accumDragX = 0f
                                            }
                                        },
                                        onDragEnd = { accumDragX = 0f }
                                    )
                                }
                        )
                    }

                    TopRunHud(
                        snapshot = snap,
                        medallionScript = settings.medallionScript,
                        showEnglishMeaning = settings.showEnglishMeaning,
                        uiScale = settings.uiAndCardScale,
                        flowStreak = flowStreak,
                        noorOrbsCollected = noorOrbsCollected,
                        medallionHitPulseId = medallionHitCounter,
                        isGuidedTourActive = isGuidedTourActive,
                        showHomeConfirm = showHomeConfirm,
                        onHomeClick = {
                            if (snap.totalCount == 0) {
                                viewModel.returnHomeFromRun(saveProgress = false)
                            } else {
                                if (!snap.isPaused) viewModel.pauseRun()
                                showHomeConfirm = true
                            }
                        },
                        onDismissHomeConfirm = {
                            showHomeConfirm = false
                            viewModel.resumeRun()
                        },
                        onConfirmGoHome = { save ->
                            showHomeConfirm = false
                            viewModel.returnHomeFromRun(saveProgress = save)
                        },
                        onOpenHadithClick = { viewModel.openHadithDialog(snap.currentDhikr) },
                        onPauseClick = { viewModel.pauseRun() },
                        onResumeClick = { viewModel.resumeRun() },
                        onRestartClick = {
                            filamentController.resetRunnerTrack()
                            viewModel.restartRun()
                        },
                        onEndAndReflectClick = { viewModel.endAndReflectRun() }
                    )

                    if (overlaysClear && isGuidedTourActive) {
                        GuidedFirstRunCoach(
                            active = true,
                            beadCount = snap.totalCount,
                            hasSwipedLane = hasSwipedLaneInTour,
                            beadPosition = settings.beadPosition,
                            beadHorizontalBias = settings.beadHorizontalBias,
                            beadVerticalOffset = settings.beadVerticalOffset,
                            onTourComplete = { viewModel.completeGuidedTour() }
                        )
                    }

                    if (overlaysClear) {
                        SingleBeadTasbihWidget(
                            beadPosition = settings.beadPosition,
                            beadHorizontalBias = settings.beadHorizontalBias,
                            beadVerticalOffset = settings.beadVerticalOffset,
                            beadMaterial = settings.beadMaterial,
                            tapToAdvanceEnabled = settings.tapToAdvanceEnabled,
                            canAdvanceNow = { viewModel.canAdvanceBeadNow() },
                            cooldownFractionRemaining = { viewModel.cooldownFractionRemaining() },
                            onDragMotion = { frac, vel ->
                                viewModel.onBeadDragTick(frac)
                                filamentController.onBeadDragMotion(frac, vel)
                            },
                            onBeadAdvanced = { speedFactor ->
                                viewModel.onBeadAdvanced(speedFactor)
                            }
                        )
                    }
                }
            }

            AppDestination.COMPLETION_REFLECTION -> {
                val summary = completionSummary
                if (summary != null) {
                    CompletionReflectionScreen(
                        summary = summary,
                        onVisitSanctuary = { viewModel.navigateTo(AppDestination.PERSONAL_SANCTUARY) },
                        onRunAgain = { viewModel.startRun(summary.mode) },
                        onSupportClick = { openBuyMeACoffee(context) },
                        onReturnHome = { viewModel.navigateTo(AppDestination.HOME_HUB) }
                    )
                }
            }

            AppDestination.PERSONAL_SANCTUARY -> {
                SanctuaryHudOverlay(
                    plantedItems = plantedItems,
                    completedRunsCount = progress.todayCompletedRuns + (progress.lifetimeTotalAdhkar / 33),
                    atmosphere = settings.sanctuaryAtmosphere,
                    onSelectAtmosphere = { atm -> viewModel.setSanctuaryAtmosphere(atm) },
                    onPlantAtSlot = { slotIdx, type -> viewModel.plantOrReplaceOasisSlot(slotIdx, type) },
                    onClearSlot = { slotIdx -> viewModel.clearOasisSlot(slotIdx) },
                    onStartPlantGardenRun = { mode -> viewModel.startRun(mode) },
                    onOpenHadith = { viewModel.openHadithDialog() },
                    onNavigate = { dest -> viewModel.navigateTo(dest) }
                )
            }

            AppDestination.PROGRESS_STREAKS -> {
                ProgressStreaksScreen(
                    summary = progress,
                    onNavigate = { dest -> viewModel.navigateTo(dest) }
                )
            }

            AppDestination.SETTINGS -> {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                    onPreviewBeadMaterial = { mat -> viewModel.previewBeadMaterial(mat) },
                    onStartGuidedTour = { viewModel.startGuidedFirstRun() },
                    onReplayGuide = { viewModel.replayOnboarding() },
                    onOpenHadith = { viewModel.openHadithDialog() },
                    onOpenSupport = { openBuyMeACoffee(context) },
                    onOpenPrivacyPolicy = { viewModel.openPrivacyPolicyDialog() },
                    onOpenOnlinePrivacyPolicy = { openOnlinePrivacyPolicy(context) },
                    onNavigate = { dest -> viewModel.navigateTo(dest) }
                )
            }
        }

        // Live 3D Engine-Driven 4-Step Interactive Onboarding
        if (showOnboarding) {
            OnboardingOverlay(
                step = onboardingStep,
                onStepChange = { next -> viewModel.setOnboardingStep(next) },
                currentSettings = settings,
                onLiveUpdateSettings = { transform -> viewModel.updateSettings(transform) },
                onPreviewBeadMaterial = { mat -> viewModel.previewBeadMaterial(mat) },
                onDemoFlickBead = { speed ->
                    viewModel.previewBeadMaterial(settings.beadMaterial)
                    filamentController.triggerBeadLeap(speed)
                },
                onDemoSwipeLane = { dir ->
                    filamentController.shiftLane(dir)
                },
                onStartGuidedFirstRun = { viewModel.startGuidedFirstRun() },
                onExploreCourtyard = { viewModel.dismissOnboarding() }
            )
        }

        // Classy Monthly Support & Humble Dua Dialog
        if (showMonthlySupportDialog && !showOnboarding) {
            MonthlySupportDialog(
                onSupportClick = {
                    viewModel.dismissMonthlySupportDialog()
                    openBuyMeACoffee(context)
                },
                onDismiss = { viewModel.dismissMonthlySupportDialog() }
            )
        }

        // Offline In-App Privacy Policy Dialog
        if (showPrivacyPolicyDialog) {
            PrivacyPolicyDialog(
                onOpenOnlineClick = { openOnlinePrivacyPolicy(context) },
                onDismiss = { viewModel.closePrivacyPolicyDialog() }
            )
        }

        // Authentic Hadith & Meaning Popup
        hadithDialogPhrase?.let { phrase ->
            HadithInfoDialog(
                initialPhrase = phrase,
                onDismiss = { viewModel.closeHadithDialog() }
            )
        }
    }
}
