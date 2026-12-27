package com.tasbihrun.dhikr

import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.UserSettings
import com.tasbihrun.dhikr.domain.WorldZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserSettingsAndSupportCadenceTest {

    @Test
    fun defaultSettings_enableTapToAdvanceAndGuidedTourOnFirstOpen() {
        val defaults = UserSettings()
        assertTrue("Tap-to-advance should be enabled out of the box for intuitive first touch", defaults.tapToAdvanceEnabled)
        assertFalse(defaults.hasCompletedOnboarding)
        assertFalse(defaults.hasCompletedGuidedTour)
        assertEquals(SanctuaryAtmosphere.GOLDEN_DAWN, defaults.sanctuaryAtmosphere)
        assertEquals(0L, defaults.firstLaunchEpochMillis)
        assertEquals(0L, defaults.lastSupportPromptEpochMillis)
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
