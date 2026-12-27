package com.tasbihrun.dhikr

import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.RecitationPace
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.SunnahRunStateMachine
import com.tasbihrun.dhikr.domain.WorldZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SunnahRunStateMachineTest {

    @Test
    fun tasbihFatimah_transitions33_33_34_andCompletesAt100() {
        var now = 10_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.TASBIH_FATIMAH,
            recitationPace = RecitationPace.BRISK,
            startTimeMillis = now
        )

        assertEquals(DhikrPhrase.SUBHANALLAH, sm.snapshot(now).currentDhikr)
        assertEquals(33, sm.snapshot(now).stageTarget)

        // Advance 33x SubhanAllah
        for (i in 1..33) {
            now += 1000L
            val res = sm.advanceBead(now)
            assertTrue(res.advanced)
            assertEquals(DhikrPhrase.SUBHANALLAH, res.recitedPhrase)
            if (i == 33) {
                assertTrue(res.isMilestone)
                assertTrue(res.stageChanged)
                assertEquals(DhikrPhrase.ALHAMDULILLAH, res.snapshot.currentDhikr)
            }
        }

        // Advance 33x Alhamdulillah
        for (i in 1..33) {
            now += 1000L
            val res = sm.advanceBead(now)
            assertTrue(res.advanced)
            assertEquals(DhikrPhrase.ALHAMDULILLAH, res.recitedPhrase)
            if (i == 33) {
                assertTrue(res.isMilestone)
                assertTrue(res.stageChanged)
                assertEquals(DhikrPhrase.ALLAHU_AKBAR, res.snapshot.currentDhikr)
                assertEquals(34, res.snapshot.stageTarget)
            }
        }

        // Advance 34x Allahu Akbar -> completes at 100
        for (i in 1..34) {
            now += 1000L
            val res = sm.advanceBead(now)
            assertTrue(res.advanced)
            assertEquals(DhikrPhrase.ALLAHU_AKBAR, res.recitedPhrase)
            if (i == 34) {
                assertTrue(res.justCompleted)
                assertTrue(res.snapshot.isCompleted)
                assertEquals(100, res.snapshot.totalCount)
                assertNotNull(res.completionSummary)
                assertEquals(33, res.completionSummary!!.phraseBreakdown[DhikrPhrase.SUBHANALLAH])
                assertEquals(33, res.completionSummary!!.phraseBreakdown[DhikrPhrase.ALHAMDULILLAH])
                assertEquals(34, res.completionSummary!!.phraseBreakdown[DhikrPhrase.ALLAHU_AKBAR])
                assertNotNull(res.completionSummary!!.newlyPlantedItem)
            }
        }
    }

    @Test
    fun alhamdulillah100_traversesAllFourZones() {
        var now = 1_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.ALHAMDULILLAH_100,
            recitationPace = RecitationPace.BRISK,
            startTimeMillis = now
        )

        val visitedZones = mutableSetOf(sm.snapshot(now).currentZone)
        for (i in 1..100) {
            now += 1000L
            val res = sm.advanceBead(now)
            visitedZones.add(res.snapshot.currentZone)
        }
        assertEquals(
            setOf(
                WorldZone.ZONE_1_TWILIGHT_COURTYARD,
                WorldZone.ZONE_2_GARDEN_CLOISTER,
                WorldZone.ZONE_3_DESERT_BRIDGE,
                WorldZone.ZONE_4_DAWN_OASIS
            ),
            visitedZones
        )
    }

    @Test
    fun istighfar100_clearsMistFromOneToZero() {
        var now = 1_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.ISTIGHFAR_100,
            recitationPace = RecitationPace.BRISK,
            startTimeMillis = now
        )
        assertEquals(1.0f, sm.snapshot(now).mistFactor, 0.001f)
        for (i in 1..50) {
            now += 1000L
            sm.advanceBead(now)
        }
        assertEquals(0.5f, sm.snapshot(now).mistFactor, 0.01f)
        for (i in 51..100) {
            now += 1000L
            sm.advanceBead(now)
        }
        assertEquals(0.0f, sm.snapshot(now).mistFactor, 0.001f)
    }

    @Test
    fun plantGarden33_sproutsElementsAndPlantsSanctuaryGift() {
        var now = 5_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.PLANT_GARDEN_33,
            recitationPace = RecitationPace.BRISK,
            startTimeMillis = now
        )
        for (i in 1..33) {
            now += 1000L
            sm.advanceBead(now)
        }
        val finalSnap = sm.snapshot(now)
        assertTrue(finalSnap.isCompleted)
        assertEquals(3, finalSnap.sproutedCount)
        assertNotNull(sm.completionSummary?.newlyPlantedItem)
    }

    @Test
    fun endlessSerenity_respectsChosenDhikrAndNeverAutoCompletes() {
        var now = 1_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.ENDLESS_SERENITY,
            recitationPace = RecitationPace.BRISK,
            endlessChosenDhikr = DhikrPhrase.SALAWAT,
            startTimeMillis = now
        )
        for (i in 1..125) {
            now += 1000L
            val res = sm.advanceBead(now)
            assertFalse(res.justCompleted)
            assertEquals(DhikrPhrase.SALAWAT, res.recitedPhrase)
        }
        val snap = sm.snapshot(now)
        assertFalse(snap.isCompleted)
        assertEquals(125, snap.totalCount)
        assertEquals(0.25f, snap.worldProgress, 0.001f)

        val reflection = sm.endAndReflect(now)
        assertEquals(125, reflection.totalAdhkar)
        assertNull(reflection.newlyPlantedItem)
    }

    @Test
    fun recitationPaceCooldown_blocksRushedDoubleSwipeAndAllowsAfterInterval() {
        val start = 10_000L
        val sm = SunnahRunStateMachine(
            mode = RunMode.PLANT_GARDEN_33,
            recitationPace = RecitationPace.UNHURRIED, // 1500ms cooldown
            startTimeMillis = start
        )
        assertTrue(sm.advanceBead(start).advanced)
        assertFalse(sm.canAdvance(start + 500L))
        assertFalse(sm.advanceBead(start + 900L).advanced)
        assertTrue(sm.cooldownRemainingFraction(start + 750L) in 0.45f..0.55f)
        assertTrue(sm.canAdvance(start + 1500L))
        assertTrue(sm.advanceBead(start + 1500L).advanced)
    }
}
