package com.tasbihrun.dhikr

import com.tasbihrun.dhikr.domain.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun emptyHistory_returnsZeroStreaks() {
        val stats = StreakCalculator.calculate(emptyList(), LocalDate.of(2026, 12, 26))
        assertEquals(0, stats.currentStreakDays)
        assertEquals(0, stats.longestStreakDays)
    }

    @Test
    fun consecutiveDaysEndingToday_countsFullStreak() {
        val today = LocalDate.of(2026, 12, 26)
        val days = listOf(
            today.minusDays(3),
            today.minusDays(2),
            today.minusDays(1),
            today
        ).map { it.toEpochDay() }

        val stats = StreakCalculator.calculate(days, today)
        assertEquals(4, stats.currentStreakDays)
        assertEquals(4, stats.longestStreakDays)
    }

    @Test
    fun streakEndingYesterday_stillActiveToday() {
        val today = LocalDate.of(2026, 12, 26)
        val days = listOf(
            today.minusDays(2),
            today.minusDays(1)
        ).map { it.toEpochDay() }

        val stats = StreakCalculator.calculate(days, today)
        assertEquals(2, stats.currentStreakDays)
        assertEquals(2, stats.longestStreakDays)
    }

    @Test
    fun brokenStreak_resetsCurrentWhilePreservingLongest() {
        val today = LocalDate.of(2026, 12, 26)
        val days = listOf(
            today.minusDays(10),
            today.minusDays(9),
            today.minusDays(8),
            today.minusDays(7),
            today.minusDays(6),
            today
        ).map { it.toEpochDay() }

        val stats = StreakCalculator.calculate(days, today)
        assertEquals(1, stats.currentStreakDays)
        assertEquals(5, stats.longestStreakDays)
    }
}
