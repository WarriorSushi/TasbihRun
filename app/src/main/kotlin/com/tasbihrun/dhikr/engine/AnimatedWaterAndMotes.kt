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
 * Calm, Physically-Based Liquid-Glass Reflecting Pool Water + Restrained Impact Micro-Sparks.
 *
 * - Per-bay world-anchored 12m water tiles placed STRICTLY inside Zone 1 Courtyard & Zone 4 Oasis
 *   stone basins (never sliding with runnerZ, and vanishing cleanly when entering Open Desert or Meadow!).
 * - True non-periodic 2D value-noise FBM micro-ripples using getWorldPosition().xz (ZERO stripes,
 *   ZERO polka-dots, ZERO bullseye rings, ZERO glowing emissive bands!).
 */
class AnimatedWaterAndMotes(
    private val engine: Engine,
    private val scene: Scene
) {
    companion object {
        const val MAX_WATER_BAYS = 14
    }

    private val waterMaterial: Material
    private val twilightWaterMat: MaterialInstance
    private val oasisWaterMat: MaterialInstance

    private val sparkMaterial: Material
    private val burstMatInstance: MaterialInstance
    private val lanternHaloMatInstance: MaterialInstance
    private val doveMaterial: Material
    private val doveMatInstance: MaterialInstance

    // Per-bay 12m world-anchored flanking water tiles (z in [-6..+6], x in [0..1])
    private val bayWaterVb: VertexBuffer
    private val bayWaterIb: IndexBuffer
    private val leftBayEntities = IntArray(MAX_WATER_BAYS) { EntityManager.get().create() }
    private val rightBayEntities = IntArray(MAX_WATER_BAYS) { EntityManager.get().create() }
    private val bayInScene = BooleanArray(MAX_WATER_BAYS) { false }

    // Exact 4-quadrant Chahar-Bagh Sanctuary water mesh
    private val sanctuaryWaterVb: VertexBuffer
    private val sanctuaryWaterIb: IndexBuffer
    private val sanctuaryWaterEntity: Int = EntityManager.get().create()
    private var sanctuaryWaterVisible = false

    // Tight 8-spark golden impact burst strictly when hitting a 3D golden globe
    private val sparkVb: VertexBuffer
    private val sparkIb: IndexBuffer
    private val burstCount = 8
    private val burstEntities = IntArray(burstCount) { EntityManager.get().create() }
    private var burstVisible = false
    private var burstAgeSec = 99f
    private val burstLifeSec = 0.44f
    private var burstOriginX = 0f
    private var burstOriginY = 1.8f
    private var burstOriginZ = 0f

    // Tight warm candle core inside hanging brass lanterns (Zone 1 only)
    private val lanternHaloCount = 10
    private val lanternHaloEntities = IntArray(lanternHaloCount) { EntityManager.get().create() }
    private var lanternHalosVisible = false

    // Peaceful soaring horizon birds high in the morning sky
    private val doveVb: VertexBuffer
    private val doveIb: IndexBuffer
    private val doveCount = 5
    private val doveEntities = IntArray(doveCount) { EntityManager.get().create() }
    private var dovesVisible = false

    private val tmpMat = FloatArray(16)

    init {
        MaterialBuilder.init()

        // Calm, Liquid-Glass Architectural Reflecting Water:
        // - Uses exact world-space getWorldPosition().xz (never slides with camera/runner!)
        // - Non-periodic 2D value-noise FBM micro-ripples rotated across octaves (zero stripes or grid!)
        // - Pure PBR sky/sun/moon/lantern specular reflection with subtle translucent depth gradient
        val waterPkg = MaterialBuilder()
            .name("PbrCalmReflectingWater")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.LIT)
            .blending(MaterialBuilder.BlendingMode.TRANSPARENT)
            .doubleSided(true)
            .depthWrite(true)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .require(MaterialBuilder.VertexAttribute.TANGENTS)
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uTime")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uDeepColor")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uShallowTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT3, "uEdgeTint")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "uOpacity")
            .material(
                """
                float hash21(vec2 p) {
                    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
                    p3 += dot(p3, p3.yzx + 33.33);
                    return fract((p3.x + p3.y) * p3.z);
                }

                float vnoise(vec2 p) {
                    vec2 i = floor(p);
                    vec2 f = fract(p);
                    vec2 u = f * f * (3.0 - 2.0 * f);
                    float a = hash21(i);
                    float b = hash21(i + vec2(1.0, 0.0));
                    float c = hash21(i + vec2(0.0, 1.0));
                    float d = hash21(i + vec2(1.0, 1.0));
                    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
                }

                float waterHeight(vec2 wp, float t) {
                    mat2 rot1 = mat2(0.80, -0.60, 0.60, 0.80);
                    mat2 rot2 = mat2(-0.60, 0.80, -0.80, -0.60);
                    vec2 p1 = rot1 * (wp * 3.2) + vec2(t * 0.55, -t * 0.72);
                    vec2 p2 = rot2 * (wp * 6.8) + vec2(-t * 0.85, -t * 0.48);
                    vec2 p3 = wp * 13.5 + vec2(t * 0.40, t * 1.05);
                    return vnoise(p1) * 0.55 + vnoise(p2) * 0.30 + vnoise(p3) * 0.15;
                }

                void material(inout MaterialInputs material) {
                    vec2 uv = getUV0();
                    vec3 worldPos = getWorldPosition();
                    vec2 wp = worldPos.xz;
                    float t = materialParams.uTime;

                    // Finite-difference normal from fine, non-periodic 2D water micro-ripples (zero stripes!)
                    float eps = 0.045;
                    float hC = waterHeight(wp, t);
                    float hX = waterHeight(wp + vec2(eps, 0.0), t);
                    float hZ = waterHeight(wp + vec2(0.0, eps), t);
                    float nx = (hC - hX) * 0.55;
                    float ny = (hC - hZ) * 0.55;

                    material.normal = normalize(vec3(nx, ny, 1.0));
                    prepareMaterial(material);

                    // Calm liquid depth gradient from carved limestone curbs into deep center basin
                    float edgeDist = min(uv.x, 1.0 - uv.x);
                    float shallowMask = 1.0 - smoothstep(0.0, 0.34, edgeDist);
                    vec3 waterCol = mix(
                        materialParams.uDeepColor,
                        materialParams.uShallowTint,
                        clamp(0.18 + shallowMask * 0.62 + (hC - 0.5) * 0.12, 0.0, 1.0)
                    );

                    // Subtle 2.5cm soft waterline meniscus kissing the inner & outer limestone curbs
                    float meniscus = (1.0 - smoothstep(0.0, 0.026, edgeDist)) * (0.65 + 0.35 * hC);
                    waterCol += materialParams.uEdgeTint * (meniscus * 0.16);

                    float alpha = clamp(materialParams.uOpacity - shallowMask * 0.08, 0.72, 0.95);
                    material.baseColor = vec4(waterCol * alpha, alpha);
                    material.metallic = 0.04;
                    material.roughness = 0.042;
                    material.reflectance = 0.95;
                }
                """.trimIndent()
            )
            .build()

        waterMaterial = Material.Builder()
            .payload(waterPkg.buffer, waterPkg.buffer.remaining())
            .build(engine)

        // Zone 1 Moonlit Sapphire-Teal Reflecting Water
        twilightWaterMat = waterMaterial.createInstance().apply {
            setParameter("uTime", 0f)
            setParameter("uDeepColor", 0.035f, 0.130f, 0.235f)
            setParameter("uShallowTint", 0.085f, 0.265f, 0.385f)
            setParameter("uEdgeTint", 0.78f, 0.86f, 0.94f)
            setParameter("uOpacity", 0.90f)
        }

        // Zone 4 & Dawn Sanctuary Crystal Aquamarine Oasis Water
        oasisWaterMat = waterMaterial.createInstance().apply {
            setParameter("uTime", 0f)
            setParameter("uDeepColor", 0.045f, 0.300f, 0.365f)
            setParameter("uShallowTint", 0.140f, 0.560f, 0.590f)
            setParameter("uEdgeTint", 0.88f, 0.97f, 0.95f)
            setParameter("uOpacity", 0.86f)
        }

        // Clean Radial Spark / Tight Lantern Candle Core Shader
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

        // Peaceful Dawn Dove Silhouette Shader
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

        // Per-bay 12.0m water tile mesh: x in [0..1], z in [-6.0 .. +6.0]
        val wVerts = floatArrayOf(
            0f, 0f,  6.0f,   0f, 0f,   qx, 0f, 0f, qw,
            1f, 0f,  6.0f,   1f, 0f,   qx, 0f, 0f, qw,
            1f, 0f, -6.0f,   1f, 1f,   qx, 0f, 0f, qw,
            0f, 0f, -6.0f,   0f, 1f,   qx, 0f, 0f, qw
        )
        val wVbuf = ByteBuffer.allocateDirect(wVerts.size * 4).order(ByteOrder.nativeOrder())
        wVbuf.asFloatBuffer().put(wVerts)
        wVbuf.rewind()
        bayWaterVb = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 36)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 36)
            .attribute(VertexBuffer.VertexAttribute.TANGENTS, 0, VertexBuffer.AttributeType.FLOAT4, 20, 36)
            .build(engine)
        bayWaterVb.setBufferAt(engine, 0, wVbuf)

        val quadIdx = shortArrayOf(0, 1, 2, 0, 2, 3)
        val iBuf = ByteBuffer.allocateDirect(quadIdx.size * 2).order(ByteOrder.nativeOrder())
        iBuf.asShortBuffer().put(quadIdx)
        iBuf.rewind()
        bayWaterIb = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        bayWaterIb.setBuffer(engine, iBuf)

        // receiveShadows(false) prevents colonnade pillars from chopping the glassy reflecting pool into zebra shadow bars!
        for (i in 0 until MAX_WATER_BAYS) {
            for (entity in intArrayOf(leftBayEntities[i], rightBayEntities[i])) {
                engine.transformManager.create(entity)
                RenderableManager.Builder(1)
                    .boundingBox(Box(0.5f, 0f, 0f, 1.5f, 0.2f, 6.5f))
                    .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, bayWaterVb, bayWaterIb, 0, 6)
                    .material(0, twilightWaterMat)
                    .castShadows(false)
                    .receiveShadows(false)
                    .culling(false)
                    .priority(4)
                    .build(engine, entity)
            }
        }

        // Exact 4-quadrant Chahar-Bagh Sanctuary water mesh
        val sVerts = floatArrayOf(
            -1.06f, -0.05f,  -2.70f,   0f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,  -2.70f,   1f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f, -11.50f,   1f, 1.00f,   qx, 0f, 0f, qw,
            -1.06f, -0.05f, -11.50f,   0f, 1.00f,   qx, 0f, 0f, qw,

            -1.06f, -0.05f,  11.50f,   0f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,  11.50f,   1f, 0.00f,   qx, 0f, 0f, qw,
             1.06f, -0.05f,   2.70f,   1f, 1.00f,   qx, 0f, 0f, qw,
            -1.06f, -0.05f,   2.70f,   0f, 1.00f,   qx, 0f, 0f, qw,

             2.70f, -0.05f,  -1.06f,   0f, 0.00f,   qx, 0f, 0f, qw,
             2.70f, -0.05f,   1.06f,   1f, 0.00f,   qx, 0f, 0f, qw,
            11.50f, -0.05f,   1.06f,   1f, 1.00f,   qx, 0f, 0f, qw,
            11.50f, -0.05f,  -1.06f,   0f, 1.00f,   qx, 0f, 0f, qw,

            -2.70f, -0.05f,   1.06f,   0f, 0.00f,   qx, 0f, 0f, qw,
            -2.70f, -0.05f,  -1.06f,   1f, 0.00f,   qx, 0f, 0f, qw,
           -11.50f, -0.05f,  -1.06f,   1f, 1.00f,   qx, 0f, 0f, qw,
           -11.50f, -0.05f,   1.06f,   0f, 1.00f,   qx, 0f, 0f, qw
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
            .material(0, oasisWaterMat)
            .castShadows(false)
            .receiveShadows(false)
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

    /**
     * Places world-anchored 12m calm liquid-glass water tiles ONLY on visible Zone 1 & Zone 4 bays,
     * plus updates impact sparks and distant dawn birds.
     */
    fun updateBayWaterAndEffects(
        timeSec: Float,
        dt: Float,
        runnerZ: Float,
        worldProgress: Float,
        waterBayCentersZ: FloatArray,
        waterBayIsOasis: BooleanArray,
        waterBayCount: Int,
        showDovesInSky: Boolean
    ) {
        if (sanctuaryWaterVisible) {
            scene.removeEntity(sanctuaryWaterEntity)
            sanctuaryWaterVisible = false
        }

        twilightWaterMat.setParameter("uTime", timeSec)
        oasisWaterMat.setParameter("uTime", timeSec)

        val rm = engine.renderableManager
        val activeCount = waterBayCount.coerceIn(0, MAX_WATER_BAYS)
        for (i in 0 until activeCount) {
            val bayZ = waterBayCentersZ[i]
            val isOasis = waterBayIsOasis[i]
            val mat = if (isOasis) oasisWaterMat else twilightWaterMat
            val innerEdge = if (isOasis) 2.08f else 2.04f
            val poolWidth = if (isOasis) 1.78f else 2.28f
            val waterY = -0.045f

            val leftE = leftBayEntities[i]
            val rightE = rightBayEntities[i]
            if (!bayInScene[i]) {
                scene.addEntity(leftE)
                scene.addEntity(rightE)
                bayInScene[i] = true
            }
            val riL = rm.getInstance(leftE)
            val riR = rm.getInstance(rightE)
            if (riL != 0) rm.setMaterialInstanceAt(riL, 0, mat)
            if (riR != 0) rm.setMaterialInstanceAt(riR, 0, mat)

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, innerEdge, waterY, bayZ)
            Matrix.scaleM(tmpMat, 0, poolWidth, 1f, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(rightE), tmpMat)

            Matrix.setIdentityM(tmpMat, 0)
            Matrix.translateM(tmpMat, 0, -innerEdge, waterY, bayZ)
            Matrix.scaleM(tmpMat, 0, -poolWidth, 1f, 1f)
            engine.transformManager.setTransform(engine.transformManager.getInstance(leftE), tmpMat)
        }

        for (i in activeCount until MAX_WATER_BAYS) {
            if (bayInScene[i]) {
                scene.removeEntity(leftBayEntities[i])
                scene.removeEntity(rightBayEntities[i])
                bayInScene[i] = false
            }
        }

        // Tight 8-spark golden impact burst ONLY when hitting a golden globe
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

        // Peaceful soaring horizon birds high in the morning sky
        val showDoves = showDovesInSky && worldProgress > 0.22f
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
                val cycle = (timeSec * 0.22f + i * 0.21f) % 1.0f
                val glideX = -12.0f + cycle * 24.0f + sin(timeSec * 0.8f + i) * 0.8f
                val glideY = 8.6f + (i % 3) * 1.4f + sin(timeSec * 1.5f + i * 1.4f) * 0.4f
                val glideZ = runnerZ - 34.0f - (i * 5.0f)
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
     * Subtle candle glow strictly centered inside Zone 1 hanging brass lantern panes.
     */
    fun updateLanternHalos(
        timeSec: Float,
        runnerZ: Float,
        worldProgress: Float,
        showHalos: Boolean
    ) {
        if (!showHalos || worldProgress >= 0.22f) {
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
        val flicker = 0.92f + 0.08f * sin(timeSec * 3.8f)
        lanternHaloMatInstance.setParameter("uIntensity", 0.72f * flicker)

        val baseBayIdx = floor(runnerZ / 12.0f).toInt()
        var slot = 0
        for (bayOff in 0..3) {
            val bayIdx = baseBayIdx - bayOff
            val bayZ = bayIdx * 12.0f
            for (sign in intArrayOf(-1, 1)) {
                if (slot < lanternHaloCount) {
                    Matrix.setIdentityM(tmpMat, 0)
                    Matrix.translateM(tmpMat, 0, sign * 3.55f, 4.05f, bayZ)
                    Matrix.scaleM(tmpMat, 0, 0.95f, 0.95f, 1f)
                    engine.transformManager.setTransform(engine.transformManager.getInstance(lanternHaloEntities[slot]), tmpMat)
                    slot++
                }
            }
            if (abs(bayIdx) % 3 == 2 && slot < lanternHaloCount) {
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

    fun updateSanctuaryWater(timeSec: Float, dt: Float, atmosphereProgress: Float) {
        for (i in 0 until MAX_WATER_BAYS) {
            if (bayInScene[i]) {
                scene.removeEntity(leftBayEntities[i])
                scene.removeEntity(rightBayEntities[i])
                bayInScene[i] = false
            }
        }
        if (burstVisible) {
            for (e in burstEntities) scene.removeEntity(e)
            burstVisible = false
        }
        if (!sanctuaryWaterVisible) {
            scene.addEntity(sanctuaryWaterEntity)
            sanctuaryWaterVisible = true
        }
        val isDawn = atmosphereProgress >= 0.25f
        val mat = if (isDawn) oasisWaterMat else twilightWaterMat
        mat.setParameter("uTime", timeSec)
        val ri = engine.renderableManager.getInstance(sanctuaryWaterEntity)
        if (ri != 0) engine.renderableManager.setMaterialInstanceAt(ri, 0, mat)

        Matrix.setIdentityM(tmpMat, 0)
        engine.transformManager.setTransform(engine.transformManager.getInstance(sanctuaryWaterEntity), tmpMat)
    }

    fun destroy() {
        for (i in 0 until MAX_WATER_BAYS) {
            if (bayInScene[i]) {
                scene.removeEntity(leftBayEntities[i])
                scene.removeEntity(rightBayEntities[i])
            }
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
        destroyList(leftBayEntities)
        destroyList(rightBayEntities)
        destroyList(intArrayOf(sanctuaryWaterEntity))
        destroyList(burstEntities)
        destroyList(doveEntities)
        destroyList(lanternHaloEntities)

        engine.destroyMaterialInstance(twilightWaterMat)
        engine.destroyMaterialInstance(oasisWaterMat)
        engine.destroyMaterialInstance(burstMatInstance)
        engine.destroyMaterialInstance(lanternHaloMatInstance)
        engine.destroyMaterialInstance(doveMatInstance)
        engine.destroyVertexBuffer(bayWaterVb)
        engine.destroyIndexBuffer(bayWaterIb)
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
