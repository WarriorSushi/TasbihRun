package com.tasbihrun.dhikr.engine

import android.opengl.Matrix
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene
import com.google.android.filament.VertexBuffer
import com.google.android.filament.filamat.MaterialBuilder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Physically-Based Filament LIT Mirror Water Shader + Atmospheric Light Motes +
 * 3D Golden Medallion Collect Spark Burst + Cape Noor-Flow Embers + Soaring Horizon Doves.
 *
 * Replaces artificial unlit water stripes with genuine PBR lighting, tangent-space animated
 * ripple normals, real-time colonnade shadow reception, glossy IBL sky/lantern reflections,
 * and dynamic kinetic particles that make every dhikr swipe feel alive.
 */
class AnimatedWaterAndMotes(
    private val engine: Engine,
    private val scene: Scene
) {
    private val waterMaterial: Material
    private val waterMatInstance: MaterialInstance
    private val moteMaterial: Material
    private val moteMatInstance: MaterialInstance
    private val burstMatInstance: MaterialInstance
    private val trailMatInstance: MaterialInstance
    private val doveMaterial: Material
    private val doveMatInstance: MaterialInstance

    private val waterVb: VertexBuffer
    private val waterIb: IndexBuffer
    private val leftPoolEntity: Int = EntityManager.get().create()
    private val rightPoolEntity: Int = EntityManager.get().create()
    private var poolsVisible = false

    private val moteVb: VertexBuffer
    private val moteIb: IndexBuffer
    private val moteCount = 10
    private val moteEntities = IntArray(moteCount) { EntityManager.get().create() }
    private val moteSeeds = FloatArray(moteCount) { i -> (i * 1.6180339f) % 1.0f }
    private var motesVisible = false

    // 18 crisp golden Fibonacci-spiral starburst petals exploding when leaping through a circular medallion!
    private val burstCount = 18
    private val burstEntities = IntArray(burstCount) { EntityManager.get().create() }
    private var burstVisible = false
    private var burstAgeSec = 99f
    private val burstLifeSec = 0.68f
    private var burstOriginX = 0f
    private var burstOriginY = 1.9f
    private var burstOriginZ = 0f

    // 5 subtle golden Noor-Flow wisps that appear ONLY briefly right after a leap!
    private val trailCount = 5
    private val trailEntities = IntArray(trailCount) { EntityManager.get().create() }
    private var trailVisible = false

    // 6 peaceful soaring dawn doves gliding high across the horizon sky (Zones 2–4)!
    private val doveVb: VertexBuffer
    private val doveIb: IndexBuffer
    private val doveCount = 6
    private val doveEntities = IntArray(doveCount) { EntityManager.get().create() }
    private var dovesVisible = false

    // 10 Soft Warm Amber Lantern Glow Halos (fixes flat lanterns -> matches concept art!)
    private val lanternHaloMatInstance: MaterialInstance
    private val lanternHaloCount = 10
    private val lanternHaloEntities = IntArray(lanternHaloCount) { EntityManager.get().create() }
    private var lanternHalosVisible = false

    // 6 Collectible Glowing Golden Noor Lane Orbs (Subway Surfers / Temple Run weaving reward!)
    private val noorOrbMatInstance: MaterialInstance
    private val noorOrbCount = 6
    private val noorOrbEntities = IntArray(noorOrbCount) { EntityManager.get().create() }
    private val noorOrbX = FloatArray(noorOrbCount)
    private val noorOrbZ = FloatArray(noorOrbCount)
    private val noorOrbCollected = BooleanArray(noorOrbCount)
    private var noorOrbsVisible = false
    private var nextOrbSeq = 0

    // 4 subtle golden Noor floor trail beads leading the eye toward the upcoming medallion lane!
    private val guideMatInstance: MaterialInstance
    private val guideCount = 4
    private val guideEntities = IntArray(guideCount) { EntityManager.get().create() }
    private var guidesVisible = false

    private val tmpMat = FloatArray(16)

    init {
        MaterialBuilder.init()

        // 1. Physically-Based LIT Reflecting Water Material (real-time shadows + glossy IBL + animated ripple normals!)
        val waterPkg = MaterialBuilder()
            .name("PbrMirrorWater")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.LIT)
            .blending(MaterialBuilder.BlendingMode.OPAQUE)
            .doubleSided(true)
            .depthWrite(true)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .require(MaterialBuilder.VertexAttribute.TANGENTS)
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uTime")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uScrollZ")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uDeepColor")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uShallowTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uLanternTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uLanternStrength")
            .material(
                """
                void material(inout MaterialInputs material) {
                    vec2 uv = getUV0();
                    // World-locked coordinates (Z runs +8 to -84, so subtracting uScrollZ locks ripples to the marble basin!)
                    float wx = uv.x * 2.3;
                    float wz = uv.y * 92.0 - materialParams.uScrollZ;
                    float t = materialParams.uTime;

                    // Organic 3-octave water wave slopes for crisp tangent-space normal perturbation
                    float d1x = cos(wx * 4.8 + wz * 1.9 + t * 1.65) * 0.042;
                    float d1y = cos(wx * 4.8 + wz * 1.9 + t * 1.65) * 0.018;
                    float d2x = -sin(wx * 7.2 - wz * 3.1 + t * 1.25) * 0.032;
                    float d2y = sin(wx * 7.2 - wz * 3.1 + t * 1.25) * 0.024;
                    float d3x = cos((wx * 1.4 - wz * 0.9) * 5.6 - t * 2.1) * 0.020;
                    float d3y = -cos((wx * 1.4 - wz * 0.9) * 5.6 - t * 2.1) * 0.016;

                    material.normal = normalize(vec3(d1x + d2x + d3x, d1y + d2y + d3y, 1.0));
                    prepareMaterial(material);

                    // Subtle curb-edge depth shading (darker deep center, gentle shallow highlight near limestone curb)
                    float edgeDist = min(uv.x, 1.0 - uv.x);
                    float edgeAO = smoothstep(0.0, 0.14, edgeDist);
                    float waveHeight = (d1x + d2y + d3x) * 4.0;
                    vec3 waterAlbedo = mix(materialParams.uDeepColor * 0.65, mix(materialParams.uDeepColor, materialParams.uShallowTint, clamp(0.28 + waveHeight * 0.35, 0.0, 1.0)), edgeAO);

                    material.baseColor = vec4(waterAlbedo, 1.0);
                    material.metallic = 0.06;
                    material.roughness = clamp(0.075 + abs(waveHeight) * 0.04, 0.05, 0.16);
                    material.reflectance = 0.92;

                    // Organic, silky ripple-broken golden lantern reflection streaks (irrational frequencies -> zero grid pattern!)
                    float outerBias = smoothstep(0.28, 0.94, uv.x);
                    float lanternSpot = pow(0.5 + 0.5 * cos(wz * 1.0472), 3.0);
                    float warp = sin(wz * 1.73 + wx * 3.17 + t * 1.9) + 0.6 * cos(wz * 2.91 - wx * 4.43 - t * 1.4);
                    float silkyGlint = smoothstep(0.35, 1.35, warp) * (0.45 + 0.55 * sin(wx * 2.3 + wz * 0.85 + t * 2.2));
                    float glint = outerBias * lanternSpot * (0.10 + 0.42 * max(0.0, silkyGlint)) * materialParams.uLanternStrength;
                    material.emissive = vec4(materialParams.uLanternTint * glint, 0.0);
                }
                """.trimIndent()
            )
            .build()

        waterMaterial = Material.Builder()
            .payload(waterPkg.buffer, waterPkg.buffer.remaining())
            .build(engine)
        waterMatInstance = waterMaterial.createInstance()

        // 2. Soft Glowing Golden Light Mote / Spark / Cape Trail Shader (additive radial star glow!)
        val motePkg = MaterialBuilder()
            .name("GoldenLightMote")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.ADD)
            .doubleSided(true)
            .depthWrite(false)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uIntensity")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uColor")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    vec2 d = getUV0() - vec2(0.5, 0.5);
                    float r = length(d) * 2.0;
                    float glow = pow(clamp(1.0 - r, 0.0, 1.0), 2.5);
                    vec3 col = materialParams.uColor * glow * materialParams.uIntensity;
                    material.baseColor = vec4(col, glow);
                }
                """.trimIndent()
            )
            .build()

        moteMaterial = Material.Builder()
            .payload(motePkg.buffer, motePkg.buffer.remaining())
            .build(engine)
        moteMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 0.85f)
            setParameter("uColor", 1.0f, 0.88f, 0.52f)
        }
        burstMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 1.65f)
            setParameter("uColor", 1.0f, 0.90f, 0.45f)
        }
        trailMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 0.80f)
            setParameter("uColor", 1.0f, 0.84f, 0.42f)
        }
        lanternHaloMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 0.92f)
            setParameter("uColor", 1.0f, 0.62f, 0.16f)
        }
        noorOrbMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 1.45f)
            setParameter("uColor", 1.0f, 0.90f, 0.46f)
        }
        guideMatInstance = moteMaterial.createInstance().apply {
            setParameter("uIntensity", 0.52f)
            setParameter("uColor", 1.0f, 0.82f, 0.42f)
        }

        // 3. Peaceful Dawn Dove Silhouette Shader
        val dovePkg = MaterialBuilder()
            .name("DawnDoveSilhouette")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.OPAQUE)
            .doubleSided(true)
            .depthWrite(true)
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uColor")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    material.baseColor = vec4(materialParams.uColor, 1.0);
                }
                """.trimIndent()
            )
            .build()
        doveMaterial = Material.Builder()
            .payload(dovePkg.buffer, dovePkg.buffer.remaining())
            .build(engine)
        doveMatInstance = doveMaterial.createInstance().apply {
            setParameter("uColor", 0.96f, 0.90f, 0.82f)
        }

        // Water strip mesh: horizontal plane (+Y normal -> tangent frame quaternion for +Y normal!)
        // In Filament, TANGENTS expects FLOAT4 quaternion (x, y, z, w) rotating +Z normal to target normal (+Y = -90 deg around X -> (-0.7071, 0, 0, 0.7071))
        val qx = -0.70710677f
        val qw = 0.70710677f
        val wVerts = floatArrayOf(
            // x, y, z,       u, v,     qx, qy, qz, qw
            0f, 0f,   8f,    0f, 0f,    qx, 0f, 0f, qw,
            1f, 0f,   8f,    1f, 0f,    qx, 0f, 0f, qw,
            1f, 0f, -84f,    1f, 1f,    qx, 0f, 0f, qw,
            0f, 0f, -84f,    0f, 1f,    qx, 0f, 0f, qw
        )
        val wVbuf = ByteBuffer.allocateDirect(wVerts.size * 4).order(ByteOrder.nativeOrder())
        wVbuf.asFloatBuffer().put(wVerts)
        wVbuf.rewind()
        waterVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 36)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 36)
            .attribute(VertexBuffer.VertexAttribute.TANGENTS, 0, VertexBuffer.AttributeType.FLOAT4, 20, 36)
            .build(engine)
        waterVb.setBufferAt(engine, 0, wVbuf)

        val quadIdx = shortArrayOf(0, 1, 2, 0, 2, 3)
        val iBuf = ByteBuffer.allocateDirect(quadIdx.size * 2).order(ByteOrder.nativeOrder())
        iBuf.asShortBuffer().put(quadIdx)
        iBuf.rewind()
        waterIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        waterIb.setBuffer(engine, iBuf)

        // Build left & right flanking PBR pool renderables with REAL SHADOW RECEPTION!
        for (entity in intArrayOf(leftPoolEntity, rightPoolEntity)) {
            engine.transformManager.create(entity)
            RenderableManager.Builder(1)
                .boundingBox(Box(0.5f, 0f, -38f, 1.5f, 0.2f, 50f))
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, waterVb, waterIb, 0, 6)
                .material(0, waterMatInstance)
                .castShadows(false)
                .receiveShadows(true)
                .culling(false)
                .priority(4)
                .build(engine, entity)
        }

        // Mote / Spark / Trail quad
        val mVerts = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f,
             0.5f, -0.5f, 0f, 1f, 0f,
             0.5f,  0.5f, 0f, 1f, 1f,
            -0.5f,  0.5f, 0f, 0f, 1f
        )
        val mVbuf = ByteBuffer.allocateDirect(mVerts.size * 4).order(ByteOrder.nativeOrder())
        mVbuf.asFloatBuffer().put(mVerts)
        mVbuf.rewind()
        moteVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 20)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 20)
            .build(engine)
        moteVb.setBufferAt(engine, 0, mVbuf)

        val mIbuf = ByteBuffer.allocateDirect(quadIdx.size * 2).order(ByteOrder.nativeOrder())
        mIbuf.asShortBuffer().put(quadIdx)
        mIbuf.rewind()
        moteIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        moteIb.setBuffer(engine, mIbuf)

        fun buildMoteRenderables(entities: IntArray, matInst: MaterialInstance) {
            for (e in entities) {
                engine.transformManager.create(e)
                RenderableManager.Builder(1)
                    .boundingBox(Box(0f, 0f, 0f, 0.35f, 0.35f, 0.35f))
                    .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, moteVb, moteIb, 0, 6)
                    .material(0, matInst)
                    .castShadows(false)
                    .receiveShadows(false)
                    .culling(false)
                    .priority(6)
                    .build(engine, e)
            }
        }
        buildMoteRenderables(moteEntities, moteMatInstance)
        buildMoteRenderables(burstEntities, burstMatInstance)
        buildMoteRenderables(trailEntities, trailMatInstance)
        buildMoteRenderables(lanternHaloEntities, lanternHaloMatInstance)
        buildMoteRenderables(noorOrbEntities, noorOrbMatInstance)
        buildMoteRenderables(guideEntities, guideMatInstance)

        // Simple graceful gull/dove V-wing 2-triangle mesh
        val dVerts = floatArrayOf(
            // center body front/back & left/right swept wing tips
             0.00f,  0.00f, -0.22f,
             0.00f, -0.02f,  0.18f,
            -0.55f,  0.16f,  0.06f,
             0.55f,  0.16f,  0.06f
        )
        val dVbuf = ByteBuffer.allocateDirect(dVerts.size * 4).order(ByteOrder.nativeOrder())
        dVbuf.asFloatBuffer().put(dVerts)
        dVbuf.rewind()
        doveVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 12)
            .build(engine)
        doveVb.setBufferAt(engine, 0, dVbuf)

        val dIdx = shortArrayOf(0, 2, 1, 0, 1, 3)
        val dIbuf = ByteBuffer.allocateDirect(dIdx.size * 2).order(ByteOrder.nativeOrder())
        dIbuf.asShortBuffer().put(dIdx)
        dIbuf.rewind()
        doveIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        doveIb.setBuffer(engine, dIbuf)

        for (e in doveEntities) {
            engine.transformManager.create(e)
            RenderableManager.Builder(1)
                .boundingBox(Box(0f, 0f, 0f, 0.6f, 0.3f, 0.4f))
                .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, doveVb, doveIb, 0, 6)
                .material(0, doveMatInstance)
                .castShadows(false)
                .receiveShadows(false)
                .culling(false)
                .priority(5)
                .build(engine, e)
        }
    }

    /**
     * Triggers a radiant 3D golden spark shower exploding outward when leaping through a medallion!
     */
    fun triggerCollectBurst(x: Float, y: Float, z: Float) {
        burstOriginX = x
        burstOriginY = y
        burstOriginZ = z
        burstAgeSec = 0f
    }

    /**
     * Updates PBR mirror water, floating golden light motes, 3D collect spark burst,
     * cape Noor-Flow trail embers, and soaring horizon doves.
     */
    fun update(
        timeSec: Float,
        dt: Float,
        runnerX: Float,
        runnerY: Float,
        runnerZ: Float,
        worldProgress: Float,
        flowIntensity: Float,
        showWaterPools: Boolean,
        isZone4Oasis: Boolean,
        showMotes: Boolean,
        showTrailAndDoves: Boolean
    ) {
        // 1. Physically-Based Reflecting Pools
        if (showWaterPools) {
            if (!poolsVisible) {
                scene.addEntity(leftPoolEntity)
                scene.addEntity(rightPoolEntity)
                poolsVisible = true
            }
            waterMatInstance.setParameter("uTime", timeSec)
            waterMatInstance.setParameter("uScrollZ", runnerZ)

            if (isZone4Oasis) {
                // Sunlit crystal turquoise oasis water with warm golden sun glints
                waterMatInstance.setParameter("uDeepColor", 0.02f, 0.22f, 0.28f)
                waterMatInstance.setParameter("uShallowTint", 0.08f, 0.44f, 0.48f)
                waterMatInstance.setParameter("uLanternTint", 1.00f, 0.90f, 0.62f)
                waterMatInstance.setParameter("uLanternStrength", 0.35f)
            } else {
                // Deep dark-glass midnight indigo reflecting pool (realistic glossy mirror with delicate lantern glints!)
                waterMatInstance.setParameter("uDeepColor", 0.015f, 0.028f, 0.075f)
                waterMatInstance.setParameter("uShallowTint", 0.045f, 0.075f, 0.165f)
                waterMatInstance.setParameter("uLanternTint", 1.00f, 0.72f, 0.28f)
                waterMatInstance.setParameter("uLanternStrength", 0.95f)
            }

            val innerEdge = if (isZone4Oasis) 2.08f else 2.04f
            val poolWidth = if (isZone4Oasis) 1.78f else 2.28f
            val waterY = -0.05f

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, innerEdge, waterY, runnerZ)
            Matrix.scaleM(tmpMat, 0, poolWidth, 1f, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(rightPoolEntity), tmpMat)

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, -innerEdge, waterY, runnerZ)
            Matrix.scaleM(tmpMat, 0, -poolWidth, 1f, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(leftPoolEntity), tmpMat)
        } else if (poolsVisible) {
            scene.removeEntity(leftPoolEntity)
            scene.removeEntity(rightPoolEntity)
            poolsVisible = false
        }

        // 2. Varied Ambient Golden Motes that organically come and go (calm empty spells + gentle firefly drifts!)
        val ambientWave = ((sin(timeSec * 0.24f) * 0.5f + 0.5f) - 0.32f) / 0.68f
        val showWaveMotes = showMotes && ambientWave > 0.04f
        if (showWaveMotes) {
            if (!motesVisible) {
                for (e in moteEntities) scene.addEntity(e)
                motesVisible = true
            }
            val env = ambientWave.coerceIn(0f, 1f)
            moteMatInstance.setParameter("uIntensity", (0.55f + 0.25f * sin(timeSec * 1.6f)) * env)
            for (i in 0 until moteCount) {
                val seed = moteSeeds[i]
                val phase = timeSec * (0.35f + seed * 0.35f) + i * 2.1f
                val mx = sin(phase * 0.7f + i) * (1.8f + seed * 2.4f)
                val my = 0.85f + ((timeSec * (0.22f + seed * 0.22f) + seed * 4.5f) % 3.6f)
                val mz = runnerZ - 2.0f - ((i.toFloat() / moteCount) * 28.0f)
                val sz = (0.055f + 0.045f * (0.5f + 0.5f * sin(phase * 1.8f))) * env

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, mx, my, mz)
                Matrix.scaleM(tmpMat, 0, sz, sz, sz)
                engine.transformManager.setTransform(engine.transformManager.getInstance(moteEntities[i]), tmpMat)
            }
        } else if (motesVisible) {
            for (e in moteEntities) scene.removeEntity(e)
            motesVisible = false
        }

        // 3. Rich 18-spark Concentric Fibonacci Starburst on Circular Medallion Hit!
        if (burstAgeSec < burstLifeSec) {
            burstAgeSec += dt
            val t = (burstAgeSec / burstLifeSec).coerceIn(0f, 1f)
            if (!burstVisible) {
                for (e in burstEntities) scene.addEntity(e)
                burstVisible = true
            }
            val easeOut = 1f - (1f - t) * (1f - t) * (1f - t)
            val fade = (1f - t) * (1f - t)
            burstMatInstance.setParameter("uIntensity", 1.95f * fade)
            for (i in 0 until burstCount) {
                val isOuterRing = i % 2 == 0
                val ringIndex = i / 2
                val ringTotal = burstCount / 2
                val baseAngle = (ringIndex.toFloat() / ringTotal) * (2f * PI.toFloat()) + (if (isOuterRing) 0f else 0.35f)
                val angle = baseAngle + t * (if (isOuterRing) 1.65f else -1.15f)
                val maxR = if (isOuterRing) 2.25f else 1.35f
                val radius = 0.22f + maxR * easeOut
                val px = burstOriginX + cos(angle) * radius
                val py = burstOriginY + sin(angle) * radius * 0.78f + t * (if (isOuterRing) 0.75f else 0.42f)
                val pz = burstOriginZ - t * 0.85f
                val sz = (if (isOuterRing) 0.145f else 0.105f) * (0.35f + 0.85f * fade)

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, px, py, pz)
                Matrix.scaleM(tmpMat, 0, sz, sz, sz)
                engine.transformManager.setTransform(engine.transformManager.getInstance(burstEntities[i]), tmpMat)
            }
        } else if (burstVisible) {
            for (e in burstEntities) scene.removeEntity(e)
            burstVisible = false
        }

        // 4. Brief Cape Noor-Flow Wisps (ONLY appear softly right after a leap, then vanish during calm cruise!)
        val showWisps = showTrailAndDoves && (runnerY > 0.08f || burstAgeSec < 1.1f)
        if (showWisps) {
            if (!trailVisible) {
                for (e in trailEntities) scene.addEntity(e)
                trailVisible = true
            }
            val wispAlpha = if (runnerY > 0.08f) 0.72f else ((1.1f - burstAgeSec) / 1.1f).coerceIn(0f, 0.72f)
            trailMatInstance.setParameter("uIntensity", wispAlpha)
            for (i in 0 until trailCount) {
                val u = ((timeSec * 1.4f + i.toFloat() / trailCount) % 1.0f)
                val driftX = -0.20f - u * 0.50f
                val px = runnerX + driftX
                val py = runnerY + 0.85f + u * 0.40f
                val pz = runnerZ + 0.35f + u * 1.8f
                val sz = (0.085f * (1f - u) + 0.02f)

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, px, py, pz)
                Matrix.scaleM(tmpMat, 0, sz, sz, sz)
                engine.transformManager.setTransform(engine.transformManager.getInstance(trailEntities[i]), tmpMat)
            }
        } else if (trailVisible) {
            for (e in trailEntities) scene.removeEntity(e)
            trailVisible = false
        }

        // 5. Peaceful Soaring Horizon Doves (Zones 2–4, high above the colonnades!)
        val showDoves = showTrailAndDoves && worldProgress > 0.22f
        if (showDoves) {
            if (!dovesVisible) {
                for (e in doveEntities) scene.addEntity(e)
                dovesVisible = true
            }
            val warmFactor = ((worldProgress - 0.22f) / 0.6f).coerceIn(0f, 1f)
            doveMatInstance.setParameter(
                "uColor",
                0.78f + 0.20f * warmFactor,
                0.72f + 0.22f * warmFactor,
                0.76f + 0.14f * warmFactor
            )
            for (i in 0 until doveCount) {
                val cycle = (timeSec * 0.26f + i * 0.19f) % 1.0f
                val glideX = -11.0f + cycle * 22.0f + sin(timeSec * 0.9f + i) * 0.8f
                val glideY = 7.4f + (i % 3) * 1.35f + sin(timeSec * 1.6f + i * 1.4f) * 0.45f
                val glideZ = runnerZ - 26.0f - (i * 4.5f)
                val flapScaleY = 0.45f + 0.85f * sin(timeSec * 6.8f + i * 1.9f)

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, glideX, glideY, glideZ)
                Matrix.rotateM(tmpMat, 0, -24f, 0f, 1f, 0f)
                Matrix.scaleM(tmpMat, 0, 0.75f, max(0.18f, flapScaleY), 0.75f)
                engine.transformManager.setTransform(engine.transformManager.getInstance(doveEntities[i]), tmpMat)
            }
        } else if (dovesVisible) {
            for (e in doveEntities) scene.removeEntity(e)
            dovesVisible = false
        }
    }

    /**
     * Updates warm pulsing amber halo glows around hanging courtyard lanterns & portal lanterns!
     */
    fun updateLanternHalos(
        timeSec: Float,
        runnerZ: Float,
        worldProgress: Float,
        showHalos: Boolean
    ) {
        if (!showHalos || worldProgress > 0.78f) {
            if (lanternHalosVisible) {
                for (e in lanternHaloEntities) scene.removeEntity(e)
                lanternHalosVisible = false
            }
            return
        }
        if (!lanternHalosVisible) {
            for (e in lanternHaloEntities) scene.addEntity(e)
            lanternHalosVisible = true
        }
        val dawnFade = (1f - ((worldProgress - 0.52f) / 0.26f).coerceIn(0f, 1f))
        val flicker = 0.88f + 0.12f * sin(timeSec * 4.2f) + 0.05f * sin(timeSec * 9.7f)
        lanternHaloMatInstance.setParameter("uIntensity", 1.05f * dawnFade * flicker)

        val baseBayIdx = kotlin.math.floor(runnerZ / 12.0f).toInt()
        var slot = 0
        for (bayOff in 0..3) {
            val bayIdx = baseBayIdx - bayOff
            val bayZ = bayIdx * 12.0f
            val isCloister = kotlin.math.abs(bayIdx) % 4 == 3 || worldProgress >= 0.25f
            val sideX = if (isCloister) 2.18f else 3.55f
            val lampY = if (isCloister) 3.58f else 3.52f
            val lampZ = if (isCloister) bayZ - 0.2f else bayZ

            for (sign in intArrayOf(-1, 1)) {
                if (slot < lanternHaloCount) {
                    val scale = 1.95f + 0.14f * sin(timeSec * 2.8f + slot * 1.1f)
                    Matrix.setIdentityM(tmpMat, 0)
                    Matrix.translateM(tmpMat, 0, sign * sideX, lampY, lampZ)
                    Matrix.scaleM(tmpMat, 0, scale, scale, 1f)
                    engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
                    slot++
                }
            }

            // Portal keystone lantern halo on Zone 1 portal arches
            if (worldProgress < 0.26f && kotlin.math.abs(bayIdx) % 3 == 2 && slot < lanternHaloCount) {
                val pScale = 2.35f + 0.16f * sin(timeSec * 2.3f + bayIdx)
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0f, 3.92f, bayZ - 6.0f)
                Matrix.scaleM(tmpMat, 0, pScale, pScale, 1f)
                engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
                slot++
            }
        }
        // Hide any unused halo slots cleanly
        while (slot < lanternHaloCount) {
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.scaleM(tmpMat, 0, 0f, 0f, 0f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
            slot++
        }
    }

    /**
     * Updates Subway Surfers / Temple Run inspired collectible Noor Orbs & guiding floor trail.
     * Returns true if the runner carved through a bonus Noor Orb this frame!
     */
    fun updateNoorOrbsAndGuide(
        timeSec: Float,
        runnerX: Float,
        runnerY: Float,
        runnerZ: Float,
        targetMedX: Float,
        targetMedZ: Float,
        active: Boolean
    ): Boolean {
        if (!active) {
            if (noorOrbsVisible) {
                for (e in noorOrbEntities) scene.removeEntity(e)
                noorOrbsVisible = false
            }
            if (guidesVisible) {
                for (e in guideEntities) scene.removeEntity(e)
                guidesVisible = false
            }
            return false
        }
        if (!noorOrbsVisible) {
            for (e in noorOrbEntities) scene.addEntity(e)
            noorOrbsVisible = true
            for (i in 0 until noorOrbCount) {
                val lane = when ((i + 1) % 3) { 0 -> -1.05f; 1 -> 1.05f; else -> 0f }
                noorOrbX[i] = lane
                noorOrbZ[i] = runnerZ - 9.0f - i * 5.2f
                noorOrbCollected[i] = false
                nextOrbSeq = i + 1
            }
        }
        if (!guidesVisible) {
            for (e in guideEntities) scene.addEntity(e)
            guidesVisible = true
        }

        // 1. Subtle golden guiding trail leading from runner toward next medallion lane
        guideMatInstance.setParameter("uIntensity", 0.58f + 0.14f * sin(timeSec * 3.4f))
        for (i in 0 until guideCount) {
            val u = (i + 1).toFloat() / (guideCount + 1).toFloat()
            val gx = runnerX + (targetMedX - runnerX) * u
            val gz = runnerZ + (targetMedZ - runnerZ) * u
            val gy = 0.24f + sin(timeSec * 4.0f - i * 0.9f) * 0.05f
            val gScale = 0.22f * (0.75f + 0.3f * sin(timeSec * 4.0f - i * 0.8f))
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, gx, gy, gz)
            Matrix.scaleM(tmpMat, 0, gScale, gScale, gScale)
            engine.transformManager.setTransform(engine.transformManager.getInstance(guideEntities[i]), tmpMat)
        }

        // 2. Collectible Bonus Noor Orbs on side & center lanes
        var collectedAny = false
        noorOrbMatInstance.setParameter("uIntensity", 1.38f + 0.22f * sin(timeSec * 4.5f))
        for (i in 0 until noorOrbCount) {
            if (noorOrbZ[i] > runnerZ + 2.5f) {
                val lane = when (nextOrbSeq % 5) {
                    0 -> -1.05f
                    1 -> 1.05f
                    2 -> 0.0f
                    3 -> 1.05f
                    else -> -1.05f
                }
                nextOrbSeq++
                noorOrbX[i] = lane
                noorOrbZ[i] = runnerZ - 26.0f - (i % 3) * 4.2f
                noorOrbCollected[i] = false
            }

            if (!noorOrbCollected[i]) {
                val dx = kotlin.math.abs(runnerX - noorOrbX[i])
                val dz = kotlin.math.abs(runnerZ - noorOrbZ[i])
                if (dx < 0.72f && dz < 0.95f && runnerY < 1.35f) {
                    noorOrbCollected[i] = true
                    collectedAny = true
                    triggerCollectBurst(noorOrbX[i], 0.88f, noorOrbZ[i])
                }
            }

            if (noorOrbCollected[i]) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.scaleM(tmpMat, 0, 0f, 0f, 0f)
            } else {
                val bobY = 0.78f + sin(timeSec * 3.1f + i * 1.4f) * 0.14f
                val orbSize = 0.42f + 0.06f * sin(timeSec * 4.2f + i)
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, noorOrbX[i], bobY, noorOrbZ[i])
                Matrix.scaleM(tmpMat, 0, orbSize, orbSize, orbSize)
            }
            engine.transformManager.setTransform(engine.transformManager.getInstance(noorOrbEntities[i]), tmpMat)
        }
        return collectedAny
    }

    fun resetNoorOrbs() {
        noorOrbsVisible = false
        for (e in noorOrbEntities) scene.removeEntity(e)
    }

    fun updateSanctuaryWater(timeSec: Float, dt: Float, atmosphereProgress: Float) {
        // Sanctuary Chahar-Bagh channels are baked millimeter-exact into sanctuary_oasis_courtyard.glb;
        // drive floating golden light motes & soaring doves cleanly without overhanging runner water quads!
        update(
            timeSec = timeSec,
            dt = dt,
            runnerX = 0f,
            runnerY = 0f,
            runnerZ = 4.0f,
            worldProgress = atmosphereProgress,
            flowIntensity = 0f,
            showWaterPools = false,
            isZone4Oasis = atmosphereProgress >= 0.5f,
            showMotes = true,
            showTrailAndDoves = atmosphereProgress >= 0.25f
        )
    }

    fun destroy() {
        if (poolsVisible) {
            scene.removeEntity(leftPoolEntity)
            scene.removeEntity(rightPoolEntity)
        }
        if (motesVisible) for (e in moteEntities) scene.removeEntity(e)
        if (burstVisible) for (e in burstEntities) scene.removeEntity(e)
        if (trailVisible) for (e in trailEntities) scene.removeEntity(e)
        if (dovesVisible) for (e in doveEntities) scene.removeEntity(e)
        if (lanternHalosVisible) for (e in lanternHaloEntities) scene.removeEntity(e)
        if (noorOrbsVisible) for (e in noorOrbEntities) scene.removeEntity(e)
        if (guidesVisible) for (e in guideEntities) scene.removeEntity(e)

        fun destroyList(arr: IntArray) {
            for (e in arr) {
                engine.destroyEntity(e)
                EntityManager.get().destroy(e)
            }
        }
        destroyList(intArrayOf(leftPoolEntity, rightPoolEntity))
        destroyList(moteEntities)
        destroyList(burstEntities)
        destroyList(trailEntities)
        destroyList(doveEntities)
        destroyList(lanternHaloEntities)
        destroyList(noorOrbEntities)
        destroyList(guideEntities)

        engine.destroyMaterialInstance(waterMatInstance)
        engine.destroyMaterialInstance(moteMatInstance)
        engine.destroyMaterialInstance(burstMatInstance)
        engine.destroyMaterialInstance(trailMatInstance)
        engine.destroyMaterialInstance(lanternHaloMatInstance)
        engine.destroyMaterialInstance(noorOrbMatInstance)
        engine.destroyMaterialInstance(guideMatInstance)
        engine.destroyMaterialInstance(doveMatInstance)
        engine.destroyMaterial(waterMaterial)
        engine.destroyMaterial(moteMaterial)
        engine.destroyMaterial(doveMaterial)
        engine.destroyVertexBuffer(waterVb)
        engine.destroyIndexBuffer(waterIb)
        engine.destroyVertexBuffer(moteVb)
        engine.destroyIndexBuffer(moteIb)
        engine.destroyVertexBuffer(doveVb)
        engine.destroyIndexBuffer(doveIb)
    }
}
