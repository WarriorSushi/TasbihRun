package com.tasbihrun.dhikr.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import com.google.android.filament.VertexBuffer
import com.google.android.filament.filamat.MaterialBuilder
import com.tasbihrun.dhikr.domain.DhikrPhrase
import com.tasbihrun.dhikr.domain.MedallionScript
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Renders the Floating Dhikr Globe Assembly:
 * 1. Soft tight golden aura around the 3D Golden Globe (`models/dhikr_medallion.glb`) that the runner hits.
 * 2. A crisp, thin vertical golden connecting line rising from the top of the globe.
 * 3. A crystal-clear, ultra-legible solid Warm-Alabaster Hovering Card above the line displaying
 *    large, high-contrast Arabic calligraphy and clean English words (zero tiny squished circle text!).
 */
class MedallionBillboardRenderer(private val engine: Engine) {

    private data class CacheKey(
        val phrase: DhikrPhrase,
        val script: MedallionScript,
        val showMeaning: Boolean,
        val isDarkCard: Boolean
    )

    private val textureCache = mutableMapOf<CacheKey, Texture>()
    private val globeAuraTexture: Texture
    private val globeRimSheenTexture: Texture
    private val stemTexture: Texture
    private val shockwaveTexture: Texture
    private val cardMaterial: Material
    private val haloMaterial: Material
    private val quadVertexBuffer: VertexBuffer
    private val quadIndexBuffer: IndexBuffer
    private val cardSampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    ).apply {
        anisotropy = 4.0f
    }

    init {
        MaterialBuilder.init()

        val cardPkg = MaterialBuilder()
            .name("HoveringDhikrCardMaterial")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.TRANSPARENT)
            .doubleSided(true)
            .depthWrite(true)
            .flipUV(false)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .samplerParameter(
                MaterialBuilder.SamplerType.SAMPLER_2D,
                MaterialBuilder.SamplerFormat.FLOAT,
                MaterialBuilder.ParameterPrecision.HIGH,
                "albedoTex"
            )
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "glowBoost")
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "opacity")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    vec2 uv = getUV0();
                    vec4 c = texture(materialParams_albedoTex, uv);
                    float alpha = c.a * materialParams.opacity;
                    if (alpha < 0.02) discard;
                    material.baseColor = vec4(c.rgb * materialParams.glowBoost * alpha, alpha);
                }
                """.trimIndent()
            )
            .build()

        cardMaterial = Material.Builder()
            .payload(cardPkg.buffer, cardPkg.buffer.remaining())
            .build(engine)

        val haloPkg = MaterialBuilder()
            .name("GlobeAuraMaterial")
            .platform(MaterialBuilder.Platform.MOBILE)
            .shading(MaterialBuilder.Shading.UNLIT)
            .blending(MaterialBuilder.BlendingMode.ADD)
            .doubleSided(true)
            .depthWrite(false)
            .require(MaterialBuilder.VertexAttribute.UV0)
            .samplerParameter(
                MaterialBuilder.SamplerType.SAMPLER_2D,
                MaterialBuilder.SamplerFormat.FLOAT,
                MaterialBuilder.ParameterPrecision.MEDIUM,
                "haloTex"
            )
            .uniformParameter(MaterialBuilder.UniformType.FLOAT, "intensity")
            .material(
                """
                void material(inout MaterialInputs material) {
                    prepareMaterial(material);
                    vec4 c = texture(materialParams_haloTex, getUV0());
                    material.baseColor = vec4(c.rgb * c.a * materialParams.intensity, c.a);
                }
                """.trimIndent()
            )
            .build()

        haloMaterial = Material.Builder()
            .payload(haloPkg.buffer, haloPkg.buffer.remaining())
            .build(engine)

        // Unit quad [-0.5..+0.5] in XY facing +Z
        val vertices = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 1f,
             0.5f, -0.5f, 0f, 1f, 1f,
             0.5f,  0.5f, 0f, 1f, 0f,
            -0.5f,  0.5f, 0f, 0f, 0f
        )
        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder())
        vBuf.asFloatBuffer().put(vertices)
        vBuf.rewind()

        quadVertexBuffer = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(4)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 20)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 12, 20)
            .build(engine)
        quadVertexBuffer.setBufferAt(engine, 0, vBuf)

        val indices = shortArrayOf(0, 1, 2, 0, 2, 3)
        val iBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder())
        iBuf.asShortBuffer().put(indices)
        iBuf.rewind()

        quadIndexBuffer = IndexBuffer.Builder()
            .indexCount(6)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
        quadIndexBuffer.setBuffer(engine, iBuf)

        globeAuraTexture = buildTightGlobeAuraTexture()
        globeRimSheenTexture = buildArtisticGlobeRimSheenTexture()
        stemTexture = buildThinConnectorStemTexture()
        shockwaveTexture = buildCleanImpactRippleTexture()
    }

    class MedallionVisualEntity(
        val rootEntity: Int,
        val frontFaceEntity: Int, // Hovering wide Arabic + English card
        val stemEntity: Int,      // Thin vertical golden connector line from globe -> card
        val haloEntity: Int,      // Tight soft golden aura centered at the 3D globe (0, 0, 0)
        val rimSheenEntity: Int,  // Crisp pearlescent crescent edge sheen & bronze rim contour on the globe!
        val frontMatInstance: MaterialInstance,
        val stemMatInstance: MaterialInstance,
        val haloMatInstance: MaterialInstance,
        val rimSheenMatInstance: MaterialInstance
    )

    class ShockwaveVisualEntity(
        val entity: Int,
        val matInstance: MaterialInstance
    )

    fun createShockwaveVisual(): ShockwaveVisualEntity {
        val em = EntityManager.get()
        val e = em.create()
        engine.transformManager.create(e)
        val inst = haloMaterial.createInstance()
        inst.setParameter("haloTex", shockwaveTexture, cardSampler)
        inst.setParameter("intensity", 1.5f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 1.5f, 1.5f, 0.1f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, inst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(7)
            .build(engine, e)

        return ShockwaveVisualEntity(e, inst)
    }

    fun destroyShockwaveVisual(sw: ShockwaveVisualEntity) {
        engine.destroyEntity(sw.entity)
        EntityManager.get().destroy(sw.entity)
        engine.destroyMaterialInstance(sw.matInstance)
    }

    /**
     * Root entity sits at the exact center of the elevated 3D Golden Globe (0, 0, 0).
     * - [haloEntity]: Tight 0.84m soft warm aura hugging the 0.20m-radius golden globe.
     * - [stemEntity]: Long, sleek, thin vertical golden line from y = +0.20m (top of globe) up to y = +1.34m (bottom of card).
     * - [frontFaceEntity]: Crisp wide hovering card (2.30m wide x 0.86m tall) centered high up at y = +1.76m above the globe!
     */
    fun createMedallionVisual(
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean,
        isDarkCard: Boolean = false
    ): MedallionVisualEntity {
        val em = EntityManager.get()
        val tm = engine.transformManager
        val root = em.create()
        tm.create(root)

        // 1. Wide Hovering Arabic + English Card high above the elevated golden globe
        val card = em.create()
        tm.create(card, tm.getInstance(root), floatArrayOf(
            2.30f, 0f, 0f, 0f,
            0f, 0.86f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 1.76f, 0.02f, 1f
        ))

        // 2. Long Thin Vertical Golden Connecting Line (globe top y=0.20 -> card base y=1.34, center y=0.77, height=1.16)
        val stem = em.create()
        tm.create(stem, tm.getInstance(root), floatArrayOf(
            0.14f, 0f, 0f, 0f,
            0f, 1.16f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0.77f, 0.01f, 1f
        ))

        // 3. Tight Soft Golden Aura around the tiny 3D Golden Globe at (0, 0, 0)
        val halo = em.create()
        tm.create(halo, tm.getInstance(root), floatArrayOf(
            0.92f, 0f, 0f, 0f,
            0f, 0.92f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, -0.03f, 1f
        ))

        // 4. Artistic Crescent Rim-Sheen & Subtle Bronze Contour framing the 0.20m-radius 3D Golden Globe
        //    Placed at z = +0.215f so it sits cleanly in front of the sphere silhouette without depth clipping!
        val rimSheen = em.create()
        tm.create(rimSheen, tm.getInstance(root), floatArrayOf(
            0.48f, 0f, 0f, 0f,
            0f, 0.48f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0.215f, 1f
        ))

        val cardInst = cardMaterial.createInstance()
        val tex = getOrCreateHoveringCardTexture(phrase, script, showMeaning, isDarkCard)
        cardInst.setParameter("albedoTex", tex, cardSampler)
        cardInst.setParameter("glowBoost", 1.02f)
        cardInst.setParameter("opacity", 1.0f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 1.2f, 0.5f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, cardInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(6)
            .build(engine, card)

        val stemInst = cardMaterial.createInstance()
        stemInst.setParameter("albedoTex", stemTexture, cardSampler)
        stemInst.setParameter("glowBoost", 1.12f)
        stemInst.setParameter("opacity", 1.0f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 0.1f, 0.35f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, stemInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(5)
            .build(engine, stem)

        val haloInst = haloMaterial.createInstance()
        haloInst.setParameter("haloTex", globeAuraTexture, cardSampler)
        haloInst.setParameter("intensity", 0.92f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 0.5f, 0.5f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, haloInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(5)
            .build(engine, halo)

        val rimInst = cardMaterial.createInstance()
        rimInst.setParameter("albedoTex", globeRimSheenTexture, cardSampler)
        rimInst.setParameter("glowBoost", 1.18f)
        rimInst.setParameter("opacity", 1.0f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 0.32f, 0.32f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, rimInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(6)
            .build(engine, rimSheen)

        return MedallionVisualEntity(root, card, stem, halo, rimSheen, cardInst, stemInst, haloInst, rimInst)
    }

    fun updateMedallionText(
        visual: MedallionVisualEntity,
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean,
        isDarkCard: Boolean = false
    ) {
        val tex = getOrCreateHoveringCardTexture(phrase, script, showMeaning, isDarkCard)
        visual.frontMatInstance.setParameter("albedoTex", tex, cardSampler)
    }

    /**
     * Live-resizes the 3D hovering word card (`0.85x .. 1.45x`) while keeping its bottom diamond notch
     * pinned seamlessly to the top tip (`y = +1.34m`) of the thin vertical golden stem!
     */
    fun applyHoveringCardScale(visual: MedallionVisualEntity, cardScale: Float) {
        val s = cardScale.coerceIn(0.80f, 1.55f)
        val w = 2.30f * s
        val h = 0.86f * s
        val centerY = 1.33f + h * 0.50f
        val tm = engine.transformManager
        val ti = tm.getInstance(visual.frontFaceEntity)
        if (ti != 0) {
            tm.setTransform(
                ti,
                floatArrayOf(
                    w, 0f, 0f, 0f,
                    0f, h, 0f, 0f,
                    0f, 0f, 1f, 0f,
                    0f, centerY, 0.02f, 1f
                )
            )
        }
    }

    fun destroyMedallionVisual(visual: MedallionVisualEntity) {
        engine.destroyEntity(visual.frontFaceEntity)
        engine.destroyEntity(visual.stemEntity)
        engine.destroyEntity(visual.haloEntity)
        engine.destroyEntity(visual.rimSheenEntity)
        engine.destroyEntity(visual.rootEntity)
        EntityManager.get().destroy(visual.frontFaceEntity)
        EntityManager.get().destroy(visual.stemEntity)
        EntityManager.get().destroy(visual.haloEntity)
        EntityManager.get().destroy(visual.rimSheenEntity)
        EntityManager.get().destroy(visual.rootEntity)
        engine.destroyMaterialInstance(visual.frontMatInstance)
        engine.destroyMaterialInstance(visual.stemMatInstance)
        engine.destroyMaterialInstance(visual.haloMatInstance)
        engine.destroyMaterialInstance(visual.rimSheenMatInstance)
    }

    /**
     * High-DPI 1024x384 Solid Warm-Ivory Hovering Card Texture:
     * - Crisp 98% solid warm alabaster background (#FDFBF5) so background pillars NEVER bleed through text!
     * - Clean, refined warm burnished-gold border (#D49A2A) + delicate bottom pointer notch where the thin stem meets the card.
     * - Huge, razor-sharp deep charcoal Arabic script + bold, effortless-to-read English word below!
     */
    private fun getOrCreateHoveringCardTexture(
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean,
        isDarkCard: Boolean = false
    ): Texture {
        val key = CacheKey(phrase, script, showMeaning, isDarkCard)
        textureCache[key]?.let { return it }

        val w = 1024
        val h = 384
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = w * 0.5f

        val padX = 28f
        val padTop = 20f
        val padBot = 34f
        val cardRect = RectF(padX, padTop, w - padX, h - padBot)
        val cornerR = 84f

        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDarkCard) 0x6603060C else 0x360A101D
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(
            RectF(cardRect.left + 2f, cardRect.top + 8f, cardRect.right + 2f, cardRect.bottom + 10f),
            cornerR,
            cornerR,
            shadowPaint
        )

        val topFill = if (isDarkCard) 0xFF1A2332.toInt() else 0xFFFFFEFA.toInt()
        val botFill = if (isDarkCard) 0xFF131A26.toInt() else 0xFFF6F0E2.toInt()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, cardRect.top, 0f, cardRect.bottom,
                topFill,
                botFill,
                Shader.TileMode.CLAMP
            )
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(cardRect, cornerR, cornerR, fillPaint)

        val borderGold = if (isDarkCard) 0xFFF0B84D.toInt() else 0xFFD69B2E.toInt()
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 7.5f
            color = borderGold
        }
        canvas.drawRoundRect(cardRect, cornerR, cornerR, borderPaint)

        val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = borderGold
        }
        val notchY = cardRect.bottom
        val diamond = Path().apply {
            moveTo(cx, notchY - 10f)
            lineTo(cx + 12f, notchY + 2f)
            lineTo(cx, notchY + 14f)
            lineTo(cx - 12f, notchY + 2f)
            close()
        }
        canvas.drawPath(diamond, nodePaint)

        val primaryTextCol = if (isDarkCard) 0xFFF4F7FB.toInt() else 0xFF141C26.toInt()
        val emeraldTextCol = if (isDarkCard) 0xFF42D6A6.toInt() else 0xFF1C664E.toInt()
        val secondaryTextCol = if (isDarkCard) 0xFFB8C4D4.toInt() else 0xFF56616E.toInt()

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL
        }
        val maxTextW = cardRect.width() - 96f

        when (script) {
            MedallionScript.ARABIC_AND_TRANSLITERATION -> {
                textPaint.color = primaryTextCol
                textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textPaint.isFakeBoldText = true
                textPaint.textSize = fitTextSize(textPaint, phrase.arabic, maxTextW, startSize = 114f)
                canvas.drawText(phrase.arabic, cx, cardRect.top + 138f, textPaint)

                val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (isDarkCard) 0x66F0B84D else 0x55C8922A
                    strokeWidth = 3f
                }
                canvas.drawLine(cx - 140f, cardRect.top + 174f, cx + 140f, cardRect.top + 174f, divPaint)

                textPaint.isFakeBoldText = false
                textPaint.color = emeraldTextCol
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = fitTextSize(textPaint, phrase.displayTitle, maxTextW, startSize = 62f)
                val engY = if (showMeaning) cardRect.top + 240f else cardRect.top + 258f
                canvas.drawText(phrase.displayTitle, cx, engY, textPaint)

                if (showMeaning) {
                    textPaint.color = secondaryTextCol
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textPaint.textSize = fitTextSize(textPaint, phrase.englishMeaning, maxTextW, startSize = 36f)
                    canvas.drawText(phrase.englishMeaning, cx, cardRect.top + 292f, textPaint)
                }
            }

            MedallionScript.ARABIC_ONLY -> {
                textPaint.color = primaryTextCol
                textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textPaint.isFakeBoldText = true
                textPaint.textSize = fitTextSize(textPaint, phrase.arabic, maxTextW, startSize = 136f)
                val y = if (showMeaning) cardRect.top + 166f else cardRect.centerY() + 44f
                canvas.drawText(phrase.arabic, cx, y, textPaint)

                if (showMeaning) {
                    textPaint.isFakeBoldText = false
                    textPaint.color = secondaryTextCol
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textPaint.textSize = fitTextSize(textPaint, phrase.englishMeaning, maxTextW, startSize = 40f)
                    canvas.drawText(phrase.englishMeaning, cx, cardRect.top + 258f, textPaint)
                }
            }

            MedallionScript.ENGLISH_ONLY -> {
                textPaint.color = primaryTextCol
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.textSize = fitTextSize(textPaint, phrase.displayTitle, maxTextW, startSize = 78f)
                val y = if (showMeaning) cardRect.top + 154f else cardRect.centerY() + 28f
                canvas.drawText(phrase.displayTitle, cx, y, textPaint)

                if (showMeaning) {
                    textPaint.color = secondaryTextCol
                    textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                    textPaint.textSize = fitTextSize(textPaint, phrase.englishMeaning, maxTextW, startSize = 42f)
                    canvas.drawText(phrase.englishMeaning, cx, cardRect.top + 244f, textPaint)
                }
            }
        }

        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        textureCache[key] = tex
        return tex
    }

    /**
     * Crisp, thin vertical golden stem line with delicate terminal pins connecting the card down to the globe.
     */
    private fun buildThinConnectorStemTexture(): Texture {
        val w = 64
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = w * 0.5f

        // Subtle soft golden glow behind the thin line
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x44FFD97D
            strokeWidth = 14f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, 12f, cx, h - 12f, glowPaint)

        // Crisp thin solid burnished-gold & ivory core line
        val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 8f, 0f, h - 8f,
                intArrayOf(0xFFF6D37A.toInt(), 0xFFFFF4CC.toInt(), 0xFFE5AE3E.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            strokeWidth = 5.5f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(cx, 10f, cx, h - 10f, corePaint)

        // Tiny crisp connection pearls at top (card base) and bottom (globe crown)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFF2C2.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, 12f, 7f, dotPaint)
        canvas.drawCircle(cx, h - 12f, 8.5f, dotPaint)

        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        return tex
    }

    /**
     * Artistic Jewel Rim-Sheen & Subtle Contrast Ring framing every 3D Golden Globe:
     * - Delicate warm-bronze outer silhouette edge so the golden globe stands out sharply even against golden sand or bright sky.
     * - Luminous ivory-champagne crescent sheen sweeping along the upper-left edge + starlight specular pearl!
     * - Subtle secondary warm-gold rim kiss on the opposite lower-right edge.
     */
    private fun buildArtisticGlobeRimSheenTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f
        // 0.48m quad -> 1m = 533px; 0.20m globe radius = ~104px
        val globeR = 104f

        // 1. Subtle deep burnished-umber outer contour ring for crisp silhouette contrast on desert sand & sky
        val contourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.5f
            color = 0x883A2205.toInt()
        }
        canvas.drawCircle(cx, cy, globeR + 2.5f, contourPaint)

        // 2. Full 360-degree ultra-fine champagne-gold jewel bezel ring
        val bezelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = 0xAAFFE69A.toInt()
        }
        canvas.drawCircle(cx, cy, globeR - 1.0f, bezelPaint)

        // 3. Soft luminous upper-left crescent glow + razor-sharp pearlescent ivory rim sheen (145 deg -> 272 deg)
        val arcRect = RectF(cx - (globeR - 4f), cy - (globeR - 4f), cx + (globeR - 4f), cy + (globeR - 4f))
        val sheenGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 13f
            strokeCap = Paint.Cap.ROUND
            color = 0x66FFF4C8
        }
        canvas.drawArc(arcRect, 150f, 118f, false, sheenGlowPaint)

        val sheenCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5.6f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                cx - globeR, cy + globeR * 0.35f,
                cx + globeR * 0.15f, cy - globeR,
                intArrayOf(
                    0x22FFE8A2,
                    0xFFFFFEF8.toInt(),
                    0xFFFFF6D6.toInt(),
                    0x22FFE8A2
                ),
                floatArrayOf(0f, 0.42f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawArc(arcRect, 154f, 110f, false, sheenCorePaint)

        // 4. Crisp specular pearl highlight on the upper-left curvature of the sphere
        val specX = cx - globeR * 0.48f
        val specY = cy - globeR * 0.48f
        val specPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                specX, specY, 24f,
                intArrayOf(0xEEFFFFFF.toInt(), 0x66FFF3C4, 0x00FFFFFF),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(specX, specY, 24f, specPaint)

        // 5. Delicate warm amber counter-rim reflection on the lower-right edge
        val counterRect = RectF(cx - (globeR - 5f), cy - (globeR - 5f), cx + (globeR - 5f), cy + (globeR - 5f))
        val counterSheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.8f
            strokeCap = Paint.Cap.ROUND
            color = 0xAAFFD46A.toInt()
        }
        canvas.drawArc(counterRect, -18f, 76f, false, counterSheenPaint)

        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        return tex
    }

    /**
     * Pure, smooth, tight radial golden aura hugging the tiny 3D globe (ZERO random dots!).
     */
    private fun buildTightGlobeAuraTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cx, size * 0.48f,
                intArrayOf(
                    0xEEFFF2B8.toInt(),
                    0x88F2BC4E.toInt(),
                    0x1EE09A28,
                    0x00000000
                ),
                floatArrayOf(0.0f, 0.36f, 0.72f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cx, size * 0.48f, paint)
        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        return tex
    }

    /**
     * Clean, minimal concentric golden ripple ring when the runner strikes a golden globe.
     */
    private fun buildCleanImpactRippleTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cx, size * 0.48f,
                intArrayOf(
                    0x00FFE89E,
                    0x18FFD66B,
                    0xEEFFF6CC.toInt(),
                    0x88F0B43C.toInt(),
                    0x00000000
                ),
                floatArrayOf(0.0f, 0.64f, 0.80f, 0.90f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cx, size * 0.48f, ringPaint)
        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        return tex
    }

    private fun uploadBitmapToTexture(bitmap: Bitmap): Texture {
        val w = bitmap.width
        val h = bitmap.height
        val byteBuf = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder())
        bitmap.copyPixelsToBuffer(byteBuf)
        byteBuf.rewind()

        val texture = Texture.Builder()
            .width(w)
            .height(h)
            .levels(4)
            .sampler(Texture.Sampler.SAMPLER_2D)
            .format(Texture.InternalFormat.SRGB8_A8)
            .usage(Texture.Usage.DEFAULT or Texture.Usage.GEN_MIPMAPPABLE)
            .build(engine)

        val pbd = Texture.PixelBufferDescriptor(
            byteBuf,
            Texture.Format.RGBA,
            Texture.Type.UBYTE
        )
        texture.setImage(engine, 0, pbd)
        texture.generateMipmaps(engine)
        return texture
    }

    private fun fitTextSize(paint: Paint, text: String, maxWidth: Float, startSize: Float): Float {
        var sz = startSize
        paint.textSize = sz
        while (sz > 22f && paint.measureText(text) > maxWidth) {
            sz -= 2.0f
            paint.textSize = sz
        }
        return sz
    }

    fun destroy() {
        textureCache.values.forEach { engine.destroyTexture(it) }
        textureCache.clear()
        engine.destroyTexture(globeAuraTexture)
        engine.destroyTexture(globeRimSheenTexture)
        engine.destroyTexture(stemTexture)
        engine.destroyTexture(shockwaveTexture)
        engine.destroyVertexBuffer(quadVertexBuffer)
        engine.destroyIndexBuffer(quadIndexBuffer)
        engine.destroyMaterial(cardMaterial)
        engine.destroyMaterial(haloMaterial)
        MaterialBuilder.shutdown()
    }
}
