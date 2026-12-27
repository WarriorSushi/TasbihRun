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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * Premium Physically-Based Flowing & Rippling Water Engine + Restrained Impact Micro-Sparks.
 *
 * - ZERO random floating ambient particles, zero blurry floor dots, zero random clutter!
 * - Flanking water pools (Zones 1 & 4) and 4-way Chahar-Bagh Oasis channels feature:
 *   1. Visible downstream directional water flow & multi-octave normal-mapped surface ripples
 *   2. Periodic expanding concentric water-droplet ripple rings
 *   3. Animated underwater stone-bed light caustics & crisp stone-curb meniscus shimmer
 *   4. Glossy real-time sky, column & lantern specular crest reflections
 * - Tight, purposeful 8-spark golden burst strictly at the exact instant a 3D golden globe is hit.
 */
class AnimatedWaterAndMotes(
    private val engine: Engine,
    private val scene: Scene
) {
    private val waterMaterial: Material
    private val waterMatInstance: MaterialInstance
    private val sparkMaterial: Material
    private val burstMatInstance: MaterialInstance
    private val lanternHaloMatInstance: MaterialInstance
    private val doveMaterial: Material
    private val doveMatInstance: MaterialInstance

    // Flanking endless-runner water channels (left & right)
    private val waterVb: VertexBuffer
    private val waterIb: IndexBuffer
    private val leftPoolEntity: Int = EntityManager.get().create()
    private val rightPoolEntity: Int = EntityManager.get().create()
    private var poolsVisible = false

    // Exact 4-quadrant Chahar-Bagh Sanctuary flowing water channels (zero overhang!)
    private val sanctuaryWaterVb: VertexBuffer
    private val sanctuaryWaterIb: IndexBuffer
    private val sanctuaryWaterEntity: Int = EntityManager.get().create()
    private var sanctuaryWaterVisible = false

    // Restrained, purposeful 8-spark golden impact burst ONLY when a 3D golden globe is hit!
    private val sparkVb: VertexBuffer
    private val sparkIb: IndexBuffer
    private val burstCount = 8
    private val burstEntities = IntArray(burstCount) { EntityManager.get().create() }
    private var burstVisible = false
    private var burstAgeSec = 99f
    private val burstLifeSec = 0.44f
    private var burstOriginX = 0f
    private var burstOriginY = 1.3f
    private var burstOriginZ = 0f

    // Tight warm candle glow centered strictly inside hanging brass lanterns
    private val lanternHaloCount = 10
    private val lanternHaloEntities = IntArray(lanternHaloCount) { EntityManager.get().create() }
    private var lanternHalosVisible = false

    // Subtle soaring horizon birds high in the dawn sky (Zones 2-4)
    private val doveVb: VertexBuffer
    private val doveIb: IndexBuffer
    private val doveCount = 5
    private val doveEntities = IntArray(doveCount) { EntityManager.get().create() }
    private var dovesVisible = false

    private val tmpMat = FloatArray(16)

    init {
        MaterialBuilder.init()

        // 1. AAA Flowing & Rippling PBR Water Shader (directional current + concentric ring ripples + underwater caustics + curb meniscus!)
        val waterPkg = MaterialBuilder()
            .name("PbrFlowingOasisWater")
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
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uCausticTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uHighlightTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uHighlightStrength")
            .material(
                """
                void material(inout MaterialInputs material) {
                    vec2 uv = getUV0();
                    float wx = uv.x * 2.3;
                    float wz = uv.y * 92.0 - materialParams.uScrollZ;
                    float t = materialParams.uTime;

                    // Domain-warped organic multi-directional water current (zero parallel zebra stripes!)
                    float flow1 = wz + t * 2.15;
                    float flow2 = wz + t * 1.35;
                    float warpX = wx + 0.22 * sin(flow1 * 0.85) + 0.14 * cos(flow2 * 1.45);
                    float warpZ = flow1 + 0.35 * sin(wx * 2.4 - t * 1.1);

                    // 3 intersecting 2D wavelet octaves flowing downstream
                    float h1 = sin(warpX * 4.2 + sin(warpZ * 1.5)) * cos(warpZ * 1.9 - wx * 1.3);
                    float h2 = sin(warpX * 7.8 - flow2 * 2.7) * sin(wx * 5.3 + flow1 * 2.3);
                    float h3 = cos((warpX + warpZ * 0.35) * 11.5 - t * 3.2);

                    float slopeX = (h1 * 0.052 + h2 * 0.034 + h3 * 0.018);
                    float slopeY = (cos(warpZ * 2.1 + wx * 3.1) * 0.046 + h2 * 0.030 - h3 * 0.016);

                    // Periodic expanding concentric water-drop ripple rings drifting downstream!
                    float cellA = floor((wz + t * 0.55) / 5.5);
                    vec2 centerA = vec2(1.15 + 0.42 * sin(cellA * 4.13), cellA * 5.5 + 2.75 - t * 0.55);
                    float distA = length(vec2(wx, wz) - centerA);
                    float phaseA = fract(t * 0.38 + fract(cellA * 0.618));
                    float radA = phaseA * 2.05;
                    float envA = (1.0 - phaseA) * exp(-abs(distA - radA) * 8.2);
                    float ringA = sin((distA - radA) * 26.0) * envA;
                    vec2 dirA = normalize(vec2(wx, wz) - centerA + vec2(0.0001));

                    vec2 totalSlope = vec2(slopeX, slopeY) + dirA * (ringA * 0.080);
                    material.normal = normalize(vec3(totalSlope.x, totalSlope.y, 1.0));
                    prepareMaterial(material);

                    // Smooth depth transition from carved limestone curbs into deep sapphire/turquoise basin
                    float edgeDist = min(uv.x, 1.0 - uv.x);
                    float shallowMask = 1.0 - smoothstep(0.0, 0.30, edgeDist);

                    // Organic cellular-interference underwater caustics (soft mottled light webs)
                    float ca = sin(warpX * 6.4 + flow1 * 1.9) + cos(wx * 5.7 - flow2 * 2.2);
                    float cb = sin((warpX * 4.8 - warpZ * 1.6) + t * 1.7) * cos(warpX * 7.1 + warpZ * 1.3);
                    float caustic = pow(clamp(0.32 + 0.34 * ca * cb, 0.0, 1.0), 2.8);

                    vec3 baseWater = mix(
                        materialParams.uDeepColor,
                        materialParams.uShallowTint,
                        clamp(0.22 + shallowMask * 0.55 + (h1 * 0.5 + 0.5) * 0.16, 0.0, 1.0)
                    );
                    baseWater += materialParams.uCausticTint * (caustic * (0.22 + 0.18 * shallowMask));

                    // Silky rippling water meniscus right along the stone curb + delicate ring crest glint
                    float curbRipple = 0.55 + 0.45 * sin(flow1 * 3.4 + sin(wx * 5.0) * 1.5);
                    float curbMeniscus = (1.0 - smoothstep(0.0, 0.042, edgeDist)) * curbRipple;
                    baseWater += materialParams.uHighlightTint * (curbMeniscus * 0.24 + max(0.0, ringA) * 0.22);

                    material.baseColor = vec4(baseWater, 1.0);
                    material.metallic = 0.04;
                    material.roughness = 0.052;
                    material.reflectance = 0.96;

                    // Subtle organic pinpoint sparkles ONLY on 2D wavelet intersections & circular ripple rings!
                    float peakGlint = pow(clamp(h1 * h2 + 0.28, 0.0, 1.0), 6.0);
                    float shimmer = (peakGlint * 0.42 + max(0.0, ringA) * 0.42 + curbMeniscus * 0.14) * materialParams.uHighlightStrength;
                    material.emissive = vec4(materialParams.uHighlightTint * shimmer, 0.0);
                }
                """.trimIndent()
            )
            .build()

        waterMaterial = Material.Builder()
            .payload(waterPkg.buffer, waterPkg.buffer.remaining())
            .build(engine)
        waterMatInstance = waterMaterial.createInstance()

        // 2. Clean Radial Spark / Tight Lantern Candle Core Shader
        val sparkPkg = MaterialBuilder()
            .name("CleanGoldenSpark")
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
                    float glow = pow(clamp(1.0 - r, 0.0, 1.0), 3.0);
                    vec3 col = materialParams.uColor * glow * materialParams.uIntensity;
                    material.baseColor = vec4(col, glow);
                }
                """.trimIndent()
            )
            .build()

        sparkMaterial = Material.Builder()
            .payload(sparkPkg.buffer, sparkPkg.buffer.remaining())
            .build(engine)
        burstMatInstance = sparkMaterial.createInstance().apply {
            setParameter("uIntensity", 1.55f)
            setParameter("uColor", 1.0f, 0.88f, 0.42f)
        }
        lanternHaloMatInstance = sparkMaterial.createInstance().apply {
            setParameter("uIntensity", 0.72f)
            setParameter("uColor", 1.0f, 0.64f, 0.18f)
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

        // Tangent frame quaternion rotating +Z normal to +Y horizontal water surface
        val qx = -0.70710677f
        val qw = 0.70710677f

        // Endless runner flanking water strip mesh
        val wVerts = floatArrayOf(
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

        // Exact 4-quadrant Chahar-Bagh Sanctuary flowing water mesh (16 vertices, 24 indices — fits millimeter-exact inside curbs!)
        // Blender Y maps to glTF -Z: North channel z in [-11.5, -2.7], South z in [2.7, 11.5], East x in [2.7, 11.5], West x in [-11.5, -2.7]
        val sVerts = floatArrayOf(
            // North channel (uv.x across width, uv.y along length)
            -1.06f, -0.05f,  -2.70f,   0f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,  -2.70f,   1f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f, -11.50f,   1f, 0.10f,   qx, 0f, 0f, qw,
            -1.06f, -0.05f, -11.50f,   0f, 0.10f,   qx, 0f, 0f, qw,
            // South channel
            -1.06f, -0.05f,  11.50f,   0f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,  11.50f,   1f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,   2.70f,   1f, 0.10f,   qx, 0f, 0f, qw,
            -1.06f, -0.05f,   2.70f,   0f, 0.10f,   qx, 0f, 0f, qw,
            // East channel (uv.x across Z width, uv.y along X length so ripples flow radially outward from center octagon!)
             2.70f, -0.05f,  -1.06f,   0f, 0.00f,   qx, 0f, 0f, qw,
             2.70f, -0.05f,   1.06f,   1f, 0.00f,   qx, 0f, 0f, qw,
            11.50f, -0.05f,   1.06f,   1f, 0.10f,   qx, 0f, 0f, qw,
            11.50f, -0.05f,  -1.06f,   0f, 0.10f,   qx, 0f, 0f, qw,
            // West channel
            -2.70f, -0.05f,   1.06f,   0f, 0.00f,   qx, 0f, 0f, qw,
            -2.70f, -0.05f,  -1.06f,   1f, 0.00f,   qx, 0f, 0f, qw,
           -11.50f, -0.05f,  -1.06f,   1f, 0.10f,   qx, 0f, 0f, qw,
           -11.50f, -0.05f,   1.06f,   0f, 0.10f,   qx, 0f, 0f, qw
        )
        val sVbuf = ByteBuffer.allocateDirect(sVerts.size * 4).order(ByteOrder.nativeOrder())
        sVbuf.asFloatBuffer().put(sVerts)
        sVbuf.rewind()
        sanctuaryWaterVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(16)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 36)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 36)
            .attribute(VertexBuffer.VertexAttribute.TANGENTS, 0, VertexBuffer.AttributeType.FLOAT4, 20, 36)
            .build(engine)
        sanctuaryWaterVb.setBufferAt(engine, 0, sVbuf)

        val sIdx = shortArrayOf(
            0, 1, 2, 0, 2, 3,
            4, 5, 6, 4, 6, 7,
            8, 9, 10, 8, 10, 11,
            12, 13, 14, 12, 14, 15
        )
        val sIbuf = ByteBuffer.allocateDirect(sIdx.size * 2).order(ByteOrder.nativeOrder())
        sIbuf.asShortBuffer().put(sIdx)
        sIbuf.rewind()
        sanctuaryWaterIb = IndexBuffer.Builder()
            .indexCount(24)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        sanctuaryWaterIb.setBuffer(engine, sIbuf)

        engine.transformManager.create(sanctuaryWaterEntity)
        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 12f, 0.2f, 12f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, sanctuaryWaterVb, sanctuaryWaterIb, 0, 24)
            .material(0, waterMatInstance)
            .castShadows(false)
            .receiveShadows(true)
            .culling(false)
            .priority(4)
            .build(engine, sanctuaryWaterEntity)

        // Spark / Lantern glow quad
        val mVerts = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f,
             0.5f, -0.5f, 0f, 1f, 0f,
             0.5f,  0.5f, 0f, 1f, 1f,
            -0.5f,  0.5f, 0f, 0f, 1f
        )
        val mVbuf = ByteBuffer.allocateDirect(mVerts.size * 4).order(ByteOrder.nativeOrder())
        mVbuf.asFloatBuffer().put(mVerts)
        mVbuf.rewind()
        sparkVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 20)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 20)
            .build(engine)
        sparkVb.setBufferAt(engine, 0, mVbuf)

        val mIbuf = ByteBuffer.allocateDirect(quadIdx.size * 2).order(ByteOrder.nativeOrder())
        mIbuf.asShortBuffer().put(quadIdx)
        mIbuf.rewind()
        sparkIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        sparkIb.setBuffer(engine, mIbuf)

        fun buildQuadRenderables(entities: IntArray, matInst: MaterialInstance) {
            for (e in entities) {
                engine.transformManager.create(e)
                RenderableManager.Builder(1)
                    .boundingBox(Box(0f, 0f, 0f, 0.35f, 0.35f, 0.35f))
                    .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, sparkVb, sparkIb, 0, 6)
                    .material(0, matInst)
                    .castShadows(false)
                    .receiveShadows(false)
                    .culling(false)
                    .priority(6)
                    .build(engine, e)
            }
        }
        buildQuadRenderables(burstEntities, burstMatInstance)
        buildQuadRenderables(lanternHaloEntities, lanternHaloMatInstance)

        // Dawn bird silhouette
        val dVerts = floatArrayOf(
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

    fun triggerCollectBurst(x: Float, y: Float, z: Float) {
        burstOriginX = x
        burstOriginY = y
        burstOriginZ = z
        burstAgeSec = 0f
    }

    private fun applyWaterPalette(timeSec: Float, scrollZ: Float, isDawnOasis: Boolean) {
        waterMatInstance.setParameter("uTime", timeSec)
        waterMatInstance.setParameter("uScrollZ", scrollZ)

        if (isDawnOasis) {
            // Luminous crystal Alhambra emerald-turquoise oasis water with warm golden dawn caustics
            waterMatInstance.setParameter("uDeepColor", 0.03f, 0.24f, 0.31f)
            waterMatInstance.setParameter("uShallowTint", 0.11f, 0.50f, 0.54f)
            waterMatInstance.setParameter("uCausticTint", 0.62f, 0.94f, 0.88f)
            waterMatInstance.setParameter("uHighlightTint", 1.00f, 0.94f, 0.76f)
            waterMatInstance.setParameter("uHighlightStrength", 0.42f)
        } else {
            // Rich moonlit sapphire-teal reflecting pools (clearly shows ripples, caustics & warm golden lantern shimmer — never flat black!)
            waterMatInstance.setParameter("uDeepColor", 0.025f, 0.085f, 0.185f)
            waterMatInstance.setParameter("uShallowTint", 0.075f, 0.215f, 0.340f)
            waterMatInstance.setParameter("uCausticTint", 0.34f, 0.62f, 0.86f)
            waterMatInstance.setParameter("uHighlightTint", 1.00f, 0.84f, 0.50f)
            waterMatInstance.setParameter("uHighlightStrength", 0.52f)
        }
    }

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
        if (sanctuaryWaterVisible) {
            scene.removeEntity(sanctuaryWaterEntity)
            sanctuaryWaterVisible = false
        }

        // 1. Flanking Rippling & Flowing Water Channels
        if (showWaterPools) {
            if (!poolsVisible) {
                scene.addEntity(leftPoolEntity)
                scene.addEntity(rightPoolEntity)
                poolsVisible = true
            }
            applyWaterPalette(timeSec = timeSec, scrollZ = runnerZ, isDawnOasis = isZone4Oasis)

            val innerEdge = if (isZone4Oasis) 2.08f else 2.04f
            val poolWidth = if (isZone4Oasis) 1.78f else 2.28f
            val waterY = -0.045f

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

        // 2. Tight, Tasteful 8-Spark Golden Impact Burst ONLY when hitting a golden globe!
        if (burstAgeSec < burstLifeSec) {
            burstAgeSec += dt
            val t = (burstAgeSec / burstLifeSec).coerceIn(0f, 1f)
            if (!burstVisible) {
                for (e in burstEntities) scene.addEntity(e)
                burstVisible = true
            }
            val easeOut = 1f - (1f - t) * (1f - t)
            val fade = (1f - t) * (1f - t)
            burstMatInstance.setParameter("uIntensity", 1.70f * fade)
            for (i in 0 until burstCount) {
                val angle = (i.toFloat() / burstCount) * (2f * PI.toFloat()) + t * 0.6f
                val radius = 0.14f + 0.92f * easeOut
                val px = burstOriginX + cos(angle) * radius
                val py = burstOriginY + sin(angle) * radius * 0.85f + t * 0.25f
                val pz = burstOriginZ - t * 0.35f
                val sz = 0.085f * (0.35f + 0.65f * fade)

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, px, py, pz)
                Matrix.scaleM(tmpMat, 0, sz, sz, sz)
                engine.transformManager.setTransform(engine.transformManager.getInstance(burstEntities[i]), tmpMat)
            }
        } else if (burstVisible) {
            for (e in burstEntities) scene.removeEntity(e)
            burstVisible = false
        }

        // 3. Peaceful Soaring Horizon Birds high in the distant sky (Zones 2-4)
        val showDoves = showTrailAndDoves && worldProgress > 0.25f
        if (showDoves) {
            if (!dovesVisible) {
                for (e in doveEntities) scene.addEntity(e)
                dovesVisible = true
            }
            val warmFactor = ((worldProgress - 0.25f) / 0.6f).coerceIn(0f, 1f)
            doveMatInstance.setParameter(
                "uColor",
                0.78f + 0.20f * warmFactor,
                0.72f + 0.22f * warmFactor,
                0.76f + 0.14f * warmFactor
            )
            for (i in 0 until doveCount) {
                val cycle = (timeSec * 0.22f + i * 0.21f) % 1.0f
                val glideX = -12.0f + cycle * 24.0f + sin(timeSec * 0.8f + i) * 0.8f
                val glideY = 8.2f + (i % 3) * 1.4f + sin(timeSec * 1.5f + i * 1.4f) * 0.4f
                val glideZ = runnerZ - 32.0f - (i * 5.0f)
                val flapScaleY = 0.45f + 0.80f * sin(timeSec * 6.5f + i * 1.9f)

                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, glideX, glideY, glideZ)
                Matrix.rotateM(tmpMat, 0, -24f, 0f, 1f, 0f)
                Matrix.scaleM(tmpMat, 0, 0.70f, max(0.18f, flapScaleY), 0.70f)
                engine.transformManager.setTransform(engine.transformManager.getInstance(doveEntities[i]), tmpMat)
            }
        } else if (dovesVisible) {
            for (e in doveEntities) scene.removeEntity(e)
            dovesVisible = false
        }
    }

    /**
     * Tight, subtle candle glow strictly centered inside hanging brass lantern panes (no oversized foggy blobs!).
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
        val flicker = 0.92f + 0.08f * sin(timeSec * 3.8f)
        lanternHaloMatInstance.setParameter("uIntensity", 0.72f * dawnFade * flicker)

        val baseBayIdx = floor(runnerZ / 12.0f).toInt()
        var slot = 0
        for (bayOff in 0..3) {
            val bayIdx = baseBayIdx - bayOff
            val bayZ = bayIdx * 12.0f
            val isCloister = worldProgress >= 0.25f
            val sideX = if (isCloister) 2.18f else 3.55f
            val lampY = if (isCloister) 4.10f else 4.05f
            val lampZ = if (isCloister) bayZ - 0.2f else bayZ

            for (sign in intArrayOf(-1, 1)) {
                if (slot < lanternHaloCount) {
                    val scale = 0.95f
                    Matrix.setIdentityM(tmpMat, 0)
                    Matrix.translateM(tmpMat, 0, sign * sideX, lampY, lampZ)
                    Matrix.scaleM(tmpMat, 0, scale, scale, 1f)
                    engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
                    slot++
                }
            }

            if (worldProgress < 0.25f && abs(bayIdx) % 3 == 2 && slot < lanternHaloCount) {
                Matrix.setIdentityM(tmpMat, 0)
                Matrix.translateM(tmpMat, 0, 0f, 4.45f, bayZ - 6.0f)
                Matrix.scaleM(tmpMat, 0, 1.15f, 1.15f, 1f)
                engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
                slot++
            }
        }
        while (slot < lanternHaloCount) {
            Matrix.setIdentityM(tmpMat, 0)
            Matrix.scaleM(tmpMat, 0, 0f, 0f, 0f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
            slot++
        }
    }

    fun updateNoorOrbsAndGuide(
        timeSec: Float,
        runnerX: Float,
        runnerY: Float,
        runnerZ: Float,
        targetMedX: Float,
        targetMedZ: Float,
        active: Boolean
    ): Boolean = false

    fun resetNoorOrbs() = Unit

    /**
     * Renders living, rippling, caustic-shimmering water inside all 4 Chahar-Bagh channels of My Oasis!
     */
    fun updateSanctuaryWater(timeSec: Float, dt: Float, atmosphereProgress: Float) {
        if (poolsVisible) {
            scene.removeEntity(leftPoolEntity)
            scene.removeEntity(rightPoolEntity)
            poolsVisible = false
        }
        if (burstVisible) {
            for (e in burstEntities) scene.removeEntity(e)
            burstVisible = false
        }
        if (!sanctuaryWaterVisible) {
            scene.addEntity(sanctuaryWaterEntity)
            sanctuaryWaterVisible = true
        }
        applyWaterPalette(
            timeSec = timeSec,
            scrollZ = 0f,
            isDawnOasis = atmosphereProgress >= 0.45f
        )
        Matrix.setIdentityM(tmpMat, 0)
        engine.transformManager.setTransform(engine.transformManager.getInstance(sanctuaryWaterEntity), tmpMat)
    }

    fun destroy() {
        if (poolsVisible) {
            scene.removeEntity(leftPoolEntity)
            scene.removeEntity(rightPoolEntity)
        }
        if (sanctuaryWaterVisible) scene.removeEntity(sanctuaryWaterEntity)
        if (burstVisible) for (e in burstEntities) scene.removeEntity(e)
        if (dovesVisible) for (e in doveEntities) scene.removeEntity(e)
        if (lanternHalosVisible) for (e in lanternHaloEntities) scene.removeEntity(e)

        fun destroyList(arr: IntArray) {
            for (e in arr) {
                engine.destroyEntity(e)
                EntityManager.get().destroy(e)
            }
        }
        destroyList(intArrayOf(leftPoolEntity, rightPoolEntity, sanctuaryWaterEntity))
        destroyList(burstEntities)
        destroyList(doveEntities)
        destroyList(lanternHaloEntities)

        engine.destroyMaterialInstance(waterMatInstance)
        engine.destroyMaterialInstance(burstMatInstance)
        engine.destroyMaterialInstance(lanternHaloMatInstance)
        engine.destroyMaterialInstance(doveMatInstance)
        engine.destroyVertexBuffer(waterVb)
        engine.destroyIndexBuffer(waterIb)
        engine.destroyVertexBuffer(sanctuaryWaterVb)
        engine.destroyIndexBuffer(sanctuaryWaterIb)
        engine.destroyVertexBuffer(sparkVb)
        engine.destroyIndexBuffer(sparkIb)
        engine.destroyVertexBuffer(doveVb)
        engine.destroyIndexBuffer(doveIb)
        engine.destroyMaterial(waterMaterial)
        engine.destroyMaterial(sparkMaterial)
        engine.destroyMaterial(doveMaterial)
    }
}
