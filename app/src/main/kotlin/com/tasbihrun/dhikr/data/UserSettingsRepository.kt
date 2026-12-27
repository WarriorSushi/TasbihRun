package com.tasbihrun.dhikr.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tasbihrun.dhikr.domain.AppThemeMode
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.BeadPosition
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.MedallionScript
import com.tasbihrun.dhikr.domain.RecitationPace
import com.tasbihrun.dhikr.domain.RobePalette
import com.tasbihrun.dhikr.domain.RunEnvironmentChoice
import com.tasbihrun.dhikr.domain.RunWeatherMood
import com.tasbihrun.dhikr.domain.SanctuaryAtmosphere
import com.tasbihrun.dhikr.domain.TravelerSilhouette
import com.tasbihrun.dhikr.domain.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.tasbihSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tasbih_run_user_settings"
)

/**
 * Offline Preferences DataStore repository persisting every field of [UserSettings].
 */
class UserSettingsRepository(
    private val dataStore: DataStore<Preferences>
) {
    constructor(context: Context) : this(context.applicationContext.tasbihSettingsDataStore)

    val settingsFlow: Flow<UserSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs -> prefs.toUserSettings() }

    suspend fun saveSettings(settings: UserSettings) {
        dataStore.edit { prefs ->
            writeSettingsToPrefs(prefs, settings)
        }
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        dataStore.edit { prefs ->
            val updated = transform(prefs.toUserSettings())
            writeSettingsToPrefs(prefs, updated)
        }
    }

    private fun writeSettingsToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        s: UserSettings
    ) {
        prefs[Keys.THEME_MODE] = s.themeMode.name
        prefs[Keys.BEAD_POSITION] = s.beadPosition.name
        prefs[Keys.BEAD_HORIZONTAL_BIAS] = s.beadHorizontalBias.coerceIn(0.06f, 0.94f)
        prefs[Keys.BEAD_VERTICAL_OFFSET] = s.beadVerticalOffset.coerceIn(0.0f, 1.0f)
        prefs[Keys.BEAD_MATERIAL] = s.beadMaterial.name
        prefs[Keys.TAP_TO_ADVANCE] = s.tapToAdvanceEnabled
        prefs[Keys.TRAVELER_SILHOUETTE] = s.travelerSilhouette.name
        prefs[Keys.ROBE_PALETTE] = s.robePalette.name
        prefs[Keys.PREFERRED_ENVIRONMENT] = s.preferredEnvironment.name
        prefs[Keys.WEATHER_MOOD] = s.weatherMood.name
        prefs[Keys.UI_AND_CARD_SCALE] = s.uiAndCardScale.coerceIn(0.85f, 1.45f)
        prefs[Keys.MEDALLION_SCRIPT] = s.medallionScript.name
        prefs[Keys.SHOW_ENGLISH_MEANING] = s.showEnglishMeaning
        prefs[Keys.RECITATION_PACE] = s.recitationPace.name
        prefs[Keys.ENDLESS_CHOSEN_DHIKR] = s.endlessChosenDhikr.id
        prefs[Keys.SANCTUARY_ATMOSPHERE] = s.sanctuaryAtmosphere.name
        prefs[Keys.SFX_VOLUME] = s.sfxVolume.coerceIn(0f, 1f)
        prefs[Keys.AMBIENCE_VOLUME] = s.ambienceVolume.coerceIn(0f, 1f)
        prefs[Keys.HAPTICS_ENABLED] = s.hapticsEnabled
        prefs[Keys.HAS_COMPLETED_ONBOARDING] = s.hasCompletedOnboarding
        prefs[Keys.HAS_COMPLETED_GUIDED_TOUR] = s.hasCompletedGuidedTour
        prefs[Keys.FIRST_LAUNCH_EPOCH_MILLIS] = s.firstLaunchEpochMillis
        prefs[Keys.LAST_SUPPORT_PROMPT_EPOCH_MILLIS] = s.lastSupportPromptEpochMillis
    }

    suspend fun setBeadPosition(position: BeadPosition) {
        dataStore.edit {
            it[Keys.BEAD_POSITION] = position.name
            it[Keys.BEAD_HORIZONTAL_BIAS] = position.defaultHorizontalBias
        }
    }

    suspend fun setBeadMaterial(material: BeadMaterial) {
        dataStore.edit { it[Keys.BEAD_MATERIAL] = material.name }
    }

    suspend fun setTapToAdvanceEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TAP_TO_ADVANCE] = enabled }
    }

    suspend fun setTravelerSilhouette(silhouette: TravelerSilhouette) {
        dataStore.edit { it[Keys.TRAVELER_SILHOUETTE] = silhouette.name }
    }

    suspend fun setRobePalette(palette: RobePalette) {
        dataStore.edit { it[Keys.ROBE_PALETTE] = palette.name }
    }

    suspend fun setMedallionScript(script: MedallionScript) {
        dataStore.edit { it[Keys.MEDALLION_SCRIPT] = script.name }
    }

    suspend fun setShowEnglishMeaning(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_ENGLISH_MEANING] = show }
    }

    suspend fun setRecitationPace(pace: RecitationPace) {
        dataStore.edit { it[Keys.RECITATION_PACE] = pace.name }
    }

    suspend fun setEndlessChosenDhikr(phrase: DhikrPhrase) {
        dataStore.edit { it[Keys.ENDLESS_CHOSEN_DHIKR] = phrase.id }
    }

    suspend fun setSfxVolume(volume: Float) {
        dataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setAmbienceVolume(volume: Float) {
        dataStore.edit { it[Keys.AMBIENCE_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setHasCompletedOnboarding(completed: Boolean) {
        dataStore.edit { it[Keys.HAS_COMPLETED_ONBOARDING] = completed }
    }

    private fun Preferences.toUserSettings(): UserSettings {
        val defaults = UserSettings()
        val pos = parseEnum(this[Keys.BEAD_POSITION], defaults.beadPosition)
        return UserSettings(
            themeMode = parseEnum(this[Keys.THEME_MODE], defaults.themeMode),
            beadPosition = pos,
            beadHorizontalBias = (this[Keys.BEAD_HORIZONTAL_BIAS] ?: pos.defaultHorizontalBias).coerceIn(0.06f, 0.94f),
            beadVerticalOffset = (this[Keys.BEAD_VERTICAL_OFFSET] ?: defaults.beadVerticalOffset).coerceIn(0.0f, 1.0f),
            beadMaterial = parseEnum(this[Keys.BEAD_MATERIAL], defaults.beadMaterial),
            tapToAdvanceEnabled = this[Keys.TAP_TO_ADVANCE] ?: defaults.tapToAdvanceEnabled,
            travelerSilhouette = parseEnum(this[Keys.TRAVELER_SILHOUETTE], defaults.travelerSilhouette),
            robePalette = parseEnum(this[Keys.ROBE_PALETTE], defaults.robePalette),
            preferredEnvironment = parseEnum(this[Keys.PREFERRED_ENVIRONMENT], defaults.preferredEnvironment),
            weatherMood = parseEnum(this[Keys.WEATHER_MOOD], defaults.weatherMood),
            uiAndCardScale = (this[Keys.UI_AND_CARD_SCALE] ?: defaults.uiAndCardScale).coerceIn(0.85f, 1.45f),
            medallionScript = parseEnum(this[Keys.MEDALLION_SCRIPT], defaults.medallionScript),
            showEnglishMeaning = this[Keys.SHOW_ENGLISH_MEANING] ?: defaults.showEnglishMeaning,
            recitationPace = parseEnum(this[Keys.RECITATION_PACE], defaults.recitationPace),
            endlessChosenDhikr = this[Keys.ENDLESS_CHOSEN_DHIKR]
                ?.let { DhikrPhrase.fromId(it) }
                ?: defaults.endlessChosenDhikr,
            sanctuaryAtmosphere = parseEnum(this[Keys.SANCTUARY_ATMOSPHERE], defaults.sanctuaryAtmosphere),
            sfxVolume = (this[Keys.SFX_VOLUME] ?: defaults.sfxVolume).coerceIn(0f, 1f),
            ambienceVolume = (this[Keys.AMBIENCE_VOLUME] ?: defaults.ambienceVolume).coerceIn(0f, 1f),
            hapticsEnabled = this[Keys.HAPTICS_ENABLED] ?: defaults.hapticsEnabled,
            hasCompletedOnboarding = this[Keys.HAS_COMPLETED_ONBOARDING] ?: defaults.hasCompletedOnboarding,
            hasCompletedGuidedTour = this[Keys.HAS_COMPLETED_GUIDED_TOUR] ?: defaults.hasCompletedGuidedTour,
            firstLaunchEpochMillis = this[Keys.FIRST_LAUNCH_EPOCH_MILLIS] ?: defaults.firstLaunchEpochMillis,
            lastSupportPromptEpochMillis = this[Keys.LAST_SUPPORT_PROMPT_EPOCH_MILLIS] ?: defaults.lastSupportPromptEpochMillis
        )
    }

    private inline fun <reified E : Enum<E>> parseEnum(raw: String?, fallback: E): E {
        if (raw.isNullOrBlank()) return fallback
        return enumValues<E>().firstOrNull { it.name == raw } ?: fallback
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val BEAD_POSITION = stringPreferencesKey("bead_position")
        val BEAD_HORIZONTAL_BIAS = floatPreferencesKey("bead_horizontal_bias")
        val BEAD_VERTICAL_OFFSET = floatPreferencesKey("bead_vertical_offset")
        val BEAD_MATERIAL = stringPreferencesKey("bead_material")
        val TAP_TO_ADVANCE = booleanPreferencesKey("tap_to_advance_enabled")
        val TRAVELER_SILHOUETTE = stringPreferencesKey("traveler_silhouette")
        val ROBE_PALETTE = stringPreferencesKey("robe_palette")
        val PREFERRED_ENVIRONMENT = stringPreferencesKey("preferred_environment")
        val WEATHER_MOOD = stringPreferencesKey("weather_mood")
        val UI_AND_CARD_SCALE = floatPreferencesKey("ui_and_card_scale")
        val MEDALLION_SCRIPT = stringPreferencesKey("medallion_script")
        val SHOW_ENGLISH_MEANING = booleanPreferencesKey("show_english_meaning")
        val RECITATION_PACE = stringPreferencesKey("recitation_pace")
        val ENDLESS_CHOSEN_DHIKR = stringPreferencesKey("endless_chosen_dhikr")
        val SANCTUARY_ATMOSPHERE = stringPreferencesKey("sanctuary_atmosphere")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val HAS_COMPLETED_GUIDED_TOUR = booleanPreferencesKey("has_completed_guided_tour")
        val FIRST_LAUNCH_EPOCH_MILLIS = longPreferencesKey("first_launch_epoch_millis")
        val LAST_SUPPORT_PROMPT_EPOCH_MILLIS = longPreferencesKey("last_support_prompt_epoch_millis")
    }
}
