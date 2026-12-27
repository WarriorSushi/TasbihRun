package com.tasbihrun.dhikr.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.Matrix
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.VertexBuffer
import com.google.android.filament.filamat.MaterialBuilder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Rich, Living 3D Sky & Serene Dynamic Weather System (Depth-tested cleanly BEHIND arches & domes!):
 *
 * 1. Luminous Crescent Moon (Hilal) with soft radial moonbeam halo — rises/glows over twilight Zones 1-2
 *    and gracefully fades as Fajr sunrise breaks in Zones 3-4.
 * 2. 40 crisp 3D sky stars that asynchronously twinkle and naturally come & go (and veil softly behind clouds).
 * 3. 10 layered custom-painted billowing clouds drifting serenely across the sky, tinted dynamically
 *    from moonlit silver-indigo -> rose-lavender -> warm apricot -> sunlit dawn ivory!
 * 4. Rich rotating weather moods (~38s gentle cycles):
 *    - Clear Starry Moonlit Night / Crisp Dawn
 *    - Passing Luminous Cloud Veil (clouds thicken & drift gracefully across the moon)
 *    - Soft Celestial Breeze & Diagonal Crepuscular Light Shafts / Gentle Dew Drizzle (comes & goes organically!)
 * 5. Occasional peaceful shooting star streaking gently across the high starry sky!
 */
