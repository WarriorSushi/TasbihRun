package com.tasbihrun.dhikr.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class BeadAdvanceResult(
    val advanced: Boolean,
    val recitedPhrase: DhikrPhrase?,
    val isMilestone: Boolean,
    val stageChanged: Boolean,
    val zoneChanged: Boolean,
    val newlySprouted: Boolean,
    val justCompleted: Boolean,
    val snapshot: ActiveRunSnapshot,
    val completionSummary: RunCompletionSummary?
)

/**
 * Pure, deterministic state machine driving all 5 Sunnah Run Modes:
 * - [RunMode.TASBIH_FATIMAH]: 33x SubhanAllah -> 33x Alhamdulillah -> 34x Allahu Akbar (100 total)
 * - [RunMode.ALHAMDULILLAH_100]: 100x Alhamdulillah across 4 twilight-to-dawn zones
 * - [RunMode.ISTIGHFAR_100]: 100x Astaghfirullah clearing night mist smoothly (1.0f -> 0.0f)
 * - [RunMode.PLANT_GARDEN_33] & [RunMode.PLANT_GARDEN_100]: SubhanAllahi wa bihamdihi sprouting every 11 beads
 * - [RunMode.ENDLESS_SERENITY]: Chosen dhikr cycling through all 4 zones every 100 beads
 */
