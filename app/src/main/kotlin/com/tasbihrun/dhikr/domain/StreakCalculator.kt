package com.tasbihrun.dhikr.domain

import java.time.LocalDate

data class StreakStats(
    val currentStreakDays: Int,
    val longestStreakDays: Int
)

/**
 * Pure offline daily streak and 30-day window calculator backed by [LocalDate.toEpochDay].
 * Gracefully preserves an active streak from yesterday when today has not yet been completed.
 */
class StreakCalculator {

    fun calculate(
        activeEpochDays: Collection<Long>,
        today: LocalDate = LocalDate.now()
    ): StreakStats = Companion.calculate(activeEpochDays, today)

    companion object {
        fun calculate(
            activeEpochDays: Collection<Long>,
            today: LocalDate = LocalDate.now()
        ): StreakStats {
            if (activeEpochDays.isEmpty()) {
                return StreakStats(currentStreakDays = 0, longestStreakDays = 0)
            }

            val todayEpoch = today.toEpochDay()
            val sortedAll = activeEpochDays.toSortedSet().toList()
            val validUpToToday = sortedAll.filter { it <= todayEpoch }.toSet()

            val currentStreak = computeCurrentStreak(validUpToToday, todayEpoch)
            val longestStreak = maxOf(currentStreak, computeLongestStreak(sortedAll))

            return StreakStats(
                currentStreakDays = currentStreak,
                longestStreakDays = longestStreak
            )
        }

        fun calculateFromDates(
            activeDates: Collection<LocalDate>,
            today: LocalDate = LocalDate.now()
        ): StreakStats = calculate(activeDates.map { it.toEpochDay() }, today)

        fun currentStreak(
            activeEpochDays: Collection<Long>,
            today: LocalDate = LocalDate.now()
        ): Int = calculate(activeEpochDays, today).currentStreakDays

        fun longestStreak(activeEpochDays: Collection<Long>): Int {
            if (activeEpochDays.isEmpty()) return 0
            return computeLongestStreak(activeEpochDays.toSortedSet().toList())
        }

        fun activeDaysInWindow(
            activeEpochDays: Collection<Long>,
            today: LocalDate = LocalDate.now(),
            windowDays: Int = 30
        ): Set<Long> {
            if (windowDays <= 0 || activeEpochDays.isEmpty()) return emptySet()
            val endEpoch = today.toEpochDay()
            val startEpoch = today.minusDays((windowDays - 1).toLong()).toEpochDay()
            return activeEpochDays.asSequence()
                .filter { it in startEpoch..endEpoch }
                .toSet()
        }

        private fun computeCurrentStreak(
            activeSet: Set<Long>,
            todayEpoch: Long
        ): Int {
            if (activeSet.isEmpty()) return 0
            val anchorDay = when {
                todayEpoch in activeSet -> todayEpoch
                (todayEpoch - 1L) in activeSet -> todayEpoch - 1L
                else -> return 0
            }

            var streak = 0
            var cursor = anchorDay
            while (cursor in activeSet) {
                streak++
                cursor--
            }
            return streak
        }

        private fun computeLongestStreak(sortedUniqueDays: List<Long>): Int {
            if (sortedUniqueDays.isEmpty()) return 0
            var best = 1
            var currentRun = 1
            for (i in 1 until sortedUniqueDays.size) {
                if (sortedUniqueDays[i] == sortedUniqueDays[i - 1] + 1L) {
                    currentRun++
                    if (currentRun > best) {
                        best = currentRun
                    }
                } else {
                    currentRun = 1
                }
            }
            return best
        }
    }
}
