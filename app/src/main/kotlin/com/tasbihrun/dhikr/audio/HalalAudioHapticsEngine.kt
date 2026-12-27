package com.tasbihrun.dhikr.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.tasbihrun.dhikr.R
import com.tasbihrun.dhikr.domain.BeadMaterial
import com.tasbihrun.dhikr.domain.WorldZone
import kotlin.random.Random

/**
 * Strictly Halal Tactile Foley Audio & Layered Haptics Engine.
 *
 * Zero musical instruments: only natural CC0 wood/stone/ceramic tasbih bead clicks,
 * soft cloth leap whoosh, gentle air breath shimmer, courtyard water fountain trickle,
 * and calm Fajr desert breeze.
 */
class HalalAudioHapticsEngine(context: Context) {

    companion object {
        private const val TAG = "HalalAudioHaptics"
    }

    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val beadSoundIds = mutableMapOf<BeadMaterial, Int>()
    private var jumpSoundId: Int = 0
    private var medallionSoundId: Int = 0
    private var milestoneSoundId: Int = 0

    private var courtyardPlayer: MediaPlayer? = null
    private var desertPlayer: MediaPlayer? = null
    private var activeAmbienceZone: WorldZone = WorldZone.ZONE_1_TWILIGHT_COURTYARD
    private var ambienceRequestedActive: Boolean = false

    private var sfxVolume: Float = 0.85f
    private var ambienceVolume: Float = 0.55f
    private var hapticsEnabled: Boolean = true
    private var lastDragTickMillis: Long = 0L

    init {
        loadSoundPoolAssets()
    }

    private fun loadSoundPoolAssets() {
        runCatching {
            beadSoundIds[BeadMaterial.DARK_JADE_BRASS] = soundPool.load(appContext, R.raw.bead_click_jade, 1)
            beadSoundIds[BeadMaterial.OLIVE_WOOD] = soundPool.load(appContext, R.raw.bead_click_wood, 1)
            beadSoundIds[BeadMaterial.MATTE_OBSIDIAN] = soundPool.load(appContext, R.raw.bead_click_obsidian, 1)
            beadSoundIds[BeadMaterial.PEARL_CERAMIC] = soundPool.load(appContext, R.raw.bead_click_pearl, 1)
            beadSoundIds[BeadMaterial.WARM_AMBER] = soundPool.load(appContext, R.raw.bead_click_amber, 1)
            jumpSoundId = soundPool.load(appContext, R.raw.jump_soft_cloth, 1)
            medallionSoundId = soundPool.load(appContext, R.raw.medallion_breath_shimmer, 1)
            milestoneSoundId = soundPool.load(appContext, R.raw.milestone_double_detent, 1)
        }.onFailure {
            Log.w(TAG, "SoundPool init warning: ${it.message}")
        }
    }

    fun updateSettings(sfxVolume: Float, ambienceVolume: Float, hapticsEnabled: Boolean) {
        this.sfxVolume = sfxVolume.coerceIn(0f, 1f)
        this.ambienceVolume = ambienceVolume.coerceIn(0f, 1f)
        this.hapticsEnabled = hapticsEnabled
        syncAmbiencePlayers()
    }

    fun onBeadDragTick(dragFraction: Float) {
        if (!hapticsEnabled) return
        val now = System.currentTimeMillis()
        if (now - lastDragTickMillis < 45L) return
        lastDragTickMillis = now

        val amp = (28 + (dragFraction.coerceIn(0f, 1f) * 32)).toInt().coerceIn(20, 72)
        vibrateMicroTick(amp)
    }

    fun onBeadAdvanced(material: BeadMaterial) {
        if (sfxVolume > 0.01f) {
            val sid = beadSoundIds[material] ?: beadSoundIds[BeadMaterial.DARK_JADE_BRASS] ?: 0
            if (sid != 0) {
                // Subtle ±4% acoustic rate variation so 100 natural wooden/stone beads never sound mechanical
                val rate = 0.96f + Random.nextFloat() * 0.08f
                soundPool.play(sid, sfxVolume, sfxVolume, 1, 0, rate)
            }
        }
        if (hapticsEnabled) {
            vibrateWoodyDetent()
        }
    }