class SunnahRunStateMachine(
    val mode: RunMode,
    recitationPace: RecitationPace = RecitationPace.NATURAL,
    endlessChosenDhikr: DhikrPhrase = DhikrPhrase.SUBHANALLAH,
    startTimeMillis: Long = 0L,
    private val sanctuaryGiftSeed: Int = 0
) {
    private var currentPace: RecitationPace = recitationPace
    private var chosenEndlessDhikr: DhikrPhrase = endlessChosenDhikr

    private var runStartMillis: Long = startTimeMillis
    private var lastKnownMillis: Long = startTimeMillis
    private var lastAdvanceMillis: Long? = null

    private var accumulatedPausedMillis: Long = 0L
    private var pausedAtMillis: Long? = null
    private var completedAtMillis: Long? = null

    private var totalCount: Int = 0
    private var isPaused: Boolean = false
    private var isCompleted: Boolean = false

    private val phraseCounts = linkedMapOf<DhikrPhrase, Int>()
    private var latestCompletionSummary: RunCompletionSummary? = null

    private val _snapshotFlow: MutableStateFlow<ActiveRunSnapshot> =
        MutableStateFlow(buildSnapshot(startTimeMillis))
    val snapshotFlow: StateFlow<ActiveRunSnapshot> = _snapshotFlow.asStateFlow()

    val completionSummary: RunCompletionSummary?
        get() = latestCompletionSummary

    fun setRecitationPace(pace: RecitationPace) {
        currentPace = pace
    }

    fun getRecitationPace(): RecitationPace = currentPace

    fun setEndlessChosenDhikr(phrase: DhikrPhrase) {
        chosenEndlessDhikr = phrase
        if (mode == RunMode.ENDLESS_SERENITY) {
            _snapshotFlow.value = buildSnapshot(lastKnownMillis)
        }
    }

    fun canAdvance(nowMillis: Long): Boolean {
        if (isPaused || isCompleted) return false
        val previousAdvance = lastAdvanceMillis ?: return true
        return (nowMillis - previousAdvance) >= currentPace.cooldownMs
    }

    fun cooldownRemainingFraction(nowMillis: Long): Float {
        if (isCompleted) return 0f
        val previousAdvance = lastAdvanceMillis ?: return 0f
        val cooldown = currentPace.cooldownMs
        if (cooldown <= 0L) return 0f
        val elapsed = (nowMillis - previousAdvance).coerceAtLeast(0L)
        if (elapsed >= cooldown) return 0f
        return ((cooldown - elapsed).toFloat() / cooldown.toFloat()).coerceIn(0f, 1f)
    }

    fun advanceBead(nowMillis: Long): BeadAdvanceResult {
        if (nowMillis > lastKnownMillis) {
            lastKnownMillis = nowMillis
        }

        if (!canAdvance(nowMillis)) {
            val currentSnap = buildSnapshot(lastKnownMillis)
            _snapshotFlow.value = currentSnap
            return BeadAdvanceResult(
                advanced = false,
                recitedPhrase = null,
                isMilestone = false,
                stageChanged = false,
                zoneChanged = false,
                newlySprouted = false,
                justCompleted = false,
                snapshot = currentSnap,
                completionSummary = latestCompletionSummary
            )
        }

        val previousSnapshot = buildSnapshot(lastKnownMillis)
        val phraseJustRecited = previousSnapshot.currentDhikr

        totalCount += 1
        lastAdvanceMillis = nowMillis
        phraseCounts[phraseJustRecited] = (phraseCounts[phraseJustRecited] ?: 0) + 1

        val target = mode.totalTarget
        var justCompleted = false
        if (target != null && totalCount >= target) {
            isCompleted = true
            completedAtMillis = nowMillis
            justCompleted = true
        }

        val updatedSnapshot = buildSnapshot(lastKnownMillis)
        if (justCompleted) {
            latestCompletionSummary = createCompletionSummary(
                snapshot = updatedSnapshot,
                awardSanctuaryGift = mode.plantsSanctuaryGift
            )
        }

        _snapshotFlow.value = updatedSnapshot

        val isMilestone = isMilestoneCount(totalCount, target)
        val stageChanged = updatedSnapshot.stageIndex != previousSnapshot.stageIndex
        val zoneChanged = updatedSnapshot.currentZone != previousSnapshot.currentZone
        val newlySprouted = updatedSnapshot.sproutedCount > previousSnapshot.sproutedCount

        return BeadAdvanceResult(
            advanced = true,
            recitedPhrase = phraseJustRecited,
            isMilestone = isMilestone,
            stageChanged = stageChanged,
            zoneChanged = zoneChanged,
            newlySprouted = newlySprouted,
            justCompleted = justCompleted,
            snapshot = updatedSnapshot,
            completionSummary = latestCompletionSummary
        )
    }

    fun tick(nowMillis: Long): ActiveRunSnapshot {
        if (nowMillis > lastKnownMillis) {
            lastKnownMillis = nowMillis
        }
        val snap = buildSnapshot(lastKnownMillis)
        _snapshotFlow.value = snap
        return snap
    }

    fun snapshot(nowMillis: Long = lastKnownMillis): ActiveRunSnapshot {
        val effectiveNow = maxOf(lastKnownMillis, nowMillis)
        return buildSnapshot(effectiveNow)
    }

    fun pause(nowMillis: Long): ActiveRunSnapshot {
        if (nowMillis > lastKnownMillis) {
            lastKnownMillis = nowMillis
        }
        if (!isPaused && !isCompleted) {
            isPaused = true
            pausedAtMillis = lastKnownMillis
        }
        val snap = buildSnapshot(lastKnownMillis)
        _snapshotFlow.value = snap
        return snap
    }

    fun resume(nowMillis: Long): ActiveRunSnapshot {
        if (nowMillis > lastKnownMillis) {
            lastKnownMillis = nowMillis
        }
        if (isPaused) {
            val pausedStart = pausedAtMillis ?: lastKnownMillis
            accumulatedPausedMillis += (lastKnownMillis - pausedStart).coerceAtLeast(0L)
            pausedAtMillis = null
            isPaused = false
        }
        val snap = buildSnapshot(lastKnownMillis)
        _snapshotFlow.value = snap
        return snap
    }

    fun restart(nowMillis: Long): ActiveRunSnapshot {
        runStartMillis = nowMillis
        lastKnownMillis = nowMillis
        lastAdvanceMillis = null
        accumulatedPausedMillis = 0L
        pausedAtMillis = null
        completedAtMillis = null
        totalCount = 0
        isPaused = false
        isCompleted = false
        phraseCounts.clear()
        latestCompletionSummary = null

        val snap = buildSnapshot(nowMillis)
        _snapshotFlow.value = snap
        return snap
    }

    /**
     * Concludes an Endless Serenity session (or ends a finite run early for quiet reflection)
     * and returns the [RunCompletionSummary].
     */
    fun endAndReflect(nowMillis: Long = lastKnownMillis): RunCompletionSummary {
        if (nowMillis > lastKnownMillis) {
            lastKnownMillis = nowMillis
        }
        if (isPaused) {
            val pausedStart = pausedAtMillis ?: lastKnownMillis
            accumulatedPausedMillis += (lastKnownMillis - pausedStart).coerceAtLeast(0L)
            pausedAtMillis = null
            isPaused = false
        }
        if (!isCompleted) {
            isCompleted = true
            completedAtMillis = lastKnownMillis
        }

        val finalSnapshot = buildSnapshot(lastKnownMillis)
        _snapshotFlow.value = finalSnapshot

        val existing = latestCompletionSummary
        if (existing != null) return existing

        val target = mode.totalTarget
        val earnedGift = mode.plantsSanctuaryGift && target != null && totalCount >= target
        val summary = createCompletionSummary(
            snapshot = finalSnapshot,
            awardSanctuaryGift = earnedGift
        )
        latestCompletionSummary = summary
        return summary
    }

    private fun buildSnapshot(nowMillis: Long): ActiveRunSnapshot {
        val stageInfo = resolveStageInfo(totalCount)
        val worldProgress = resolveWorldProgress(totalCount)
        val zone = WorldZone.forProgress(worldProgress)
        val mistFactor = if (mode == RunMode.ISTIGHFAR_100) {
            (1.0f - (totalCount / 100f)).coerceIn(0f, 1f)
        } else {
            0.0f
        }
        val sproutedCount = when (mode) {
            RunMode.PLANT_GARDEN_33, RunMode.PLANT_GARDEN_100 -> totalCount / 11
            else -> 0
        }

        return ActiveRunSnapshot(
            mode = mode,
            currentDhikr = stageInfo.phrase,
            stageCount = stageInfo.stageCount,
            stageTarget = stageInfo.stageTarget,
            totalCount = totalCount,
            totalTarget = mode.totalTarget,
            stageIndex = stageInfo.stageIndex,
            totalStages = stageInfo.totalStages,
            worldProgress = worldProgress,
            currentZone = zone,
            mistFactor = mistFactor,
            sproutedCount = sproutedCount,
            isCompleted = isCompleted,
            isPaused = isPaused,
            elapsedSeconds = computeElapsedSeconds(nowMillis)
        )
    }

    private data class StageInfo(
        val phrase: DhikrPhrase,
        val stageIndex: Int,
        val totalStages: Int,
        val stageCount: Int,
        val stageTarget: Int?
    )

    private fun resolveStageInfo(count: Int): StageInfo = when (mode) {
        RunMode.TASBIH_FATIMAH -> when {
            count < 33 -> StageInfo(
                phrase = DhikrPhrase.SUBHANALLAH,
                stageIndex = 0,
                totalStages = 3,
                stageCount = count,
                stageTarget = 33
            )
            count < 66 -> StageInfo(
                phrase = DhikrPhrase.ALHAMDULILLAH,
                stageIndex = 1,
                totalStages = 3,
                stageCount = count - 33,
                stageTarget = 33
            )
            else -> StageInfo(
                phrase = DhikrPhrase.ALLAHU_AKBAR,
                stageIndex = 2,
                totalStages = 3,
                stageCount = (count - 66).coerceAtMost(34),
                stageTarget = 34
            )
        }

        RunMode.ALHAMDULILLAH_100 -> StageInfo(
            phrase = DhikrPhrase.ALHAMDULILLAH,
            stageIndex = 0,
            totalStages = 1,
            stageCount = count.coerceAtMost(100),
            stageTarget = 100
        )

        RunMode.ISTIGHFAR_100 -> StageInfo(
            phrase = DhikrPhrase.ASTAGHFIRULLAH,
            stageIndex = 0,
            totalStages = 1,
            stageCount = count.coerceAtMost(100),
            stageTarget = 100
        )

        RunMode.PLANT_GARDEN_33 -> StageInfo(
            phrase = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
            stageIndex = 0,
            totalStages = 1,
            stageCount = count.coerceAtMost(33),
            stageTarget = 33
        )

        RunMode.PLANT_GARDEN_100 -> StageInfo(
            phrase = DhikrPhrase.SUBHANALLAHI_WA_BIHAMDIHI,
            stageIndex = 0,
            totalStages = 1,
            stageCount = count.coerceAtMost(100),
            stageTarget = 100
        )

        RunMode.ENDLESS_SERENITY -> StageInfo(
            phrase = chosenEndlessDhikr,
            stageIndex = 0,
            totalStages = 1,
            stageCount = count,
            stageTarget = null
        )
    }

    private fun resolveWorldProgress(count: Int): Float = when (mode) {
        RunMode.ENDLESS_SERENITY -> {
            if (count <= 0) 0f else ((count % 100) / 100f).coerceIn(0f, 1f)
        }
        else -> {
            val target = (mode.totalTarget ?: 100).coerceAtLeast(1)
            (count.toFloat() / target.toFloat()).coerceIn(0f, 1f)
        }
    }

    private fun isMilestoneCount(count: Int, target: Int?): Boolean {
        if (count <= 0) return false
        if (target != null && count == target) return true
        val mod100 = count % 100
        return mod100 == 33 || mod100 == 66 || mod100 == 0
    }

    private fun computeElapsedSeconds(nowMillis: Long): Int {
        val effectiveEnd = completedAtMillis ?: pausedAtMillis ?: nowMillis
        val activeMillis = (effectiveEnd - runStartMillis - accumulatedPausedMillis).coerceAtLeast(0L)
        return (activeMillis / 1000L).toInt()
    }

    private fun createCompletionSummary(
        snapshot: ActiveRunSnapshot,
        awardSanctuaryGift: Boolean
    ): RunCompletionSummary {
        val plantedGift = if (awardSanctuaryGift) {
            pickSanctuaryGiftForMode(mode, sanctuaryGiftSeed)
        } else {
            null
        }
        val reminder = AuthenticHadithRepository.pickForCompletion(mode, sanctuaryGiftSeed + totalCount)
        return RunCompletionSummary(
            mode = mode,
            totalAdhkar = snapshot.totalCount,
            durationSeconds = snapshot.elapsedSeconds,
            phraseBreakdown = phraseCounts.filterValues { it > 0 }.toMap(),
            newlyPlantedItem = plantedGift,
            hadithReminder = reminder
        )
    }

    companion object {
        fun pickSanctuaryGiftForMode(mode: RunMode, seed: Int = 0): SanctuaryItemType {
            val preferredCycle = when (mode) {
                RunMode.PLANT_GARDEN_33 -> listOf(
                    SanctuaryItemType.OLIVE_TREE,
                    SanctuaryItemType.DATE_PALM,
                    SanctuaryItemType.CYPRESS_TREE,
                    SanctuaryItemType.FLOWER_BED,
                    SanctuaryItemType.BRASS_LANTERN,
                    SanctuaryItemType.TIERED_FOUNTAIN
                )
                RunMode.PLANT_GARDEN_100 -> listOf(
                    SanctuaryItemType.DATE_PALM,
                    SanctuaryItemType.TIERED_FOUNTAIN,
                    SanctuaryItemType.OLIVE_TREE,
                    SanctuaryItemType.FLOWER_BED,
                    SanctuaryItemType.CYPRESS_TREE,
                    SanctuaryItemType.BRASS_LANTERN
                )
                RunMode.TASBIH_FATIMAH -> listOf(
                    SanctuaryItemType.BRASS_LANTERN,
                    SanctuaryItemType.DATE_PALM,
                    SanctuaryItemType.TIERED_FOUNTAIN,
                    SanctuaryItemType.OLIVE_TREE,
                    SanctuaryItemType.CYPRESS_TREE,
                    SanctuaryItemType.FLOWER_BED
                )
                RunMode.ALHAMDULILLAH_100 -> listOf(
                    SanctuaryItemType.TIERED_FOUNTAIN,
                    SanctuaryItemType.FLOWER_BED,
                    SanctuaryItemType.DATE_PALM,
                    SanctuaryItemType.OLIVE_TREE,
                    SanctuaryItemType.BRASS_LANTERN,
                    SanctuaryItemType.CYPRESS_TREE
                )
                RunMode.ISTIGHFAR_100 -> listOf(
                    SanctuaryItemType.CYPRESS_TREE,
                    SanctuaryItemType.BRASS_LANTERN,
                    SanctuaryItemType.OLIVE_TREE,
                    SanctuaryItemType.TIERED_FOUNTAIN,
                    SanctuaryItemType.DATE_PALM,
                    SanctuaryItemType.FLOWER_BED
                )
                RunMode.ENDLESS_SERENITY -> SanctuaryItemType.entries
            }
            return preferredCycle[abs(seed) % preferredCycle.size]
        }
    }
}
