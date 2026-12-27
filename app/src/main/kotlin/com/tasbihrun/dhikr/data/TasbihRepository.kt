package com.tasbihrun.dhikr.data

import android.content.Context
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.PlantedSanctuaryItem
import com.tasbihrun.dhikr.domain.RunCompletionSummary
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SanctuaryItemType
import com.tasbihrun.dhikr.domain.StreakCalculator
import com.tasbihrun.dhikr.domain.SunnahRunStateMachine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Offline repository combining Room session logs and Personal Sanctuary items into
 * reactive flows for [DailyProgressSummary] and [PlantedSanctuaryItem].
 */
class TasbihRepository(
    private val dao: TasbihDao,
    private val zoneId: ZoneId = ZoneId.systemDefault(),
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    constructor(context: Context) : this(
        dao = TasbihDatabase.getInstance(context).tasbihDao()
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val breakdownSerializer = MapSerializer(String.serializer(), Int.serializer())

    val plantedSanctuaryItems: Flow<List<PlantedSanctuaryItem>> =
        dao.observeSanctuaryItems().map { entities ->
            entities.map { it.toDomain() }
        }

    val dailyProgressSummary: Flow<DailyProgressSummary> = combine(
        dao.observeAllRunSessions(),
        dao.observeSanctuaryItems()
    ) { sessions, sanctuaryItems ->
        val today = Instant.ofEpochMilli(clockMillis()).atZone(zoneId).toLocalDate()
        buildDailyProgressSummary(
            sessions = sessions,
            plantedCount = sanctuaryItems.size,
            today = today
        )
    }

    /**
     * Persists a completed run session and plants a new [SanctuaryItemEntity] in the next
     * oasis slot when [summary.newlyPlantedItem] is provided or when completing a finite Sunnah run.
     */
    suspend fun recordCompletedRun(summary: RunCompletionSummary): SanctuaryItemType? {
        val nowMillis = clockMillis()
        val epochDay = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().toEpochDay()

        val target = summary.mode.totalTarget
        val completedFiniteSunnahRun =
            summary.mode.plantsSanctuaryGift && target != null && summary.totalAdhkar >= target

        val itemToPlant: SanctuaryItemType? = when {
            summary.newlyPlantedItem != null -> summary.newlyPlantedItem
            completedFiniteSunnahRun -> {
                val existingCount = dao.getSanctuaryItemCount()
                SunnahRunStateMachine.pickSanctuaryGiftForMode(summary.mode, existingCount)
            }
            else -> null
        }

        if (summary.totalAdhkar > 0) {
            dao.insertRunSession(
                RunSessionEntity(
                    modeId = summary.mode.id,
                    totalAdhkar = summary.totalAdhkar,
                    durationSeconds = summary.durationSeconds,
                    phraseBreakdownJson = encodePhraseBreakdown(summary.phraseBreakdown),
                    completedEpochMillis = nowMillis,
                    epochDay = epochDay,
                    plantedItemId = itemToPlant?.id
                )
            )
        }

        if (itemToPlant != null) {
            // Find the first open courtyard plot (0..11) so auto-planted gifts appear cleanly on the Oasis Map!
            val nextSlot = (dao.getMaxSanctuarySlotIndex() + 1).coerceAtLeast(0)
            dao.insertSanctuaryItem(
                SanctuaryItemEntity(
                    itemTypeId = itemToPlant.id,
                    slotIndex = nextSlot % 12,
                    plantedEpochMillis = nowMillis,
                    sourceRunModeId = summary.mode.id
                )
            )
        }

        return itemToPlant
    }

    /**
     * Allows the user to interactively plant or change a garden plot (`0..11`) right on the My Oasis map,
     * triggering a real-time 3D sprout-and-grow animation at [slotIndex]!
     */
    suspend fun plantOrReplaceAtOasisSlot(slotIndex: Int, itemType: SanctuaryItemType) {
        val cleanSlot = slotIndex.coerceIn(0, 11)
        val nowMillis = clockMillis()
        dao.deleteSanctuaryItemAtSlot(cleanSlot)
        dao.insertSanctuaryItem(
            SanctuaryItemEntity(
                itemTypeId = itemType.id,
                slotIndex = cleanSlot,
                plantedEpochMillis = nowMillis,
                sourceRunModeId = RunMode.PLANT_GARDEN_33.id
            )
        )
    }

    suspend fun clearOasisSlot(slotIndex: Int) {
        dao.deleteSanctuaryItemAtSlot(slotIndex.coerceIn(0, 11))
    }

    private fun buildDailyProgressSummary(
        sessions: List<RunSessionEntity>,
        plantedCount: Int,
        today: LocalDate
    ): DailyProgressSummary {
        val todayEpoch = today.toEpochDay()

        val activeEpochDays = sessions
            .groupBy { it.epochDay }
            .filter { (_, daySessions) ->
                val dayTotalAdhkar = daySessions.sumOf { it.totalAdhkar }
                val hasCompletedRun = daySessions.any { isCompletedSession(it) }
                hasCompletedRun || dayTotalAdhkar >= 33
            }
            .keys

        val streakStats = StreakCalculator.calculate(activeEpochDays, today)
        val activeLast30 = StreakCalculator.activeDaysInWindow(activeEpochDays, today, windowDays = 30)

        val todaySessions = sessions.filter { it.epochDay == todayEpoch }
        val todayAdhkarCount = todaySessions.sumOf { it.totalAdhkar }
        val todayCompletedRuns = todaySessions.count { isCompletedSession(it) }

        val lifetimeByPhrase = linkedMapOf<DhikrPhrase, Int>().apply {
            DhikrPhrase.entries.forEach { put(it, 0) }
        }
        var lifetimeTotal = 0
        for (session in sessions) {
            lifetimeTotal += session.totalAdhkar
            val decoded = decodePhraseBreakdown(session.phraseBreakdownJson)
            for ((phrase, count) in decoded) {
                lifetimeByPhrase[phrase] = (lifetimeByPhrase[phrase] ?: 0) + count
            }
        }

        return DailyProgressSummary(
            currentStreakDays = streakStats.currentStreakDays,
            longestStreakDays = streakStats.longestStreakDays,
            todayAdhkarCount = todayAdhkarCount,
            todayCompletedRuns = todayCompletedRuns,
            lifetimeTotalAdhkar = lifetimeTotal,
            lifetimeByPhrase = lifetimeByPhrase,
            activeEpochDaysLast30 = activeLast30,
            plantedItemsCount = plantedCount
        )
    }

    private fun isCompletedSession(session: RunSessionEntity): Boolean {
        val mode = RunMode.fromId(session.modeId)
        val target = mode.totalTarget
        return if (target != null) {
            session.totalAdhkar >= target
        } else {
            session.totalAdhkar >= 33
        }
    }

    private fun encodePhraseBreakdown(breakdown: Map<DhikrPhrase, Int>): String {
        val stringMap = breakdown.entries.associate { (phrase, count) -> phrase.id to count }
        return json.encodeToString(breakdownSerializer, stringMap)
    }

    private fun decodePhraseBreakdown(rawJson: String): Map<DhikrPhrase, Int> {
        if (rawJson.isBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString(breakdownSerializer, rawJson)
                .entries
                .associate { (id, count) -> DhikrPhrase.fromId(id) to count }
        }.getOrDefault(emptyMap())
    }
}
