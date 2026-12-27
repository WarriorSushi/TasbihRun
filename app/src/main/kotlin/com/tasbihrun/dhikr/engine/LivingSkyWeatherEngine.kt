package com.tasbihrun.dhikr.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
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
import com.tasbihrun.dhikr.domain.RunWeatherMood
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Living 3D Sky, Day/Night & Seasonal Weather Engine:
 * - Supports Twilight -> Dawn, Bright Summer Day, Clear Starlit Night, Gentle Rain,
 *   Windy Breeze, Spring Blossom Petals, and Crisp Winter Snowfall with real 3D animations!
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
    private val snowFlakeTexture: Texture
    private val blossomPetalTexture: Texture

    private val moonEntity: Int = EntityManager.get().create()
    private val moonMat: MaterialInstance
    private val sunOrbEntity: Int = EntityManager.get().create()
    private val sunOrbMat: MaterialInstance

    private val starCount = 40
    private val starEntities = IntArray(starCount) { EntityManager.get().create() }
    private val starMats = Array<MaterialInstance?>(starCount) { null }
    private val starX = FloatArray(starCount)
    private val starY = FloatArray(starCount)
    private val starPhase = FloatArray(starCount)
    private val starSpeed = FloatArray(starCount)
    private val starSize = FloatArray(starCount)

    private val cloudCount = 10
    private val cloudEntities = IntArray(cloudCount) { EntityManager.get().create() }
    private val cloudMats = Array<MaterialInstance?>(cloudCount) { null }
    private val cloudBaseX = FloatArray(cloudCount)
    private val cloudBaseY = FloatArray(cloudCount)
    private val cloudDepth = FloatArray(cloudCount)
    private val cloudSpeed = FloatArray(cloudCount)
    private val cloudWidth = FloatArray(cloudCount)
    private val cloudHeight = FloatArray(cloudCount)

    private val meteorEntity: Int = EntityManager.get().create()
    private val meteorMat: MaterialInstance

    // 36 pooled 3D weather billboards for Rain, Snow, Spring Petals, and Wind Ribbons!
    private val weatherCount = 36
    private val weatherEntities = IntArray(weatherCount) { EntityManager.get().create() }
    private val rainMat: MaterialInstance
    private val snowMat: MaterialInstance
    private val petalMat: MaterialInstance
    private val windMat: MaterialInstance
    private var weatherVisible = false
    private var activeWeatherMat: MaterialInstance? = null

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

        moonTexture = buildCrescentMoonTexture()
        sunOrbTexture = buildGoldenSunriseOrbTexture()
        cloudTexture = buildPaintedCloudTexture()
        starTexture = buildPinpointStarTexture()
        rainStreakTexture = buildDewStreakTexture()
        snowFlakeTexture = buildSnowFlakeTexture()
        blossomPetalTexture = buildBlossomPetalTexture()

        moonMat = addTexMaterial.createInstance().apply {
            setParameter("tex", moonTexture, sampler)
            setParameter("tint", 1.0f, 0.96f, 0.84f, 1.0f)
        }
        buildBillboard(moonEntity, moonMat, priority = 5)
        scene.addEntity(moonEntity)

        sunOrbMat = addTexMaterial.createInstance().apply {
            setParameter("tex", sunOrbTexture, sampler)
            setParameter("tint", 1.0f, 0.92f, 0.70f, 0.0f)
        }
        buildBillboard(sunOrbEntity, sunOrbMat, priority = 5)
        scene.addEntity(sunOrbEntity)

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

        meteorMat = addTexMaterial.createInstance().apply {
            setParameter("tex", rainStreakTexture, sampler)
            setParameter("tint", 0.95f, 0.96f, 1.0f, 0f)
        }
        buildBillboard(meteorEntity, meteorMat, priority = 5)
        scene.addEntity(meteorEntity)

        rainMat = addTexMaterial.createInstance().apply {
            setParameter("tex", rainStreakTexture, sampler)
            setParameter("tint", 0.80f, 0.89f, 1.0f, 0.48f)
        }
        snowMat = alphaTexMaterial.createInstance().apply {
            setParameter("tex", snowFlakeTexture, sampler)
            setParameter("tint", 0.96f, 0.98f, 1.0f, 0.88f)
        }
        petalMat = alphaTexMaterial.createInstance().apply {
            setParameter("tex", blossomPetalTexture, sampler)
            setParameter("tint", 1.0f, 0.86f, 0.90f, 0.90f)
        }
        windMat = addTexMaterial.createInstance().apply {
            setParameter("tex", rainStreakTexture, sampler)
            setParameter("tint", 0.95f, 0.92f, 0.82f, 0.34f)
        }

        for (e in weatherEntities) {
            buildBillboard(e, rainMat, priority = 6)
        }
        activeWeatherMat = rainMat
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

    private fun assignWeatherMaterial(mat: MaterialInstance) {
        if (activeWeatherMat === mat) return
        val rm = engine.renderableManager
        for (e in weatherEntities) {
            val ri = rm.getInstance(e)
            if (ri != 0) rm.setMaterialInstanceAt(ri, 0, mat)
        }
        activeWeatherMat = mat
    }

    fun update(
        timeSec: Float,
        runnerZ: Float,
        worldProgress: Float,
        isSanctuary: Boolean,
        weatherMood: RunWeatherMood = RunWeatherMood.DYNAMIC_DAWN
    ) {
        val p = (weatherMood.fixedSkyProgress ?: worldProgress).coerceIn(0f, 1f)
        val anchorZ = if (isSanctuary) -92f else runnerZ - 108f

        val windSpeedMul = if (weatherMood == RunWeatherMood.WINDY_BREEZE) 4.2f else 1.0f
        val cloudCover = when (weatherMood) {
            RunWeatherMood.GENTLE_RAIN -> 0.92f
            RunWeatherMood.CRISP_WINTER -> 0.78f
            RunWeatherMood.WINDY_BREEZE -> 0.72f
            RunWeatherMood.SUMMER_DAY -> 0.28f
            RunWeatherMood.STARLIT_NIGHT -> 0.22f
            else -> (0.38f + 0.45f * (sin(timeSec * 0.15f - 0.5f) * 0.5f + 0.5f)).coerceIn(0.28f, 0.85f)
        }

        // 1. Crescent Moon
        val moonNightFade = when (weatherMood) {
            RunWeatherMood.SUMMER_DAY, RunWeatherMood.SPRING_BLOSSOM -> 0f
            RunWeatherMood.STARLIT_NIGHT -> 1f
            RunWeatherMood.GENTLE_RAIN -> 0.35f
            RunWeatherMood.CRISP_WINTER -> 0.65f
            else -> (1f - ((p - 0.42f) / 0.34f).coerceIn(0f, 1f))
        }
        val moonX = 11.2f - p * 4.5f + sin(timeSec * 0.04f) * 1.1f
        val moonY = 24.8f - p * 4.2f + cos(timeSec * 0.05f) * 0.7f
        moonMat.setParameter("tint", 1.0f, 0.95f, 0.82f, moonNightFade.coerceIn(0f, 1f))
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, moonX, moonY, anchorZ - 8f)
        Matrix.scaleM(tmpMat, 0, 10.5f, 10.5f, 1f)
        engine.transformManager.setTransform(engine.transformManager.getInstance(moonEntity), tmpMat)

        // 1b. Golden Sun Orb (Summer Day, Spring, Windy Desert, or Dawn)
        val sunRiseFactor = when (weatherMood) {
            RunWeatherMood.SUMMER_DAY -> 1.0f
            RunWeatherMood.SPRING_BLOSSOM -> 0.82f
            RunWeatherMood.STARLIT_NIGHT, RunWeatherMood.GENTLE_RAIN -> 0.0f
            else -> ((p - 0.32f) / 0.34f).coerceIn(0f, 1f)
        }
        val sunBreath = 0.95f + 0.05f * sin(timeSec * 0.9f)
        sunOrbMat.setParameter("tint", 1.0f, 0.92f, 0.70f, sunRiseFactor * 0.95f)
        val sunX = 8.5f - sunRiseFactor * 3.2f
        val sunY = 9.5f + sunRiseFactor * 12.5f
        val sunScale = (22.0f + sunRiseFactor * 6.0f) * sunBreath
        Matrix.setIdentityM(tmpMat, 0)
        Matrix.translateM(tmpMat, 0, sunX, sunY, anchorZ - 9f)
        Matrix.scaleM(tmpMat, 0, sunScale, sunScale, 1f)
        engine.transformManager.setTransform(engine.transformManager.getInstance(sunOrbEntity), tmpMat)

        // 2. Twinkling 3D Stars
        val starZoneFade = when (weatherMood) {
            RunWeatherMood.STARLIT_NIGHT -> 1.0f
            RunWeatherMood.SUMMER_DAY, RunWeatherMood.SPRING_BLOSSOM, RunWeatherMood.GENTLE_RAIN -> 0.0f
            else -> (1f - ((p - 0.36f) / 0.28f).coerceIn(0f, 1f))
        }
        for (i in 0 until starCount) {
            val mi = starMats[i] ?: continue
            val presenceWave = (sin(timeSec * 0.18f + starPhase[i]) * 0.5f + 0.5f)
            val twinkle = 0.55f + 0.45f * sin(timeSec * (1.8f + starSpeed[i] * 4.5f) + starPhase[i] * 2.1f)
            val visibleAlpha = starZoneFade * presenceWave * twinkle
            val warmth = if (i % 4 == 0) 0.88f else 1.0f
            mi.setParameter("tint", 1.0f, 0.96f, warmth, visibleAlpha.coerceIn(0f, 0.95f))

            val sz = starSize[i] * (0.85f + 0.3f * twinkle)
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, starX[i], starY[i], anchorZ - 12f)
            Matrix.scaleM(tmpMat, 0, sz, sz, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(starEntities[i]), tmpMat)
        }

        // 3. Drifting Sky Clouds
        val (cR, cG, cB) = when (weatherMood) {
            RunWeatherMood.GENTLE_RAIN -> Triple(0.46f, 0.52f, 0.64f)
            RunWeatherMood.CRISP_WINTER -> Triple(0.78f, 0.85f, 0.95f)
            RunWeatherMood.SPRING_BLOSSOM -> Triple(1.00f, 0.92f, 0.94f)
            RunWeatherMood.SUMMER_DAY -> Triple(1.00f, 0.98f, 0.94f)
            else -> when {
                p < 0.28f -> {
                    val t = p / 0.28f
                    Triple(lerp(0.32f, 0.56f, t), lerp(0.31f, 0.43f, t), lerp(0.56f, 0.62f, t))
                }
                p < 0.62f -> {
                    val t = (p - 0.28f) / 0.34f
                    Triple(lerp(0.56f, 0.98f, t), lerp(0.43f, 0.72f, t), lerp(0.62f, 0.58f, t))
                }
                else -> {
                    val t = ((p - 0.62f) / 0.38f).coerceIn(0f, 1f)
                    Triple(lerp(0.98f, 1.00f, t), lerp(0.72f, 0.95f, t), lerp(0.58f, 0.88f, t))
                }
            }
        }
        for (i in 0 until cloudCount) {
            val mi = cloudMats[i] ?: continue
            val wrapSpan = 112f
            val cx = (((cloudBaseX[i] + timeSec * cloudSpeed[i] * windSpeedMul + 56f) % wrapSpan) + wrapSpan) % wrapSpan - 56f
            val cy = cloudBaseY[i] + sin(timeSec * 0.22f + i) * 0.6f
            val individualWave = 0.55f + 0.45f * (sin(timeSec * 0.13f + i * 1.3f) * 0.5f + 0.5f)
            val cAlpha = (cloudCover * individualWave * 0.66f).coerceIn(0.12f, 0.76f)
            mi.setParameter("tint", cR, cG, cB, cAlpha)

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, cx, cy, (if (isSanctuary) 0f else runnerZ) - cloudDepth[i])
            Matrix.scaleM(tmpMat, 0, cloudWidth[i], cloudHeight[i], 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(cloudEntities[i]), tmpMat)
        }

        // 4. Shooting star on clear night
        val meteorCycle = timeSec % 14.0f
        if (starZoneFade > 0.35f && meteorCycle < 1.15f) {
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

        // 5. Realistic 3D Seasonal & Weather Animations (Rain, Winter Snow, Spring Blossom Petals, Windy Ribbons!)
        val showActiveWeather = !isSanctuary && (
            weatherMood == RunWeatherMood.GENTLE_RAIN ||
                weatherMood == RunWeatherMood.CRISP_WINTER ||
                weatherMood == RunWeatherMood.SPRING_BLOSSOM ||
                weatherMood == RunWeatherMood.WINDY_BREEZE
            )

        if (showActiveWeather) {
            if (!weatherVisible) {
                for (e in weatherEntities) scene.addEntity(e)
                weatherVisible = true
            }
            when (weatherMood) {
                RunWeatherMood.GENTLE_RAIN -> {
                    assignWeatherMaterial(rainMat)
                    rainMat.setParameter("tint", 0.80f, 0.89f, 1.0f, 0.52f)
                    for (i in 0 until weatherCount) {
                        val fall = ((timeSec * 4.4f + i * 0.29f) % 1.0f)
                        val rx = ((i * 1.93f) % 10.4f) - 5.2f - fall * 1.3f
                        val ry = 8.8f - fall * 9.8f
                        val rz = runnerZ - 1.8f - (i % 9) * 2.6f
                        Matrix.setIdentityM(tmpMat, 0)
                        Matrix.translateM(tmpMat, 0, rx, ry, rz)
                        Matrix.rotateM(tmpMat, 0, 11f, 0f, 0f, 1f)
                        Matrix.scaleM(tmpMat, 0, 0.036f, 0.96f, 1f)
                        engine.transformManager.setTransform(engine.transformManager.getInstance(weatherEntities[i]), tmpMat)
                    }
                }

                RunWeatherMood.CRISP_WINTER -> {
                    assignWeatherMaterial(snowMat)
                    snowMat.setParameter("tint", 0.96f, 0.98f, 1.0f, 0.88f)
                    for (i in 0 until weatherCount) {
                        val fall = ((timeSec * 0.55f + i * 0.31f) % 1.0f)
                        val driftX = sin(timeSec * 1.25f + i * 1.7f) * 0.65f
                        val rx = ((i * 2.17f) % 10.0f) - 5.0f + driftX
                        val ry = 7.4f - fall * 7.8f
                        val rz = runnerZ - 1.5f - (i % 9) * 2.5f
                        val sz = 0.085f + (i % 4) * 0.025f
                        Matrix.setIdentityM(tmpMat, 0)
                        Matrix.translateM(tmpMat, 0, rx, ry, rz)
                        Matrix.scaleM(tmpMat, 0, sz, sz, 1f)
                        engine.transformManager.setTransform(engine.transformManager.getInstance(weatherEntities[i]), tmpMat)
                    }
                }

                RunWeatherMood.SPRING_BLOSSOM -> {
                    assignWeatherMaterial(petalMat)
                    petalMat.setParameter("tint", 1.0f, 0.84f, 0.89f, 0.92f)
                    for (i in 0 until weatherCount) {
                        val fall = ((timeSec * 0.62f + i * 0.27f) % 1.0f)
                        val breezeX = sin(timeSec * 1.4f + i * 1.3f) * 1.15f + fall * 1.6f
                        val rx = ((i * 2.09f) % 10.6f) - 5.8f + breezeX
                        val ry = 7.2f - fall * 7.4f
                        val rz = runnerZ - 1.6f - (i % 9) * 2.5f
                        val spinDeg = (timeSec * 115f + i * 47f) % 360f
                        val sz = 0.095f + (i % 3) * 0.025f
                        Matrix.setIdentityM(tmpMat, 0)
                        Matrix.translateM(tmpMat, 0, rx, ry, rz)
                        Matrix.rotateM(tmpMat, 0, spinDeg, 0f, 0f, 1f)
                        Matrix.scaleM(tmpMat, 0, sz * 1.35f, sz * 0.85f, 1f)
                        engine.transformManager.setTransform(engine.transformManager.getInstance(weatherEntities[i]), tmpMat)
                    }
                }

                RunWeatherMood.WINDY_BREEZE -> {
                    assignWeatherMaterial(windMat)
                    windMat.setParameter("tint", 0.96f, 0.93f, 0.84f, 0.36f)
                    for (i in 0 until weatherCount) {
                        val sweep = ((timeSec * 2.1f + i * 0.23f) % 1.0f)
                        val rx = -8.5f + sweep * 17.0f
                        val ry = 0.65f + (i % 6) * 0.75f + sin(sweep * PI.toFloat() * 2f + i) * 0.22f
                        val rz = runnerZ - 2.2f - (i % 9) * 2.8f
                        val fade = sin(sweep * PI.toFloat()).coerceIn(0f, 1f)
                        Matrix.setIdentityM(tmpMat, 0)
                        Matrix.translateM(tmpMat, 0, rx, ry, rz)
                        Matrix.rotateM(tmpMat, 0, -82f, 0f, 0f, 1f)
                        Matrix.scaleM(tmpMat, 0, 0.045f * fade, 2.2f * (0.4f + 0.6f * fade), 1f)
                        engine.transformManager.setTransform(engine.transformManager.getInstance(weatherEntities[i]), tmpMat)
                    }
                }
            }
        } else if (weatherVisible) {
            for (e in weatherEntities) scene.removeEntity(e)
            weatherVisible = false
        }
    }

    private fun buildSnowFlakeTexture(): Texture {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cx, size * 0.46f,
                intArrayOf(0xFFFFFFFF.toInt(), 0xDDEDF4FF.toInt(), 0x44D6E6FF, 0x00FFFFFF),
                floatArrayOf(0f, 0.42f, 0.76f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cx, size * 0.46f, paint)
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildBlossomPetalTexture(): Texture {
        val size = 64
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val path = Path().apply {
            moveTo(size * 0.14f, size * 0.50f)
            quadTo(size * 0.50f, size * 0.08f, size * 0.88f, size * 0.50f)
            quadTo(size * 0.50f, size * 0.92f, size * 0.14f, size * 0.50f)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                size * 0.45f, size * 0.45f, size * 0.45f,
                intArrayOf(0xFFFFF7FA.toInt(), 0xFFFFC8D8.toInt(), 0xEEF49AB4.toInt()),
                floatArrayOf(0f, 0.6f, 1f),
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
        val tex = uploadBitmap(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildGoldenSunriseOrbTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val coronaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.50f,
                intArrayOf(
                    0xFFFFFDF0.toInt(),
                    0xEEFFE69E.toInt(),
                    0x88F8B856.toInt(),
                    0x28E88E38,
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

        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.49f,
                intArrayOf(0x66FFF4CC, 0x26D9E2FF, 0x00000000),
                floatArrayOf(0.18f, 0.52f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.49f, haloPaint)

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
                intArrayOf(0xFFFFFFFF.toInt(), 0xCCFFF8E4.toInt(), 0x22DCE6FF, 0x00000000),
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
                intArrayOf(0xEEFFFFFF.toInt(), 0x66DCE8FF, 0x00FFFFFF),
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
        if (weatherVisible) for (e in weatherEntities) scene.removeEntity(e)

        fun destroyArr(arr: IntArray) {
            for (e in arr) {
                engine.destroyEntity(e)
                EntityManager.get().destroy(e)
            }
        }
        destroyArr(intArrayOf(moonEntity, sunOrbEntity, meteorEntity))
        destroyArr(starEntities)
        destroyArr(cloudEntities)
        destroyArr(weatherEntities)

        engine.destroyMaterialInstance(moonMat)
        engine.destroyMaterialInstance(sunOrbMat)
        engine.destroyMaterialInstance(meteorMat)
        engine.destroyMaterialInstance(rainMat)
        engine.destroyMaterialInstance(snowMat)
        engine.destroyMaterialInstance(petalMat)
        engine.destroyMaterialInstance(windMat)
        starMats.filterNotNull().forEach { engine.destroyMaterialInstance(it) }
        cloudMats.filterNotNull().forEach { engine.destroyMaterialInstance(it) }

        engine.destroyMaterial(alphaTexMaterial)
        engine.destroyMaterial(addTexMaterial)
        engine.destroyTexture(moonTexture)
        engine.destroyTexture(sunOrbTexture)
        engine.destroyTexture(cloudTexture)
        engine.destroyTexture(starTexture)
        engine.destroyTexture(rainStreakTexture)
        engine.destroyTexture(snowFlakeTexture)
        engine.destroyTexture(blossomPetalTexture)
        engine.destroyVertexBuffer(quadVb)
        engine.destroyIndexBuffer(quadIb)
    }

    companion object {
        private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
    }
}
