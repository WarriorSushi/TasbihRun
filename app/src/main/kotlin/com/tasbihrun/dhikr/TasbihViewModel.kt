package com.tasbihrun.dhikr

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tasbihrun.dhikr.audio.HalalAudioHapticsEngine
import com.tasbihrun.dhikr.data.TasbihRepository
import com.tasbihrun.dhikr.data.UserSettingsRepository
import com.tasbihrun.dhikr.domain.ActiveRunSnapshot
import com.tasbihrun.dhikr.domain.AppDestination
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.ConstructedOasisTile
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.OasisGridCell
import com.tasbihrun.dhikr.domain.OasisGroundType
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunCompletionSummary
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.domain.SunnahRunStateMachine
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.domain.WorldZone
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TasbihViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val THIRTY_DAYS_MILLIS = 30L * 24L * 60L * 60L * 1000L
    }

    private val settingsRepository = UserSettingsRepository(application)
    private val tasbihRepository = TasbihRepository(application)
    val audioHaptics = HalalAudioHapticsEngine(application)

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = UserSettings()
    )

    val progressSummary: StateFlow<DailyProgressSummary> = tasbihRepository.dailyProgressSummary.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = DailyProgressSummary(
            currentStreakDays = 0,
            longestStreakDays = 0,
            todayAdhkarCount = 0,
            todayCompletedRuns = 0,
            lifetimeTotalAdhkar = 0,
            lifetimeByPhrase = emptyMap(),
            activeEpochDaysLast30 = emptySet(),
            plantedItemsCount = 0
        )
    )

    val plantedSanctuaryItems: StateFlow<List<PlantedSanctuaryItem>> =
        tasbihRepository.plantedSanctuaryItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    val constructedOasisTiles: StateFlow<List<ConstructedOasisTile>> =
        tasbihRepository.constructedOasisTiles.stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    private val _debugSeedOverride = MutableStateFlow<Int?>(null)
    val debugSeedOverride: StateFlow<Int?> = _debugSeedOverride.asStateFlow()

    private val _destination = MutableStateFlow(AppDestination.HOME_HUB)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    // Visual-first 4-step Live 3D Onboarding overlay
    private val _showOnboarding = MutableStateFlow(false)
    val showOnboarding: StateFlow<Boolean> = _showOnboarding.asStateFlow()
    private val _onboardingStep = MutableStateFlow(0)
    val onboardingStep: StateFlow<Int> = _onboardingStep.asStateFlow()
    private var onboardingCheckedFromStore = false

    // Trigger emitted when a user builds a tile or plants a tree on an Oasis cell so Filament plays a live 3D sprout animation!
    private val _oasisGrowCellTrigger = MutableStateFlow<Pair<OasisGridCell?, Long>>(null to 0L)
    val oasisGrowCellTrigger: StateFlow<Pair<OasisGridCell?, Long>> = _oasisGrowCellTrigger.asStateFlow()

    // Interactive 3-beat in-game Guided First Run Coach
    private val _isGuidedTourActive = MutableStateFlow(false)
    val isGuidedTourActive: StateFlow<Boolean> = _isGuidedTourActive.asStateFlow()

    private val _hasSwipedLaneInTour = MutableStateFlow(false)
    val hasSwipedLaneInTour: StateFlow<Boolean> = _hasSwipedLaneInTour.asStateFlow()

    // Classy once-every-30-days support dialog & offline Privacy Policy dialog
    private val _showMonthlySupportDialog = MutableStateFlow(false)
    val showMonthlySupportDialog: StateFlow<Boolean> = _showMonthlySupportDialog.asStateFlow()

    private val _showPrivacyPolicyDialog = MutableStateFlow(false)
    val showPrivacyPolicyDialog: StateFlow<Boolean> = _showPrivacyPolicyDialog.asStateFlow()

    // Authentic Hadith & Meaning modal overlay anywhere in the app
    private val _hadithDialogPhrase = MutableStateFlow<DhikrPhrase?>(null)
    val hadithDialogPhrase: StateFlow<DhikrPhrase?> = _hadithDialogPhrase.asStateFlow()
    private var wasPausedBeforeHadith = false

    // Flow streak, bonus Noor orbs, and exact circular medallion hit pulse counter
    private val _flowStreak = MutableStateFlow(0)
    val flowStreak: StateFlow<Int> = _flowStreak.asStateFlow()

    private val _noorOrbsCollected = MutableStateFlow(0)
    val noorOrbsCollected: StateFlow<Int> = _noorOrbsCollected.asStateFlow()

    private val _medallionHitCounter = MutableStateFlow(0L)
    val medallionHitCounter: StateFlow<Long> = _medallionHitCounter.asStateFlow()

    private val _activeRunSnapshot = MutableStateFlow<ActiveRunSnapshot?>(null)
    val activeRunSnapshot: StateFlow<ActiveRunSnapshot?> = _activeRunSnapshot.asStateFlow()

    private val _completionSummary = MutableStateFlow<RunCompletionSummary?>(null)
    val completionSummary: StateFlow<RunCompletionSummary?> = _completionSummary.asStateFlow()

    // Incremented every time a bead successfully advances so the 3D engine triggers a speed-matched run & leap
    private val _leapTriggerCounter = MutableStateFlow(0L)
    val leapTriggerCounter: StateFlow<Long> = _leapTriggerCounter.asStateFlow()

    private val _latestFlickSpeedFactor = MutableStateFlow(0.55f)
    val latestFlickSpeedFactor: StateFlow<Float> = _latestFlickSpeedFactor.asStateFlow()

    private var stateMachine: SunnahRunStateMachine? = null
    private var timerJob: Job? = null
    private var pendingMilestoneForCollect: Boolean = false

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { s ->
                val now = System.currentTimeMillis()
                if (s.firstLaunchEpochMillis == 0L) {
                    settingsRepository.updateSettings {
                        if (it.firstLaunchEpochMillis == 0L) it.copy(firstLaunchEpochMillis = now) else it
                    }
                }
                if (!onboardingCheckedFromStore) {
                    onboardingCheckedFromStore = true
                    if (!s.hasCompletedOnboarding && _destination.value == AppDestination.HOME_HUB) {
                        _showOnboarding.value = true
                    } else if (_destination.value == AppDestination.HOME_HUB) {
                        maybeShowMonthlySupportPopup(s, now)
                    }
                }
                audioHaptics.updateSettings(
                    sfxVolume = s.sfxVolume,
                    ambienceVolume = s.ambienceVolume,
                    hapticsEnabled = s.hapticsEnabled
                )
                stateMachine?.setRecitationPace(s.recitationPace)
                stateMachine?.setEndlessChosenDhikr(s.endlessChosenDhikr)
            }
        }
    }

    private fun maybeShowMonthlySupportPopup(s: UserSettings, nowMillis: Long = System.currentTimeMillis()) {
        if (_showOnboarding.value || _destination.value != AppDestination.HOME_HUB) return
        val baseline = if (s.lastSupportPromptEpochMillis > 0L) {
            s.lastSupportPromptEpochMillis
        } else {
            s.firstLaunchEpochMillis
        }
        if (baseline > 0L && (nowMillis - baseline) >= THIRTY_DAYS_MILLIS) {
            _showMonthlySupportDialog.value = true
        }
    }

    fun dismissMonthlySupportDialog() {
        _showMonthlySupportDialog.value = false
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(lastSupportPromptEpochMillis = now) }
        }
    }

    fun showSupportDialogNow() {
        _showMonthlySupportDialog.value = true
    }

    fun openPrivacyPolicyDialog() {
        _showPrivacyPolicyDialog.value = true
    }

    fun closePrivacyPolicyDialog() {
        _showPrivacyPolicyDialog.value = false
    }

    fun replayOnboarding() {
        _onboardingStep.value = 0
        _showOnboarding.value = true
    }

    fun setOnboardingStep(step: Int) {
        _onboardingStep.value = step.coerceIn(0, 3)
    }

    fun setDebugSeedOverride(seeds: Int?) {
        _debugSeedOverride.value = seeds
    }

    fun buildOasisGroundAtCell(cell: OasisGridCell, groundType: OasisGroundType) {
        if (cell.isStarterCourtyard) return
        viewModelScope.launch {
            tasbihRepository.buildOrReplaceOasisGround(cell, groundType)
            audioHaptics.onMedallionCollected(isMilestone = false)
            _oasisGrowCellTrigger.value = cell to System.currentTimeMillis()
        }
    }

    fun removeOasisGroundAtCell(cell: OasisGridCell) {
        if (cell.isStarterCourtyard) return
        viewModelScope.launch {
            tasbihRepository.removeOasisGroundAndProp(cell)
        }
    }

    fun plantOrReplaceOasisCell(cell: OasisGridCell, itemType: SanctuaryItemType) {
        if (cell.isWaterChannelInStarter || cell.isCentralPavilion) return
        viewModelScope.launch {
            tasbihRepository.plantOrReplaceAtOasisCell(cell, itemType)
            audioHaptics.onMedallionCollected(isMilestone = true)
            _oasisGrowCellTrigger.value = cell to System.currentTimeMillis()
        }
    }

    fun clearOasisPropAtCell(cell: OasisGridCell) {
        viewModelScope.launch {
            tasbihRepository.clearOasisPropAtCell(cell)
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch {
            settingsRepository.setHasCompletedOnboarding(true)
        }
        _showOnboarding.value = false
    }

    /**
     * Completes onboarding and launches straight into an interactive Guided First Run!
     */
    fun startGuidedFirstRun(mode: RunMode = RunMode.PLANT_GARDEN_33) {
        viewModelScope.launch {
            settingsRepository.updateSettings {
                it.copy(hasCompletedOnboarding = true)
            }
        }
        _showOnboarding.value = false
        startRun(mode = mode, forceGuidedTour = true)
    }

    fun onLaneSwipedInRun() {
        if (_isGuidedTourActive.value) {
            _hasSwipedLaneInTour.value = true
        }
    }

    fun completeGuidedTour() {
        _isGuidedTourActive.value = false
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(hasCompletedGuidedTour = true) }
        }
    }

    fun openHadithDialog(phrase: DhikrPhrase? = null) {
        val targetPhrase = phrase
            ?: _activeRunSnapshot.value?.currentDhikr
            ?: settings.value.endlessChosenDhikr
        if (_destination.value == AppDestination.ACTIVE_RUN) {
            wasPausedBeforeHadith = _activeRunSnapshot.value?.isPaused ?: false
            if (!wasPausedBeforeHadith) {
                pauseRun()
            }
        }
        _hadithDialogPhrase.value = targetPhrase
    }

    fun closeHadithDialog() {
        _hadithDialogPhrase.value = null
        if (_destination.value == AppDestination.ACTIVE_RUN && !wasPausedBeforeHadith) {
            resumeRun()
        }
    }

    fun setTravelerSilhouette(silhouette: TravelerSilhouette) {
        viewModelScope.launch {
            settingsRepository.setTravelerSilhouette(silhouette)
        }
    }

    fun setRobePalette(palette: RobePalette) {
        viewModelScope.launch {
            settingsRepository.setRobePalette(palette)
        }
    }

    fun setSanctuaryAtmosphere(atmosphere: SanctuaryAtmosphere) {
        viewModelScope.launch {
            settingsRepository.updateSettings { it.copy(sanctuaryAtmosphere = atmosphere) }
        }
    }

    fun navigateTo(dest: AppDestination) {
        _showOnboarding.value = false
        _hadithDialogPhrase.value = null
        if (dest != AppDestination.ACTIVE_RUN) {
            stopTimer()
            _isGuidedTourActive.value = false
            if (dest == AppDestination.PERSONAL_SANCTUARY) {
                audioHaptics.setAmbienceZone(WorldZone.ZONE_4_DAWN_OASIS, active = true)
            } else {
                audioHaptics.setAmbienceZone(WorldZone.ZONE_1_TWILIGHT_COURTYARD, active = false)
            }
        }
        _destination.value = dest
        if (dest == AppDestination.HOME_HUB) {
            maybeShowMonthlySupportPopup(settings.value)
        }
    }

    fun startRun(mode: RunMode, debugAdvanceCount: Int = 0, forceGuidedTour: Boolean = false) {
        _showOnboarding.value = false
        _hadithDialogPhrase.value = null
        val currentSettings = settings.value
        val seed = progressSummary.value.plantedItemsCount + progressSummary.value.todayCompletedRuns
        val now = System.currentTimeMillis()
        val machine = SunnahRunStateMachine(
            mode = mode,
            recitationPace = currentSettings.recitationPace,
            endlessChosenDhikr = currentSettings.endlessChosenDhikr,
            startTimeMillis = now,
            sanctuaryGiftSeed = seed
        )
        if (BuildConfig.DEBUG && debugAdvanceCount > 0) {
            var fakeT = now - (debugAdvanceCount.toLong() + 2L) * 2000L
            for (i in 0 until debugAdvanceCount) {
                fakeT += 2000L
                machine.advanceBead(fakeT)
            }
        }
        stateMachine = machine
        _flowStreak.value = debugAdvanceCount
        _noorOrbsCollected.value = 0
        _leapTriggerCounter.value = 0L
        _hasSwipedLaneInTour.value = false
        _isGuidedTourActive.value = (forceGuidedTour || !currentSettings.hasCompletedGuidedTour) && debugAdvanceCount == 0
        _activeRunSnapshot.value = machine.snapshot(now)
        _completionSummary.value = null
        _destination.value = AppDestination.ACTIVE_RUN

        audioHaptics.setAmbienceZone(machine.snapshot(now).currentZone, active = true)
        startTimer()
    }

    fun canAdvanceBeadNow(): Boolean {
        val machine = stateMachine ?: return false
        return machine.canAdvance(System.currentTimeMillis())
    }

    fun cooldownFractionRemaining(): Float {
        val machine = stateMachine ?: return 0f
        return machine.cooldownRemainingFraction(System.currentTimeMillis())
    }

    fun onBeadDragTick(fraction: Float) {
        audioHaptics.onBeadDragTick(fraction)
    }

    fun onBeadAdvanced(flickSpeedFactor: Float = 0.55f): Boolean {
        val machine = stateMachine ?: return false
        val now = System.currentTimeMillis()
        val result = machine.advanceBead(now)
        if (!result.advanced) return false

        _activeRunSnapshot.value = result.snapshot
        _flowStreak.value = _flowStreak.value + 1
        pendingMilestoneForCollect = result.isMilestone

        audioHaptics.onBeadAdvanced(settings.value.beadMaterial)
        audioHaptics.onRunnerLeap()
        if (result.zoneChanged) {
            audioHaptics.setAmbienceZone(result.snapshot.currentZone, active = true)
        }
        _latestFlickSpeedFactor.value = flickSpeedFactor.coerceIn(0.08f, 1.0f)
        _leapTriggerCounter.value = _leapTriggerCounter.value + 1L

        if (result.justCompleted && result.completionSummary != null) {
            if (_isGuidedTourActive.value) {
                completeGuidedTour()
            }
            finishRunAndPersist(result.completionSummary, delayForFinalLeapMs = 860L)
        }
        return true
    }

    fun onNoorOrbCollected() {
        _noorOrbsCollected.value = _noorOrbsCollected.value + 1
        audioHaptics.onMedallionCollected(isMilestone = false)
    }

    fun onMedallionCollectedVisualBurst() {
        _medallionHitCounter.value = _medallionHitCounter.value + 1L
        audioHaptics.onMedallionCollected(isMilestone = pendingMilestoneForCollect)
        pendingMilestoneForCollect = false
    }

    fun pauseRun() {
        val machine = stateMachine ?: return
        _activeRunSnapshot.value = machine.pause(System.currentTimeMillis())
        audioHaptics.pauseAll()
    }

    fun resumeRun() {
        val machine = stateMachine ?: return
        val snap = machine.resume(System.currentTimeMillis())
        _activeRunSnapshot.value = snap
        audioHaptics.setAmbienceZone(snap.currentZone, active = true)
    }

    fun restartRun() {
        val machine = stateMachine ?: return
        val snap = machine.restart(System.currentTimeMillis())
        _flowStreak.value = 0
        _noorOrbsCollected.value = 0
        _leapTriggerCounter.value = 0L
        _activeRunSnapshot.value = snap
        audioHaptics.setAmbienceZone(snap.currentZone, active = true)
    }

    fun endAndReflectRun() {
        val machine = stateMachine ?: return
        val summary = machine.endAndReflect(System.currentTimeMillis())
        finishRunAndPersist(summary, delayForFinalLeapMs = 0L)
    }

    fun returnHomeFromRun(saveProgress: Boolean) {
        val machine = stateMachine
        stopTimer()
        _isGuidedTourActive.value = false
        _hadithDialogPhrase.value = null
        wasPausedBeforeHadith = false
        if (saveProgress && machine != null) {
            val summary = machine.endAndReflect(System.currentTimeMillis())
            viewModelScope.launch {
                if (summary.totalAdhkar > 0) {
                    tasbihRepository.recordCompletedRun(summary)
                }
                stateMachine = null
                _activeRunSnapshot.value = null
                _completionSummary.value = null
                audioHaptics.setAmbienceZone(WorldZone.ZONE_1_TWILIGHT_COURTYARD, active = false)
                _destination.value = AppDestination.HOME_HUB
                maybeShowMonthlySupportPopup(settings.value)
            }
        } else {
            stateMachine = null
            _activeRunSnapshot.value = null
            _completionSummary.value = null
            audioHaptics.setAmbienceZone(WorldZone.ZONE_1_TWILIGHT_COURTYARD, active = false)
            _destination.value = AppDestination.HOME_HUB
            maybeShowMonthlySupportPopup(settings.value)
        }
    }

    private fun finishRunAndPersist(summary: RunCompletionSummary, delayForFinalLeapMs: Long) {
        stopTimer()
        viewModelScope.launch {
            if (delayForFinalLeapMs > 0L) {
                delay(delayForFinalLeapMs)
            }
            val planted = tasbihRepository.recordCompletedRun(summary)
            val persistedSummary = summary.copy(newlyPlantedItem = planted)
            _completionSummary.value = persistedSummary
            audioHaptics.setAmbienceZone(WorldZone.ZONE_4_DAWN_OASIS, active = false)
            _destination.value = AppDestination.COMPLETION_REFLECTION
        }
    }

    fun updateSettings(transform: (UserSettings) -> UserSettings) {
        viewModelScope.launch {
            settingsRepository.updateSettings(transform)
        }
    }

    fun setEndlessChosenDhikr(phrase: DhikrPhrase) {
        viewModelScope.launch {
            settingsRepository.setEndlessChosenDhikr(phrase)
        }
    }

    fun previewBeadMaterial(material: BeadMaterial) {
        audioHaptics.onBeadAdvanced(material)
    }

    fun onActivityPaused() {
        audioHaptics.pauseAll()
    }

    fun onActivityResumed() {
        audioHaptics.resumeAmbienceIfActive()
    }

    private fun startTimer() {
        stopTimer()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val machine = stateMachine ?: break
                val snap = machine.tick(System.currentTimeMillis())
                _activeRunSnapshot.value = snap
                if (snap.isCompleted) break
            }
        }
    }

    private fun stopTimer() {
        timerJob?.cancel()
        timerJob = null
    }

    override fun onCleared() {
        super.onCleared()
        stopTimer()
        audioHaptics.release()
    }
}