    fun onRunnerLeap() {
        if (sfxVolume > 0.01f && jumpSoundId != 0) {
            val vol = (sfxVolume * 0.65f).coerceIn(0f, 1f)
            val rate = 0.95f + Random.nextFloat() * 0.10f
            soundPool.play(jumpSoundId, vol, vol, 1, 0, rate)
        }
    }

    fun onMedallionCollected(isMilestone: Boolean) {
        if (sfxVolume > 0.01f) {
            if (medallionSoundId != 0) {
                val vol = (sfxVolume * 0.58f).coerceIn(0f, 1f)
                soundPool.play(medallionSoundId, vol, vol, 1, 0, 1.0f)
            }
            if (isMilestone && milestoneSoundId != 0) {
                soundPool.play(milestoneSoundId, sfxVolume, sfxVolume, 2, 0, 1.0f)
            }
        }
        if (hapticsEnabled) {
            if (isMilestone) {
                vibrateMilestoneDoublePulse()
            } else {
                vibrateMedallionShimmer()
            }
        }
    }

    fun setAmbienceZone(zone: WorldZone, active: Boolean) {
        activeAmbienceZone = zone
        ambienceRequestedActive = active
        syncAmbiencePlayers()
    }

    fun pauseAll() {
        runCatching {
            courtyardPlayer?.takeIf { it.isPlaying }?.pause()
            desertPlayer?.takeIf { it.isPlaying }?.pause()
        }
    }

    fun resumeAmbienceIfActive() {
        if (ambienceRequestedActive) {
            syncAmbiencePlayers()
        }
    }

    private fun syncAmbiencePlayers() {
        if (!ambienceRequestedActive || ambienceVolume <= 0.01f) {
            pauseAll()
            return
        }

        val wantDesert = activeAmbienceZone == WorldZone.ZONE_3_DESERT_BRIDGE
        ensurePlayersCreated()

        val waterGain = if (wantDesert) ambienceVolume * 0.12f else ambienceVolume * 0.65f
        val breezeGain = if (wantDesert) ambienceVolume * 0.65f else ambienceVolume * 0.18f

        runCatching {
            courtyardPlayer?.let { p ->
                p.setVolume(waterGain, waterGain)
                if (!p.isPlaying) p.start()
            }
            desertPlayer?.let { p ->
                p.setVolume(breezeGain, breezeGain)
                if (!p.isPlaying) p.start()
            }
        }.onFailure {
            Log.w(TAG, "Ambience sync warning: ${it.message}")
        }
    }

    private fun ensurePlayersCreated() {
        if (courtyardPlayer == null) {
            courtyardPlayer = runCatching {
                MediaPlayer.create(appContext, R.raw.ambience_courtyard_water)?.apply {
                    isLooping = true
                }
            }.getOrNull()
        }
        if (desertPlayer == null) {
            desertPlayer = runCatching {
                MediaPlayer.create(appContext, R.raw.ambience_desert_breeze)?.apply {
                    isLooping = true
                }
            }.getOrNull()
        }
    }

    // --- Layered Tactile Haptics (Min SDK 26 -> API 31+ Composition support) ---

    private fun vibrateMicroTick(amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vib.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, (amplitude / 255f).coerceIn(0.15f, 0.4f))
                        .compose()
                )
            } else {
                vib.vibrate(VibrationEffect.createOneShot(10L, amplitude))
            }
        }
    }

    private fun vibrateWoodyDetent() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vib.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                        .compose()
                )
            } else {
                vib.vibrate(VibrationEffect.createOneShot(22L, 170))
            }
        }
    }

    private fun vibrateMedallionShimmer() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vib.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.50f)
                        .compose()
                )
            } else {
                vib.vibrate(VibrationEffect.createOneShot(18L, 105))
            }
        }
    }

    private fun vibrateMilestoneDoublePulse() {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vib.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.85f)
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f, 95)
                        .compose()
                )
            } else {
                vib.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0L, 32L, 75L, 42L),
                        intArrayOf(0, 175, 0, 215),
                        -1
                    )
                )
            }
        }
    }

    fun release() {
        pauseAll()
        runCatching { courtyardPlayer?.release() }
        runCatching { desertPlayer?.release() }
        courtyardPlayer = null
        desertPlayer = null
        runCatching { soundPool.release() }
    }
}
