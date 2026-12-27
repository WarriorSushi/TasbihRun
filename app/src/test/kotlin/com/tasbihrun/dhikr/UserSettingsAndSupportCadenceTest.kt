package com.tasbihrun.dhikr

import com.tasbihrun.dhikr.domain.AppThemeMode
import com.tasbihrun.dhikr.domain.AuthenticHadithRepository
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.OasisGridCell
import com.tasbihrun.dhikr.domain.OasisGroundType
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunMode
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.domain.WorldZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsAndSupportCadenceTest {

    @Test
    fun defaultSettings_enableTapToAdvanceElevatedBeadAndComfortableScale() {
        val defaults = UserSettings()
        assertTrue("Tap-to-advance should be enabled out of the box for intuitive first touch", defaults.tapToAdvanceEnabled)
        assertFalse(defaults.hasCompletedOnboarding)
        assertFalse(defaults.hasCompletedGuidedTour)
        assertEquals(AppThemeMode.LIGHT, defaults.themeMode)
        assertEquals(0.86f, defaults.beadHorizontalBias, 0.001f)
        assertTrue("Default bead vertical offset should sit comfortably above the bottom corner", defaults.beadVerticalOffset >= 0.30f)
        assertTrue("Default UI & 3D card scale should fall inside 0.85..1.45", defaults.uiAndCardScale in 0.85f..1.45f)
        assertEquals(RunEnvironmentChoice.AUTO_JOURNEY, defaults.preferredEnvironment)
        assertEquals(RunWeatherMood.DYNAMIC_DAWN, defaults.weatherMood)
        assertEquals(SanctuaryAtmosphere.GOLDEN_DAWN, defaults.sanctuaryAtmosphere)
        assertEquals(0L, defaults.firstLaunchEpochMillis)
        assertEquals(0L, defaults.lastSupportPromptEpochMillis)
    }

    @Test
    fun environmentsWeatherAndThemes_coverAllPlayerChoices() {
        assertEquals(3, AppThemeMode.entries.size)
        assertEquals(5, RunEnvironmentChoice.entries.size)
        assertEquals(7, RunWeatherMood.entries.size)

        assertNull(RunEnvironmentChoice.AUTO_JOURNEY.fixedZone)
        assertEquals(WorldZone.ZONE_3_DESERT_BRIDGE, RunEnvironmentChoice.OPEN_DESERT.fixedZone)
        assertEquals(WorldZone.ZONE_1_TWILIGHT_COURTYARD, RunEnvironmentChoice.PALACE_COURTYARD.fixedZone)
        assertEquals(WorldZone.ZONE_2_GARDEN_CLOISTER, RunEnvironmentChoice.WILDFLOWER_MEADOW.fixedZone)
        assertEquals(WorldZone.ZONE_4_DAWN_OASIS, RunEnvironmentChoice.PALM_OASIS.fixedZone)

        assertNull(RunWeatherMood.DYNAMIC_DAWN.fixedSkyProgress)
        RunWeatherMood.entries.filter { it != RunWeatherMood.DYNAMIC_DAWN }.forEach { mood ->
            assertNotNull(mood.fixedSkyProgress)
            assertTrue(mood.fixedSkyProgress!! in 0f..1f)
        }
    }

    @Test
    fun allDomainStrings_containZeroEmDashesOrUnicodeArrows() {
        val bannedChars = listOf('\u2014', '\u2192', '\u2194', '\u2195', '\u2191')
        fun assertClean(label: String, value: String) {
            for (ch in bannedChars) {
                assertFalse("$label should not contain '$ch': $value", value.contains(ch))
            }
        }
        DhikrPhrase.entries.forEach { p ->
            assertClean(p.name, p.englishMeaning)
            assertClean(p.name, p.reflection)
            assertClean(p.name, p.whenToRecite)
        }
        RunMode.entries.forEach { m ->
            assertClean(m.name, m.title)
            assertClean(m.name, m.subtitle)
        }
        RunWeatherMood.entries.forEach { w ->
            assertClean(w.name, w.label)
            assertClean(w.name, w.subtitle)
        }
        AuthenticHadithRepository.allReminders().forEach { h ->
            assertClean(h.title, h.textEnglish)
            assertClean(h.title, h.virtueHighlight)
        }
    }

    @Test
    fun oasisGridCells_roundTripPropAndGroundSlotsAcrossFullDesertGrid() {
        assertEquals(2, OasisGroundType.entries.size)
        for (gz in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS) {
            for (gx in -OasisGridCell.GRID_RADIUS..OasisGridCell.GRID_RADIUS) {
                val cell = OasisGridCell(gx, gz)
                assertEquals(cell, OasisGridCell.fromSlotIndex(cell.toPropSlotIndex()))
                assertEquals(cell, OasisGridCell.fromSlotIndex(cell.toGroundSlotIndex()))
            }
        }
        assertTrue(OasisGridCell(0, 0).isStarterCourtyard)
        assertTrue(OasisGridCell(-2, 2).isStarterCourtyard)
        assertFalse(OasisGridCell(3, 0).isStarterCourtyard)
        assertFalse(OasisGridCell(-6, 6).isStarterCourtyard)
    }

    @Test
    fun palettesBeadsAndSanctuaryAtmospheres_coverAllVisualChoices() {
        assertEquals(4, RobePalette.entries.size)
        assertEquals(5, BeadMaterial.entries.size)
        assertEquals(3, SanctuaryAtmosphere.entries.size)

        assertEquals(WorldZone.ZONE_4_DAWN_OASIS, WorldZone.forProgress(SanctuaryAtmosphere.GOLDEN_DAWN.worldProgress))
        assertEquals(WorldZone.ZONE_3_DESERT_BRIDGE, WorldZone.forProgress(SanctuaryAtmosphere.FAJR_SUNRISE.worldProgress))
        assertEquals(WorldZone.ZONE_1_TWILIGHT_COURTYARD, WorldZone.forProgress(SanctuaryAtmosphere.STARLIT_TWILIGHT.worldProgress))
    }
}