class LivingSkyWeatherEngine(
    private val engine: Engine,
    private val scene: Scene
) {
    private val quadVb: VertexBuffer
    private val quadIb: IndexBuffer
    private val alphaTexMaterial: Material
    private val addTexMaterial: Material
    private val sampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    )

    private val moonTexture: Texture
    private val sunOrbTexture: Texture
    private val cloudTexture: Texture
    private val starTexture: Texture
    private val rainStreakTexture: Texture

    // Crescent Moon entity & Rising Fajr Sun Orb entity
    private val moonEntity: Int = EntityManager.get().create()
    private val moonMat: MaterialInstance
    private val sunOrbEntity: Int = EntityManager.get().create()
    private val sunOrbMat: MaterialInstance

    // 40 3D twinkling stars that organically come and go
    private val starCount = 40
    private val starEntities = IntArray(starCount) { EntityManager.get().create() }
    private val starMats = Array<MaterialInstance?>(starCount) { null }
    private val starX = FloatArray(starCount)
    private val starY = FloatArray(starCount)
    private val starPhase = FloatArray(starCount)
    private val starSpeed = FloatArray(starCount)
    private val starSize = FloatArray(starCount)

    // 10 layered drifting clouds
    private val cloudCount = 10
    private val cloudEntities = IntArray(cloudCount) { EntityManager.get().create() }
    private val cloudMats = Array<MaterialInstance?>(cloudCount) { null }
    private val cloudBaseX = FloatArray(cloudCount)
    private val cloudBaseY = FloatArray(cloudCount)
    private val cloudDepth = FloatArray(cloudCount)
    private val cloudSpeed = FloatArray(cloudCount)
    private val cloudWidth = FloatArray(cloudCount)
    private val cloudHeight = FloatArray(cloudCount)

    // Shooting star entity
    private val meteorEntity: Int = EntityManager.get().create()
    private val meteorMat: MaterialInstance

    // Gentle passing weather drizzle / cool twilight dew streaks (14 subtle streaks that come & go!)
    private val rainCount = 14
    private val rainEntities = IntArray(rainCount) { EntityManager.get().create() }
    private val rainMat: MaterialInstance
    private var rainVisible = false

    private val tmpMat = FloatArray(16)

    init {
        MaterialBuilder.init()

        val alphaPkg = MaterialBuilder()
            .name("SkyAlphaBillboard")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.TRANSPARENT)
            .doubleSided(true)
            .depthWrite(false)
            .flipUV(false)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .samplerParameter(
                MaterialBuilder.SamplerType.SAMPLER_2D,
                MaterialBuilder.SamplerFormat.FLOAT,
                MaterialBuilder.ParameterPrecision.MEDIUM,
                "tex"
            )
            .uniformParameter(MaterialBuilder.UniformType.FLOAT4, "tint")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    vec4 c = texture(materialParams_tex, getUV0());
                    float a = c.a * materialParams.tint.a;
                    material.baseColor = vec4(c.rgb * materialParams.tint.rgb * a, a);
                }
                """.trimIndent()
            )
            .build()
        alphaTexMaterial = Material.Builder()
            .payload(alphaPkg.buffer, alphaPkg.buffer.remaining())
            .build(engine)

        val addPkg = MaterialBuilder()
            .name("SkyAdditiveBillboard")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.ADD)
            .doubleSided(true)
            .depthWrite(false)
            .flipUV(false)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .samplerParameter(
                MaterialBuilder.SamplerType.SAMPLER_2D,
                MaterialBuilder.SamplerFormat.FLOAT,
                MaterialBuilder.ParameterPrecision.MEDIUM,
                "tex"
            )
            .uniformParameter(MaterialBuilder.UniformType.FLOAT4, "tint")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    vec4 c = texture(materialParams_tex, getUV0());
                    float a = c.a * materialParams.tint.a;
                    material.baseColor = vec4(c.rgb * materialParams.tint.rgb * a, a);
                }
                """.trimIndent()
            )
            .build()
        addTexMaterial = Material.Builder()
            .payload(addPkg.buffer, addPkg.buffer.remaining())
            .build(engine)

        // Unit XY quad
        val verts = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 1f,
             0.5f, -0.5f, 0f, 1f, 1f,
             0.5f,  0.5f, 0f, 1f, 0f,
            -0.5f,  0.5f, 0f, 0f, 0f
        )
        val vBuf = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder())
        vBuf.asFloatBuffer().put(verts)
        vBuf.rewind()
        quadVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 20)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 20)
            .build(engine)
        quadVb.setBufferAt(engine, 0, vBuf)

        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        val iBuf = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder())
        iBuf.asShortBuffer().put(idx)
        iBuf.rewind()
        quadIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        quadIb.setBuffer(engine, iBuf)

        // Generate crisp sky textures
        moonTexture = buildCrescentMoonTexture()
        sunOrbTexture = buildGoldenSunriseOrbTexture()
        cloudTexture = buildPaintedCloudTexture()
        starTexture = buildPinpointStarTexture()
        rainStreakTexture = buildDewStreakTexture()

        // 1. Crescent Moon
        moonMat = addTexMaterial.createInstance().apply {
            setParameter("tex", moonTexture, sampler)
            setParameter("tint", 1.0f, 0.96f, 0.84f, 1.0f)
        }
        buildBillboard(moonEntity, moonMat, priority = 5)
        scene.addEntity(moonEntity)

        // 1b. Golden Fajr Sunrise Sun Orb (Zones 3 & 4 + Golden Dawn Sanctuary!)
        sunOrbMat = addTexMaterial.createInstance().apply {
            setParameter("tex", sunOrbTexture, sampler)
            setParameter("tint", 1.0f, 0.92f, 0.70f, 0.0f)
        }
        buildBillboard(sunOrbEntity, sunOrbMat, priority = 5)
        scene.addEntity(sunOrbEntity)

        // 2. 40 Asynchronous Twinkling Sky Stars (deterministic golden-ratio sky distribution)
        for (i in 0 until starCount) {
            val h1 = ((i * 0.6180339f) % 1.0f)
            val h2 = (((i * 1.3247179f) + 0.17f) % 1.0f)
            starX[i] = (h1 * 2f - 1f) * 34f
            starY[i] = 17f + h2 * 30f
            starPhase[i] = i * 2.13f
            starSpeed[i] = 0.28f + (i % 7) * 0.14f
            starSize[i] = 0.55f + (i % 5) * 0.24f

            val mi = addTexMaterial.createInstance().apply {
                setParameter("tex", starTexture, sampler)
                setParameter("tint", 0.96f, 0.97f, 1.0f, 0.8f)
            }
            starMats[i] = mi
            buildBillboard(starEntities[i], mi, priority = 5)
            scene.addEntity(starEntities[i])
        }

        // 3. 10 Layered Drifting Sky Clouds
        for (i in 0 until cloudCount) {
            cloudBaseX[i] = -48f + (i.toFloat() / cloudCount) * 96f
            cloudBaseY[i] = 13.5f + (i % 4) * 5.8f
            cloudDepth[i] = 92f + (i % 3) * 14f
            cloudSpeed[i] = 0.85f + (i % 4) * 0.42f
            cloudWidth[i] = 24f + (i % 3) * 12f
            cloudHeight[i] = 7.5f + (i % 3) * 3.0f

            val mi = alphaTexMaterial.createInstance().apply {
                setParameter("tex", cloudTexture, sampler)
                setParameter("tint", 0.42f, 0.36f, 0.55f, 0.45f)
            }
            cloudMats[i] = mi
            buildBillboard(cloudEntities[i], mi, priority = 5)
            scene.addEntity(cloudEntities[i])
        }

        // 4. Shooting Star
        meteorMat = addTexMaterial.createInstance().apply {
            setParameter("tex", rainStreakTexture, sampler)
            setParameter("tint", 0.95f, 0.96f, 1.0f, 0f)
        }
        buildBillboard(meteorEntity, meteorMat, priority = 5)
        scene.addEntity(meteorEntity)

        // 5. Gentle Passing Twilight Dew / Breeze Rain Streaks
        rainMat = addTexMaterial.createInstance().apply {
            setParameter("tex", rainStreakTexture, sampler)
            setParameter("tint", 0.78f, 0.86f, 1.0f, 0.28f)
        }
        for (e in rainEntities) {
            buildBillboard(e, rainMat, priority = 6)
        }
    }

    private fun buildBillboard(entity: Int, matInst: MaterialInstance, priority: Int) {
        engine.transformManager.create(entity)
        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 1f, 1f, 0.1f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVb, quadIb, 0, 6)
            .material(0, matInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(priority)
            .build(engine, entity)
    }

    /**
     * Updates the living crescent moon, asynchronously twinkling stars, drifting clouds,
     * occasional shooting star, and gentle cycling weather moods.
     */
    fun update(
        timeSec: Float,
        runnerZ: Float,
        worldProgress: Float,
        isSanctuary: Boolean
    ) {
        val p = worldProgress.coerceIn(0f, 1f)
        val anchorZ = if (isSanctuary) -92f else runnerZ - 108f

        // Rich Weather Cycle (~42s smooth organic cycle):
        // weatherWave in [0..1]: 0.0..0.45 = crisp clear sky; 0.45..0.80 = lush cloud veil; 0.80..1.0 = brief gentle twilight dew drizzle!
        val weatherWave = (sin(timeSec * 0.15f - 0.5f) * 0.5f + 0.5f)
        val cloudCover = (0.38f + 0.55f * weatherWave).coerceIn(0.28f, 0.92f)
        val drizzleStrength = ((weatherWave - 0.78f) / 0.22f).coerceIn(0f, 1f) * (1f - p * 0.7f)

        // 1. Luminous Crescent Moon (Hilal) — vivid in twilight Zones 1-2, gently fading & gliding into dawn!
        val moonNightFade = (1f - ((p - 0.42f) / 0.34f).coerceIn(0f, 1f))
        val moonCloudVeil = 1f - 0.28f * drizzleStrength
        val moonAlpha = (moonNightFade * moonCloudVeil).coerceIn(0f, 1f)
        val moonX = 11.2f - p * 4.5f + sin(timeSec * 0.04f) * 1.1f
        val moonY = 24.8f - p * 4.2f + cos(timeSec * 0.05f) * 0.7f
        val moonScale = 10.5f

        moonMat.setParameter("tint", 1.0f, 0.95f, 0.82f, moonAlpha)
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, moonX, moonY, anchorZ - 8f)
        Matrix.scaleM(tmpMat, 0, moonScale, moonScale, 1f)
        engine.transformManager.setTransform(engine.transformManager.getInstance(moonEntity), tmpMat)

        // 1b. Radiant Golden Fajr Sunrise Orb rising over Desert Causeway & Dawn Oasis (matching concept art!)
        val sunRiseFactor = ((p - 0.44f) / 0.30f).coerceIn(0f, 1f)
        val sunBreath = 0.94f + 0.06f * sin(timeSec * 0.9f)
        sunOrbMat.setParameter("tint", 1.0f, 0.91f, 0.68f, sunRiseFactor * 0.95f)
        val sunX = 8.5f - sunRiseFactor * 3.2f
        val sunY = 8.5f + sunRiseFactor * 9.5f
        val sunScale = (22.0f + sunRiseFactor * 6.0f) * sunBreath
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, sunX, sunY, anchorZ - 9f)
        Matrix.scaleM(tmpMat, 0, sunScale, sunScale, 1f)
        engine.transformManager.setTransform(engine.transformManager.getInstance(sunOrbEntity), tmpMat)

        // 2. 40 Crisp 3D Twinkling Stars that Come & Go Organically (behind colonnades & clouds!)
        val starZoneFade = (1f - ((p - 0.36f) / 0.28f).coerceIn(0f, 1f))
        for (i in 0 until starCount) {
            val mi = starMats[i] ?: continue
            // Slow "come and go" presence wave + faster delicate twinkle shimmer!
            val presenceWave = (sin(timeSec * 0.18f + starPhase[i]) * 0.5f + 0.5f)
            val twinkle = 0.55f + 0.45f * sin(timeSec * (1.8f + starSpeed[i] * 4.5f) + starPhase[i] * 2.1f)
            // Stars softly dim when cloud cover thickens, then emerge vividly as clouds pass!
            val visibleAlpha = starZoneFade * presenceWave * twinkle * (1f - 0.48f * weatherWave)
            val warmth = if (i % 4 == 0) 0.88f else 1.0f
            mi.setParameter("tint", 1.0f, 0.96f, warmth, visibleAlpha.coerceIn(0f, 0.95f))

            val sz = starSize[i] * (0.85f + 0.3f * twinkle)
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, starX[i], starY[i], anchorZ - 12f)
            Matrix.scaleM(tmpMat, 0, sz, sz, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(starEntities[i]), tmpMat)
        }

        // 3. 10 Layered Painted Drifting Clouds tinted dynamically from Twilight -> Rose Pre-Dawn -> Golden Dawn!
        val cR: Float
        val cG: Float
        val cB: Float
        when {
            p < 0.28f -> {
                val t = p / 0.28f
                cR = lerp(0.32f, 0.56f, t)
                cG = lerp(0.31f, 0.43f, t)
                cB = lerp(0.56f, 0.62f, t)
            }
            p < 0.62f -> {
                val t = (p - 0.28f) / 0.34f
                cR = lerp(0.56f, 0.98f, t)
                cG = lerp(0.43f, 0.72f, t)
                cB = lerp(0.62f, 0.58f, t)
            }
            else -> {
                val t = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
                cR = lerp(0.98f, 1.00f, t)
                cG = lerp(0.72f, 0.95f, t)
                cB = lerp(0.58f, 0.88f, t)
            }
        }
        for (i in 0 until cloudCount) {
            val mi = cloudMats[i] ?: continue
            val wrapSpan = 112f
            val cx = (((cloudBaseX[i] + timeSec * cloudSpeed[i] + 56f) % wrapSpan) + wrapSpan) % wrapSpan - 56f
            val cy = cloudBaseY[i] + sin(timeSec * 0.22f + i) * 0.6f
            // Individual cloud puffs gently breathe in & out with weather cycle!
            val individualWave = 0.45f + 0.55f * (sin(timeSec * 0.13f + i * 1.3f) * 0.5f + 0.5f)
            val cAlpha = (cloudCover * individualWave * 0.62f).coerceIn(0.12f, 0.68f)
            mi.setParameter("tint", cR, cG, cB, cAlpha)

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, cx, cy, (if (isSanctuary) 0f else runnerZ) - cloudDepth[i])
            Matrix.scaleM(tmpMat, 0, cloudWidth[i], cloudHeight[i], 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(cloudEntities[i]), tmpMat)
        }

        // 4. Occasional Peaceful Shooting Star streaking softly across the twilight sky (~every 16s)
        val meteorCycle = timeSec % 16.5f
        if (starZoneFade > 0.25f && meteorCycle < 1.15f) {
            val mt = meteorCycle / 1.15f
            val mAlpha = sin(mt * PI.toFloat()) * starZoneFade * 0.85f
            meteorMat.setParameter("tint", 0.96f, 0.98f, 1.0f, mAlpha)
            val mx = -14f + mt * 22f
            val my = 38f - mt * 11f
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, mx, my, anchorZ - 10f)
            Matrix.rotateM(tmpMat, 0, -64f, 0f, 0f, 1f)
            Matrix.scaleM(tmpMat, 0, 0.42f, 6.2f, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(meteorEntity), tmpMat)
        } else {
            meteorMat.setParameter("tint", 1f, 1f, 1f, 0f)
        }

        // 5. Gentle Passing Evening Dew / Light Rain Streaks (only during brief weather peak, then clears!)
        if (drizzleStrength > 0.05f && !isSanctuary) {
            if (!rainVisible) {
                for (e in rainEntities) scene.addEntity(e)
                rainVisible = true
            }
            rainMat.setParameter("tint", 0.82f, 0.88f, 1.0f, 0.26f * drizzleStrength)
            for (i in 0 until rainCount) {
                val fall = ((timeSec * 3.8f + i * 0.37f) % 1.0f)
                val rx = ((i * 2.31f) % 8.4f) - 4.2f - fall * 1.1f
                val ry = 8.5f - fall * 9.5f
                val rz = runnerZ - 2.5f - (i % 5) * 3.8f
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, rx, ry, rz)
                Matrix.rotateM(tmpMat, 0, 10f, 0f, 0f, 1f)
                Matrix.scaleM(tmpMat, 0, 0.032f, 0.85f, 1f)
                engine.transformManager.setTransform(engine.transformManager.getInstance(rainEntities[i]), tmpMat)
            }
        } else if (rainVisible) {
            for (e in rainEntities) scene.removeEntity(e)
            rainVisible = false
        }
    }

    private fun buildGoldenSunriseOrbTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f

        // Warm outer atmospheric sunrise corona + bright golden-ivory solar core
        val coronaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.50f,
                intArrayOf(
                    0xFFFFFDF0.toInt(),
                    0xEEFFE69E.toInt(),
                    0x88F8B856.toInt(),
                    0x28E88E38.toInt(),
                    0x00E88E38
                ),
                floatArrayOf(0.0f, 0.14f, 0.34f, 0.68f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.50f, coronaPaint)
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildCrescentMoonTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f

        // 1. Soft dreamy lunar halo glow
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.49f,
                intArrayOf(0x66FFF4CC.toInt(), 0x26D9E2FF.toInt(), 0x00000000),
                floatArrayOf(0.18f, 0.52f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.49f, haloPaint)

        // 2. Crisp luminous Islamic Crescent Moon (Hilal) rendered on an isolated layer
        val moonLayer = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val mc = Canvas(moonLayer)
        val moonR = size * 0.23f
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - moonR * 0.35f, cy + moonR * 0.15f, moonR * 1.4f,
                intArrayOf(0xFFFFFFF2.toInt(), 0xFFFFEAB0.toInt(), 0xFFF2CF7C.toInt()),
                floatArrayOf(0f, 0.65f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        mc.drawCircle(cx, cy, moonR, bodyPaint)

        // Carve crisp crescent bite using CLEAR xfermode
        val cutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        mc.drawCircle(cx + moonR * 0.42f, cy - moonR * 0.24f, moonR * 0.88f, cutPaint)

        canvas.drawBitmap(moonLayer, 0f, 0f, null)
        moonLayer.recycle()

        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildPaintedCloudTexture(): Texture {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Soft layered watercolor cloud puffs (organic cumulus silhouette, zero hard box edges!)
        val puffs = arrayOf(
            floatArrayOf(0.24f, 0.64f, 0.20f, 0.65f),
            floatArrayOf(0.38f, 0.48f, 0.26f, 0.88f),
            floatArrayOf(0.54f, 0.42f, 0.30f, 0.95f),
            floatArrayOf(0.69f, 0.54f, 0.24f, 0.82f),
            floatArrayOf(0.80f, 0.66f, 0.17f, 0.58f),
            floatArrayOf(0.48f, 0.68f, 0.28f, 0.72f)
        )
        for (p in puffs) {
            val px = p[0] * w
            val py = p[1] * h
            val pr = p[2] * h * 1.45f
            val aTop = (p[3] * 170).toInt().coerceIn(0, 255)
            val aMid = (p[3] * 95).toInt().coerceIn(0, 255)
            paint.shader = RadialGradient(
                px, py - pr * 0.15f, pr,
                intArrayOf(
                    (aTop shl 24) or 0xFFFFFF,
                    (aMid shl 24) or 0xECE8F5,
                    0x00FFFFFF
                ),
                floatArrayOf(0.0f, 0.52f, 1.0f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(px, py, pr, paint)
        }
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildPinpointStarTexture(): Texture {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cx, size * 0.48f,
                intArrayOf(0xFFFFFFFF.toInt(), 0xCCFFF8E4.toInt(), 0x22DCE6FF.toInt(), 0x00000000),
                floatArrayOf(0.0f, 0.18f, 0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cx, size * 0.48f, paint)
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildDewStreakTexture(): Texture {
        val w = 32
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.5f, h * 0.5f,
                intArrayOf(0xEEFFFFFF.toInt(), 0x66DCE8FF.toInt(), 0x00FFFFFF),
                floatArrayOf(0.0f, 0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        canvas.scale(0.24f, 1.0f, w * 0.5f, h * 0.5f)
        canvas.drawCircle(w * 0.5f, h * 0.5f, h * 0.5f, paint)
        canvas.restore()
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun uploadBitmap(bmp: Bitmap): Texture {
        val w = bmp.width
        val h = bmp.height
        val buf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        bmp.copyPixelsToBuffer(buf)
        buf.rewind()
        val tex = Texture.Builder()
            .width(w)
            .height(h)
            .levels(4)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
            .build(engine)
        tex.setImage(engine, 0, Texture.PixelBufferDescriptor(buf, Texture.Format.RGBA, Texture.Type.UBYTE))
        tex.generateMipmaps(engine)
        return tex
    }

    fun destroy() {
        scene.removeEntity(moonEntity)
        scene.removeEntity(sunOrbEntity)
        scene.removeEntity(meteorEntity)
        for (e in starEntities) scene.removeEntity(e)
        for (e in cloudEntities) scene.removeEntity(e)
        if (rainVisible) for (e in rainEntities) scene.removeEntity(e)

        fun destroyArr(arr: IntArray) {
            for (e in arr) {
                engine.destroyEntity(e)
                EntityManager.get().destroy(e)
            }
        }
        destroyArr(intArrayOf(moonEntity, sunOrbEntity, meteorEntity))
        destroyArr(starEntities)
        destroyArr(cloudEntities)
        destroyArr(rainEntities)

        engine.destroyMaterialInstance(moonMat)
        engine.destroyMaterialInstance(sunOrbMat)
        engine.destroyMaterialInstance(meteorMat)
        engine.destroyMaterialInstance(rainMat)
        starMats.filterNotNull().forEach { engine.destroyMaterialInstance(it) }
        cloudMats.filterNotNull().forEach { engine.destroyMaterialInstance(it) }

        engine.destroyMaterial(alphaTexMaterial)
        engine.destroyMaterial(addTexMaterial)
        engine.destroyTexture(moonTexture)
        engine.destroyTexture(sunOrbTexture)
        engine.destroyTexture(cloudTexture)
        engine.destroyTexture(starTexture)
        engine.destroyTexture(rainStreakTexture)
        engine.destroyVertexBuffer(quadVb)
        engine.destroyIndexBuffer(quadIb)
    }

    companion object {
        private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    }
}
