package com.tasbihrun.dhikr.data

import android.content.Context
import com.tasbihrun.dhikr.domain.ConstructedOasisTile
import com.tasbihrun.dhikr.domain.DailyProgressSummary
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.OasisGridCell
import com.tasbihrun.dhikr.domain.OasisGroundType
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
            entities
                .filter { OasisGroundType.fromIdOrNull(it.itemTypeId) == null }
                .map { it.toDomain() }
        }

    val constructedOasisTiles: Flow<List<ConstructedOasisTile>> =
        dao.observeSanctuaryItems().map { entities ->
            val map = LinkedHashMap<OasisGridCell, OasisGroundType>()
            for (e in entities) {
                val gt = OasisGroundType.fromIdOrNull(e.itemTypeId) ?: continue
                map[OasisGridCell.fromSlotIndex(e.slotIndex)] = gt
            }
            map.entries.map { ConstructedOasisTile(it.key, it.value) }
        }

    val dailyProgressSummary: Flow<DailyProgressSummary> = combine(
        dao.observeAllRunSessions(),
        dao.observeSanctuaryItems()
    ) { sessions, sanctuaryItems ->
        val today = Instant.ofEpochMilli(clockMillis()).atZone(zoneId).toLocalDate()
        val plantedPropsCount = sanctuaryItems.count { OasisGroundType.fromIdOrNull(it.itemTypeId) == null }
        buildDailyProgressSummary(
            sessions = sessions,
            plantedCount = plantedPropsCount,
            today = today
        )
    }

    /**
     * Persists a completed run session and awards Oasis Seed balance (without auto-spending the user's seed),
     * so the user can freely build Marble Flooring, Garden Grass, or plant Trees in My Oasis!
     */
    suspend fun recordCompletedRun(summary: RunCompletionSummary): SanctuaryItemType? {
        val nowMillis = clockMillis()
        val epochDay = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().toEpochDay()

        val target = summary.mode.totalTarget
        val completedFiniteSunnahRun =
            summary.mode.plantsSanctuaryGift && target != null && summary.totalAdhkar >= target

        val giftBadge: SanctuaryItemType? = when {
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
                    plantedItemId = giftBadge?.id
                )
            )
        }

        return giftBadge
    }

    /**
     * Constructs or changes an expandable Oasis ground tile (`Marble Floor` or `Garden Grass`) on the desert sand!
     */
    suspend fun buildOrReplaceOasisGround(cell: OasisGridCell, groundType: OasisGroundType) {
        if (cell.isStarterCourtyard) return
        val clamped = OasisGridCell(
            cell.gx.coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS),
            cell.gz.coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS)
        )
        val groundSlot = clamped.toGroundSlotIndex()
        val nowMillis = clockMillis()
        dao.deleteSanctuaryItemAtSlot(groundSlot)
        dao.insertSanctuaryItem(
            SanctuaryItemEntity(
                itemTypeId = groundType.id,
                slotIndex = groundSlot,
                plantedEpochMillis = nowMillis,
                sourceRunModeId = RunMode.PLANT_GARDEN_33.id
            )
        )
    }

    /**
     * Removes an expanded ground tile (and any tree planted on top of it), refunding its Oasis Seeds.
     */
    suspend fun removeOasisGroundAndProp(cell: OasisGridCell) {
        if (cell.isStarterCourtyard) return
        dao.deleteSanctuaryItemsAtSlots(listOf(cell.toGroundSlotIndex(), cell.toPropSlotIndex()))
    }

    /**
     * Plants or swaps a Tree / Fountain / Lantern / Flower Bed on any constructed Oasis cell `(gx, gz)`!
     */
    suspend fun plantOrReplaceAtOasisCell(cell: OasisGridCell, itemType: SanctuaryItemType) {
        val clamped = OasisGridCell(
            cell.gx.coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS),
            cell.gz.coerceIn(-OasisGridCell.GRID_RADIUS, OasisGridCell.GRID_RADIUS)
        )
        val propSlot = clamped.toPropSlotIndex()
        // Also clear any legacy 0..11 slot that mapped to this cell so we never double-count a cell!
        val legacySlotsToDelete = (0..11).filter { OasisGridCell.fromSlotIndex(it) == clamped }
        dao.deleteSanctuaryItemsAtSlots(legacySlotsToDelete + propSlot)
        dao.insertSanctuaryItem(
            SanctuaryItemEntity(
                itemTypeId = itemType.id,
                slotIndex = propSlot,
                plantedEpochMillis = clockMillis(),
                sourceRunModeId = RunMode.PLANT_GARDEN_33.id
            )
        )
    }

    suspend fun clearOasisPropAtCell(cell: OasisGridCell) {
        val legacySlotsToDelete = (0..11).filter { OasisGridCell.fromSlotIndex(it) == cell }
        dao.deleteSanctuaryItemsAtSlots(legacySlotsToDelete + cell.toPropSlotIndex())
    }

    suspend fun plantOrReplaceAtOasisSlot(slotIndex: Int, itemType: SanctuaryItemType) {
        plantOrReplaceAtOasisCell(OasisGridCell.fromSlotIndex(slotIndex), itemType)
    }

    suspend fun clearOasisSlot(slotIndex: Int) {
        clearOasisPropAtCell(OasisGridCell.fromSlotIndex(slotIndex))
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

        // Earned Oasis Seeds: 5 starter seeds + seeds earned from completed runs & every 33 beads recited!
        val seedsFromSessions = sessions.sumOf { s ->
            when {
                isCompletedSession(s) && s.totalAdhkar >= 100 -> 2
                isCompletedSession(s) -> 1
                else -> (s.totalAdhkar / 33)
            }
        }
        val totalEarnedSeeds = 5 + maxOf(seedsFromSessions, lifetimeTotal / 33)

        return DailyProgressSummary(
            currentStreakDays = streakStats.currentStreakDays,
            longestStreakDays = streakStats.longestStreakDays,
            todayAdhkarCount = todayAdhkarCount,
            todayCompletedRuns = todayCompletedRuns,
            lifetimeTotalAdhkar = lifetimeTotal,
            lifetimeByPhrase = lifetimeByPhrase,
            activeEpochDaysLast30 = activeLast30,
            plantedItemsCount = plantedCount,
            totalEarnedOasisSeeds = totalEarnedSeeds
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
