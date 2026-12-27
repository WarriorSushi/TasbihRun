package com.tasbihrun.dhikr.engine

import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.Texture
import com.google.android.filament.View
import com.tasbihrun.dhikr.domain.WorldZone
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Physically-based 4-Zone Twilight-to-Dawn sky, prefiltered IBL cubemap reflections,
 * directional sun/moon shadows, warm fill rim-light, pooled brass lantern point lights,
 * and atmospheric perspective / Istighfar clearing mist.
 */
class ProceduralSkyAndLighting(
    private val engine: Engine,
    private val scene: Scene
) {
    private data class ZoneSkyPreset(
        val zenithRgb: FloatArray,
        val midSkyRgb: FloatArray,
        val horizonRgb: FloatArray,
        val groundBounceRgb: FloatArray,
        val starDensity: Float,
        val sunDir: FloatArray, // Normalized direction FROM sky source TOWARDS scene (LightManager convention)
        val sunDiscColor: FloatArray,
        val sunDiscStrength: Float,
        val sunLux: Float,
        val iblIntensity: Float,
        val lanternIntensityCandela: Float,
        val fogColor: FloatArray,
        val fogDensity: Float
    )

    private val presets = arrayOf(
        // Zone 1 (0–25%): Moonlit Twilight Reflecting Courtyard — dramatic raking moon-gold shadows + mirror pools!
        ZoneSkyPreset(
            zenithRgb = floatArrayOf(0.06f, 0.10f, 0.25f),
            midSkyRgb = floatArrayOf(0.20f, 0.21f, 0.40f),
            horizonRgb = floatArrayOf(0.58f, 0.42f, 0.48f),
            groundBounceRgb = floatArrayOf(0.40f, 0.34f, 0.28f),
            starDensity = 1.25f,
            sunDir = normalize(0.62f, -0.50f, 0.60f),
            sunDiscColor = floatArrayOf(0.95f, 0.88f, 0.80f),
            sunDiscStrength = 0.25f,
            sunLux = 82_000f,
            iblIntensity = 21_000f,
            lanternIntensityCandela = 3_400f,
            fogColor = floatArrayOf(0.32f, 0.28f, 0.44f),
            fogDensity = 0.0044f
        ),
        // Preset 1 (Zone 2: Wildflower & Olive Meadow, 52–76%): Warm golden-peach morning sky over rolling green hills & terracotta path!
        ZoneSkyPreset(
            zenithRgb = floatArrayOf(0.28f, 0.48f, 0.74f),
            midSkyRgb = floatArrayOf(0.76f, 0.74f, 0.80f),
            horizonRgb = floatArrayOf(0.98f, 0.86f, 0.68f),
            groundBounceRgb = floatArrayOf(0.56f, 0.52f, 0.40f),
            starDensity = 0.0f,
            sunDir = normalize(-0.62f, -0.44f, 0.65f),
            sunDiscColor = floatArrayOf(1.00f, 0.94f, 0.78f),
            sunDiscStrength = 2.0f,
            sunLux = 116_000f,
            iblIntensity = 29_000f,
            lanternIntensityCandela = 180f,
            fogColor = floatArrayOf(0.92f, 0.84f, 0.70f),
            fogDensity = 0.0020f
        ),
        // Zone 3 (55–80%): Open Desert Arch Causeway — dramatic long golden sunrise shadows across sandstone!
        ZoneSkyPreset(
            zenithRgb = floatArrayOf(0.45f, 0.38f, 0.58f),
            midSkyRgb = floatArrayOf(0.92f, 0.63f, 0.44f),
            horizonRgb = floatArrayOf(1.00f, 0.90f, 0.64f),
            groundBounceRgb = floatArrayOf(0.58f, 0.44f, 0.28f),
            starDensity = 0.0f,
            sunDir = normalize(-0.68f, -0.34f, 0.65f),
            sunDiscColor = floatArrayOf(1.00f, 0.92f, 0.70f),
            sunDiscStrength = 3.2f,
            sunLux = 114_000f,
            iblIntensity = 28_000f,
            lanternIntensityCandela = 320f,
            fogColor = floatArrayOf(0.96f, 0.75f, 0.54f),
            fogDensity = 0.0024f
        ),
        // Zone 4 (80–100%): Golden Dawn Oasis Sanctuary Finale — dappled palm & arch shadows over bright ivory marble!
        ZoneSkyPreset(
            zenithRgb = floatArrayOf(0.30f, 0.55f, 0.80f),
            midSkyRgb = floatArrayOf(0.74f, 0.82f, 0.86f),
            horizonRgb = floatArrayOf(1.00f, 0.92f, 0.72f),
            groundBounceRgb = floatArrayOf(0.62f, 0.54f, 0.42f),
            starDensity = 0.0f,
            sunDir = normalize(-0.58f, -0.48f, 0.66f),
            sunDiscColor = floatArrayOf(1.00f, 0.96f, 0.82f),
            sunDiscStrength = 2.4f,
            sunLux = 124_000f,
            iblIntensity = 32_000f,
            lanternIntensityCandela = 220f,
            fogColor = floatArrayOf(0.94f, 0.88f, 0.74f),
            fogDensity = 0.0018f
        )
    )

    private val skyCubemaps = arrayOfNulls<Texture>(4)
    private val iblCubemaps = arrayOfNulls<Texture>(4)
    private val skyboxes = arrayOfNulls<Skybox>(4)
    private val indirectLights = arrayOfNulls<IndirectLight>(4)

    private var activeZoneIndex = -1
    private val sunLightEntity: Int = EntityManager.get().create()
    private val backFillLightEntity: Int = EntityManager.get().create()
    private val medallionLightEntity: Int = EntityManager.get().create()
    private val lanternLightEntities = IntArray(8) { EntityManager.get().create() }

    init {
        buildZoneCubemaps()
        buildLights()
        applyAtmosphere(worldProgress = 0.0f, mistFactor = 0.0f, view = null, runnerZ = 0f, medallionZ = null)
    }

    private fun buildZoneCubemaps() {
        val skySize = 256
        val skyBytesPerFace = skySize * skySize * 4
        val skyFaceOffsets = IntArray(6) { it * skyBytesPerFace }

        val iblSize = 64
        val iblBytesPerFace = iblSize * iblSize * 3 * 4 // RGB FLOAT32 per pixel
        val iblFaceOffsets = IntArray(6) { it * iblBytesPerFace }

        for (z in 0 until 4) {
            val preset = presets[z]
            val skyBuf = generateSkyCubemapUbyte(skySize, preset)
            val iblBuf = generateIblCubemapFloat(iblSize, preset)

            val skyTex = Texture.Builder()
                .width(skySize)
                .height(skySize)
                .levels(1)
                .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
                .format(Texture.InternalFormat.SRGB8_A8)
                .build(engine)

            val skyPbd = Texture.PixelBufferDescriptor(
                skyBuf,
                Texture.Format.RGBA,
                Texture.Type.UBYTE
            )
            @Suppress("DEPRECATION")
            skyTex.setImage(engine, 0, skyPbd, skyFaceOffsets)

            val iblTex = Texture.Builder()
                .width(iblSize)
                .height(iblSize)
                .levels(7)
                .sampler(Texture.Sampler.SAMPLER_CUBEMAP)
                .format(Texture.InternalFormat.R11F_G11F_B10F)
                .build(engine)

            val iblPbd = Texture.PixelBufferDescriptor(
                iblBuf,
                Texture.Format.RGB,
                Texture.Type.FLOAT
            )
            iblTex.generatePrefilterMipmap(engine, iblPbd, iblFaceOffsets, null)

            val sh = computeSimpleSh3(preset)

            skyCubemaps[z] = skyTex
            iblCubemaps[z] = iblTex
            skyboxes[z] = Skybox.Builder()
                .environment(skyTex)
                .showSun(false)
                .build(engine)
            indirectLights[z] = IndirectLight.Builder()
                .reflections(iblTex)
                .irradiance(3, sh)
                .intensity(preset.iblIntensity)
                .build(engine)
        }
    }

    private fun evalSkyRgb(dx: Float, dy: Float, dz: Float, preset: ZoneSkyPreset, includeStars: Boolean): FloatArray {
        val toSunX = -preset.sunDir[0]
        val toSunY = -preset.sunDir[1]
        val toSunZ = -preset.sunDir[2]

        var r: Float
        var g: Float
        var b: Float

        if (dy >= 0f) {
            val tMid = min(1f, dy / 0.18f).pow(0.75f)
            val tZen = max(0f, (dy - 0.14f) / 0.38f).coerceIn(0f, 1f).pow(0.85f)
            r = lerp(preset.horizonRgb[0], preset.midSkyRgb[0], tMid)
            g = lerp(preset.horizonRgb[1], preset.midSkyRgb[1], tMid)
            b = lerp(preset.horizonRgb[2], preset.midSkyRgb[2], tMid)

            r = lerp(r, preset.zenithRgb[0], tZen)
            g = lerp(g, preset.zenithRgb[1], tZen)
            b = lerp(b, preset.zenithRgb[2], tZen)

            val sunDot = max(0f, dx * toSunX + dy * toSunY + dz * toSunZ)
            val halo = sunDot.pow(10f) * (0.35f * preset.sunDiscStrength)
            val disc = sunDot.pow(220f) * (0.95f * preset.sunDiscStrength)
            r += preset.sunDiscColor[0] * (halo + disc)
            g += preset.sunDiscColor[1] * (halo + disc)
            b += preset.sunDiscColor[2] * (halo + disc)

            // Keep skybox cubemap velvet-smooth (crisp sub-pixel twinkling twilight stars are rendered sharply in HUD sky layer)
        } else {
            val downT = min(1f, -dy / 0.45f)
            r = lerp(preset.horizonRgb[0] * 0.85f, preset.groundBounceRgb[0], downT)
            g = lerp(preset.horizonRgb[1] * 0.85f, preset.groundBounceRgb[1], downT)
            b = lerp(preset.horizonRgb[2] * 0.85f, preset.groundBounceRgb[2], downT)
        }
        return floatArrayOf(r, g, b)
    }

    private fun generateSkyCubemapUbyte(size: Int, preset: ZoneSkyPreset): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 4 * 6).order(ByteOrder.nativeOrder())
        for (face in 0 until 6) {
            for (py in 0 until size) {
                val v = 1.0f - 2.0f * (py + 0.5f) / size
                for (px in 0 until size) {
                    val u = 2.0f * (px + 0.5f) / size - 1.0f
                    val dir = cubeFaceDirection(face, u, v)
                    val rgb = evalSkyRgb(dir[0], dir[1], dir[2], preset, includeStars = true)
                    buf.put(toSrgbByte(rgb[0]))
                    buf.put(toSrgbByte(rgb[1]))
                    buf.put(toSrgbByte(rgb[2]))
                    buf.put(0xFF.toByte())
                }
            }
        }
        buf.rewind()
        return buf
    }

    private fun generateIblCubemapFloat(size: Int, preset: ZoneSkyPreset): ByteBuffer {
        val buf = ByteBuffer.allocateDirect(size * size * 3 * 4 * 6).order(ByteOrder.nativeOrder())
        val fb = buf.asFloatBuffer()
        for (face in 0 until 6) {
            for (py in 0 until size) {
                val v = 1.0f - 2.0f * (py + 0.5f) / size
                for (px in 0 until size) {
                    val u = 2.0f * (px + 0.5f) / size - 1.0f
                    val dir = cubeFaceDirection(face, u, v)
                    val rgb = evalSkyRgb(dir[0], dir[1], dir[2], preset, includeStars = false)
                    // Convert approximate display sRGB to linear HDR radiance
                    fb.put(max(0f, rgb[0]).pow(2.2f))
                    fb.put(max(0f, rgb[1]).pow(2.2f))
                    fb.put(max(0f, rgb[2]).pow(2.2f))
                }
            }
        }
        buf.rewind()
        return buf
    }

    private fun computeSimpleSh3(p: ZoneSkyPreset): FloatArray {
        // 9 RGB coefficients (27 floats) approximating vertical sky-ground irradiance + horizon sun warmth
        val avgR = (p.zenithRgb[0] * 0.35f + p.horizonRgb[0] * 0.45f + p.groundBounceRgb[0] * 0.20f)
        val avgG = (p.zenithRgb[1] * 0.35f + p.horizonRgb[1] * 0.45f + p.groundBounceRgb[1] * 0.20f)
        val avgB = (p.zenithRgb[2] * 0.35f + p.horizonRgb[2] * 0.45f + p.groundBounceRgb[2] * 0.20f)

        val yDiffR = (p.zenithRgb[0] - p.groundBounceRgb[0]) * 0.25f
        val yDiffG = (p.zenithRgb[1] - p.groundBounceRgb[1]) * 0.25f
        val yDiffB = (p.zenithRgb[2] - p.groundBounceRgb[2]) * 0.25f

        val sh = FloatArray(27)
        // Band 0 (L00)
        sh[0] = avgR; sh[1] = avgG; sh[2] = avgB
        // Band 1: L1-1 (y), L10 (z), L11 (x)
        sh[3] = yDiffR; sh[4] = yDiffG; sh[5] = yDiffB
        sh[6] = -p.horizonRgb[0] * 0.14f; sh[7] = -p.horizonRgb[1] * 0.14f; sh[8] = -p.horizonRgb[2] * 0.14f
        return sh
    }

    private fun buildLights() {
        val shadowOptions = LightManager.ShadowOptions().apply {
            mapSize = 2048
            shadowCascades = 2
            shadowFar = 64.0f
            stable = true
            normalBias = 0.35f
            screenSpaceContactShadows = true
            stepCount = 8
        }
        LightManager.Builder(LightManager.Type.SUN)
            .color(0.98f, 0.90f, 0.78f)
            .intensity(82_000f)
            .direction(presets[0].sunDir[0], presets[0].sunDir[1], presets[0].sunDir[2])
            .castShadows(true)
            .shadowOptions(shadowOptions)
            .sunAngularRadius(1.1f)
            .sunHaloSize(10.0f)
            .sunHaloFalloff(80.0f)
            .build(engine, sunLightEntity)
        scene.addEntity(sunLightEntity)

        // Subtle warm rim-light from behind camera (kept intentionally restrained so directional shadows stay crisp & dramatic!)
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(1.0f, 0.90f, 0.76f)
            .intensity(9_500f)
            .direction(0.12f, -0.44f, -0.89f)
            .castShadows(false)
            .build(engine, backFillLightEntity)
        scene.addEntity(backFillLightEntity)

        // Radiant golden point light right at the floating Dhikr Medallion casting warm light onto the marble below!
        LightManager.Builder(LightManager.Type.POINT)
            .color(1.0f, 0.82f, 0.40f)
            .intensityCandela(4_400f)
            .falloff(9.5f)
            .position(0f, 1.85f, -4.8f)
            .castShadows(false)
            .build(engine, medallionLightEntity)
        scene.addEntity(medallionLightEntity)

        // 8 pooled warm golden brass lantern point lights flanking the courtyard walkway right under wrought brackets
        for (i in lanternLightEntities.indices) {
            val side = if (i % 2 == 0) -3.35f else 3.35f
            val zPos = -(i / 2) * 12.0f
            LightManager.Builder(LightManager.Type.POINT)
                .color(1.0f, 0.76f, 0.36f)
                .intensityCandela(2_400f)
                .falloff(11.5f)
                .position(side, 3.55f, zPos)
                .castShadows(false)
                .build(engine, lanternLightEntities[i])
            scene.addEntity(lanternLightEntities[i])
        }
    }

    /**
     * Smoothly updates skybox, IBL intensity, directional sun angle/color, pooled lantern positions,
     * and atmospheric mist/fog for any progress [0..1].
     */
    fun applyAtmosphere(
        worldProgress: Float,
        mistFactor: Float,
        view: View?,
        runnerZ: Float,
        medallionX: Float = 0f,
        medallionZ: Float? = null,
        collectFlash: Float = 0f
    ) {
        val p = worldProgress.coerceIn(0f, 1f)
        val zone = WorldZone.forProgress(p)
        if (zone.index != activeZoneIndex) {
            activeZoneIndex = zone.index
            scene.skybox = skyboxes[zone.index]
            scene.indirectLight = indirectLights[zone.index]
        }

        // Smooth segment interpolation matching WorldZone order:
        // 0: Courtyard (0..0.22) -> 2: Open Desert (0.22..0.52) -> 1: Olive Meadow (0.52..0.76) -> 3: Dawn Oasis (0.76..1.00)
        val (idxA, idxB, t) = when {
            p < 0.22f -> Triple(0, 2, ((p - 0.12f) / 0.16f).coerceIn(0f, 1f))
            p < 0.52f -> Triple(2, 1, ((p - 0.40f) / 0.18f).coerceIn(0f, 1f))
            p < 0.76f -> Triple(1, 3, ((p - 0.64f) / 0.16f).coerceIn(0f, 1f))
            else -> Triple(3, 3, 0f)
        }
        val a = presets[idxA]
        val b = presets[idxB]

        val lm = engine.lightManager
        val sunInst = lm.getInstance(sunLightEntity)
        if (sunInst != 0) {
            val dir = normalize(
                lerp(a.sunDir[0], b.sunDir[0], t),
                lerp(a.sunDir[1], b.sunDir[1], t),
                lerp(a.sunDir[2], b.sunDir[2], t)
            )
            lm.setDirection(sunInst, dir[0], dir[1], dir[2])
            val linColor = Colors.toLinear(
                Colors.RgbType.SRGB,
                lerp(a.sunDiscColor[0], b.sunDiscColor[0], t),
                lerp(a.sunDiscColor[1], b.sunDiscColor[1], t),
                lerp(a.sunDiscColor[2], b.sunDiscColor[2], t)
            )
            lm.setColor(sunInst, linColor[0], linColor[1], linColor[2])
            val sunLux = lerp(a.sunLux, b.sunLux, t) * (1f - 0.35f * mistFactor.coerceIn(0f, 1f))
            lm.setIntensity(sunInst, sunLux)
        }

        indirectLights[zone.index]?.intensity = lerp(a.iblIntensity, b.iblIntensity, t)

        // Position the radiant medallion floor-glow point light directly at the active medallion (+ collect wave pulse!)
        val medInst = lm.getInstance(medallionLightEntity)
        if (medInst != 0) {
            if (medallionZ != null) {
                lm.setPosition(medInst, medallionX, 1.95f, medallionZ)
                lm.setIntensityCandela(medInst, 6_200f + collectFlash * 11_000f)
            } else {
                lm.setIntensityCandela(medInst, 0f)
            }
        }

        // Move the 8 warm brass lantern point lights alongside the 4 nearest bays ahead of runnerZ
        val lanternCandela = lerp(a.lanternIntensityCandela, b.lanternIntensityCandela, t) * (1f + collectFlash * 0.65f)
        val baseBayIndex = kotlin.math.floor(runnerZ / 12.0f).toInt()
        for (i in lanternLightEntities.indices) {
            val inst = lm.getInstance(lanternLightEntities[i])
            if (inst != 0) {
                val side = if (i % 2 == 0) -3.35f else 3.35f
                val bayOffset = i / 2 // 0, 1, 2, 3 bays ahead (in -Z)
                val bayCenterZ = (baseBayIndex - bayOffset) * 12.0f
                lm.setPosition(inst, side, 3.55f, bayCenterZ)
                lm.setIntensityCandela(inst, lanternCandela)
            }
        }

        if (view != null) {
            val fog = view.fogOptions
            fog.enabled = true
            val mist = mistFactor.coerceIn(0f, 1f)
            // Blend zone horizon haze with cool indigo night-mist when Istighfar mistFactor > 0
            val fogR = lerp(lerp(a.fogColor[0], b.fogColor[0], t), 0.22f, mist * 0.65f)
            val fogG = lerp(lerp(a.fogColor[1], b.fogColor[1], t), 0.24f, mist * 0.65f)
            val fogB = lerp(lerp(a.fogColor[2], b.fogColor[2], t), 0.38f, mist * 0.65f)
            fog.color = Colors.toLinear(Colors.RgbType.SRGB, fogR, fogG, fogB)
            // Height-based ground horizon haze keeps upper sky, crescent moon, rising sun & domes crystal-clear!
            fog.distance = lerp(42.0f, 8.0f, mist)
            fog.density = lerp(lerp(a.fogDensity, b.fogDensity, t) * 0.72f, 0.028f, mist)
            fog.maximumOpacity = lerp(0.46f, 0.90f, mist)
            fog.height = lerp(2.2f, 0.0f, mist)
            fog.heightFalloff = lerp(0.24f, 0.05f, mist)
            view.fogOptions = fog
        }
    }

    fun destroy() {
        scene.skybox = null
        scene.indirectLight = null
        scene.removeEntity(sunLightEntity)
        scene.removeEntity(backFillLightEntity)
        scene.removeEntity(medallionLightEntity)
        engine.destroyEntity(sunLightEntity)
        engine.destroyEntity(backFillLightEntity)
        engine.destroyEntity(medallionLightEntity)
        EntityManager.get().destroy(sunLightEntity)
        EntityManager.get().destroy(backFillLightEntity)
        EntityManager.get().destroy(medallionLightEntity)

        for (e in lanternLightEntities) {
            scene.removeEntity(e)
            engine.destroyEntity(e)
            EntityManager.get().destroy(e)
        }
        skyboxes.filterNotNull().forEach { engine.destroySkybox(it) }
        indirectLights.filterNotNull().forEach { engine.destroyIndirectLight(it) }
        skyCubemaps.filterNotNull().forEach { engine.destroyTexture(it) }
        iblCubemaps.filterNotNull().forEach { engine.destroyTexture(it) }
    }

    companion object {
        private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

        private fun normalize(x: Float, y: Float, z: Float): FloatArray {
            val len = max(1e-5f, sqrt(x * x + y * y + z * z))
            return floatArrayOf(x / len, y / len, z / len)
        }

        private fun cubeFaceDirection(face: Int, u: Float, v: Float): FloatArray = when (face) {
            0 -> normalize(1f, v, -u)   // +X
            1 -> normalize(-1f, v, u)   // -X
            2 -> normalize(u, 1f, -v)   // +Y
            3 -> normalize(u, -1f, v)   // -Y
            4 -> normalize(u, v, 1f)    // +Z
            else -> normalize(-u, v, -1f) // -Z
        }

        private fun starNoise(x: Float, y: Float, z: Float): Float {
            val qx = (x * 680f).toInt()
            val qy = (y * 680f).toInt()
            val qz = (z * 680f).toInt()
            var n = qx * 374761393 + qy * 668265263 + qz * 1274126177
            n = (n xor (n ushr 13)) * 1274126177
            n = n xor (n ushr 16)
            return (n and 0x7FFFFFFF).toFloat() / Int.MAX_VALUE.toFloat()
        }

        private fun toSrgbByte(linearOrDisplay: Float): Byte {
            val c = linearOrDisplay.coerceIn(0f, 1f)
            return (c * 255f + 0.5f).toInt().coerceIn(0, 255).toByte()
        }
    }
}
