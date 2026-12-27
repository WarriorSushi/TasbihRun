package com.tasbihrun.dhikr.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders crystal-clear 3D glowing golden Islamic geometric Dhikr Medallions
 * supporting Arabic + English Transliteration (default), Arabic-only, English-only,
 * and optional English meaning, plus an additive warm golden sparkle halo.
 */
class MedallionBillboardRenderer(private val engine: Engine) {

    private data class CacheKey(
        val phrase: DhikrPhrase,
        val script: MedallionScript,
        val showMeaning: Boolean
    )

    private val textureCache = mutableMapOf<CacheKey, Texture>()
    private val haloTexture: Texture
    private val shockwaveTexture: Texture
    private val discMaterial: Material
    private val haloMaterial: Material
    private val quadVertexBuffer: VertexBuffer
    private val quadIndexBuffer: IndexBuffer
    private val sampler = TextureSampler(
        TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR,
        TextureSampler.MagFilter.LINEAR,
        TextureSampler.WrapMode.CLAMP_TO_EDGE
    )

    init {
        MaterialBuilder.init()

        val discPkg = MaterialBuilder()
            .name("MedallionDiscMaterial")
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
                    material.baseColor = vec4(c.rgb * materialParams.glowBoost * alpha, alpha);
                }
                """.trimIndent()
            )
            .build()

        discMaterial = Material.Builder()
            .payload(discPkg.buffer, discPkg.buffer.remaining())
            .build(engine)

        val haloPkg = MaterialBuilder()
            .name("MedallionHaloMaterial")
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

        // Unit quad [-0.5..+0.5] in XY facing +Z, with UV0 (flipped V for Android Bitmap top-left origin)
        val vertices = floatArrayOf(
            // x, y, z,    u, v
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

        haloTexture = buildHaloTexture()
        shockwaveTexture = buildShockwaveRingTexture()
    }

    class ShockwaveVisualEntity(
        val entity: Int,
        val matInstance: MaterialInstance
    )

    fun createShockwaveVisual(): ShockwaveVisualEntity {
        val em = EntityManager.get()
        val e = em.create()
        engine.transformManager.create(e)
        val inst = haloMaterial.createInstance()
        inst.setParameter("haloTex", shockwaveTexture, sampler)
        inst.setParameter("intensity", 1.8f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 2.2f, 2.2f, 0.1f))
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

    class MedallionVisualEntity(
        val rootEntity: Int,
        val frontFaceEntity: Int,
        val haloEntity: Int,
        val frontMatInstance: MaterialInstance,
        val haloMatInstance: MaterialInstance
    )

    fun createMedallionVisual(
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean
    ): MedallionVisualEntity {
        val em = EntityManager.get()
        val tm = engine.transformManager
        val root = em.create()
        tm.create(root)

        val front = em.create()
        tm.create(front, tm.getInstance(root), floatArrayOf(
            1.08f, 0f, 0f, 0f,
            0f, 1.08f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0.068f, 1f
        ))

        val halo = em.create()
        tm.create(halo, tm.getInstance(root), floatArrayOf(
            2.10f, 0f, 0f, 0f,
            0f, 2.10f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, -0.02f, 1f
        ))

        val frontInst = discMaterial.createInstance()
        val tex = getOrCreateMedallionTexture(phrase, script, showMeaning)
        frontInst.setParameter("albedoTex", tex, sampler)
        frontInst.setParameter("glowBoost", 1.18f)
        frontInst.setParameter("opacity", 1.0f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 0.6f, 0.6f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, frontInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(5)
            .build(engine, front)

        val haloInst = haloMaterial.createInstance()
        haloInst.setParameter("haloTex", haloTexture, sampler)
        haloInst.setParameter("intensity", 0.92f)

        RenderableManager.Builder(1)
            .boundingBox(Box(0f, 0f, 0f, 1.1f, 1.1f, 0.05f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, quadVertexBuffer, quadIndexBuffer, 0, 6)
            .material(0, haloInst)
            .castShadows(false)
            .receiveShadows(false)
            .culling(false)
            .priority(6)
            .build(engine, halo)

        return MedallionVisualEntity(root, front, halo, frontInst, haloInst)
    }

    fun updateMedallionText(
        visual: MedallionVisualEntity,
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean
    ) {
        val tex = getOrCreateMedallionTexture(phrase, script, showMeaning)
        visual.frontMatInstance.setParameter("albedoTex", tex, sampler)
    }

    fun destroyMedallionVisual(visual: MedallionVisualEntity) {
        engine.destroyEntity(visual.frontFaceEntity)
        engine.destroyEntity(visual.haloEntity)
        engine.destroyEntity(visual.rootEntity)
        EntityManager.get().destroy(visual.frontFaceEntity)
        EntityManager.get().destroy(visual.haloEntity)
        EntityManager.get().destroy(visual.rootEntity)
        engine.destroyMaterialInstance(visual.frontMatInstance)
        engine.destroyMaterialInstance(visual.haloMatInstance)
    }

    private fun getOrCreateMedallionTexture(
        phrase: DhikrPhrase,
        script: MedallionScript,
        showMeaning: Boolean
    ): Texture {
        val key = CacheKey(phrase, script, showMeaning)
        textureCache[key]?.let { return it }

        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val outerR = size * 0.465f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Radiant luminous burnished gold coin base disc (matching golden glowing coin in reference!)
        paint.shader = RadialGradient(
            cx - size * 0.08f,
            cy - size * 0.12f,
            outerR * 1.15f,
            intArrayOf(0xFFFFF6CE.toInt(), 0xFFF5C963.toInt(), 0xFFD4972C.toInt(), 0xFF9C6614.toInt()),
            floatArrayOf(0.0f, 0.48f, 0.85f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, outerR, paint)
        paint.shader = null

        // 2. Beveled outer gold rim & recessed inner dark-amber ring
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }
        strokePaint.strokeWidth = 10f
        strokePaint.shader = LinearGradient(
            0f, 0f, size.toFloat(), size.toFloat(),
            0xFFFFF3C4.toInt(), 0xFF8C5D14.toInt(), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, outerR - 5f, strokePaint)
        strokePaint.shader = null

        // 3. 16-fold Andalusian Islamic geometric star filigree border band
        val filigreeOuterR = outerR - 14f
        val filigreeInnerR = outerR - 54f
        strokePaint.color = 0x996B4208.toInt()
        strokePaint.strokeWidth = 2.6f
        canvas.drawCircle(cx, cy, filigreeOuterR, strokePaint)
        canvas.drawCircle(cx, cy, filigreeInnerR, strokePaint)

        val starPath = Path()
        val points = 16
        for (s in 0 until 2) {
            starPath.reset()
            val phaseOffset = s * (PI / points)
            for (i in 0..points) {
                val a1 = i * (2.0 * PI / points) + phaseOffset
                val a2 = a1 + (PI / points)
                val x1 = (cx + cos(a1) * filigreeOuterR).toFloat()
                val y1 = (cy + sin(a1) * filigreeOuterR).toFloat()
                val x2 = (cx + cos(a2) * filigreeInnerR).toFloat()
                val y2 = (cy + sin(a2) * filigreeInnerR).toFloat()
                if (i == 0) starPath.moveTo(x1, y1) else starPath.lineTo(x1, y1)
                starPath.lineTo(x2, y2)
            }
            starPath.close()
            strokePaint.color = if (s == 0) 0xAAFFF0B5.toInt() else 0x8875490B.toInt()
            strokePaint.strokeWidth = if (s == 0) 2.5f else 2.0f
            canvas.drawPath(starPath, strokePaint)
        }

        // 4. Radiant Royal Burnished Amber-Bronze Center Plate (looks like pure sculpted 24k gold in ALL 4 zones with >10:1 ivory calligraphy contrast!)
        val plateR = filigreeInnerR - 3f
        paint.shader = RadialGradient(
            cx - 18f, cy - 32f, plateR * 1.22f,
            intArrayOf(0xFF7D4B0E.toInt(), 0xFF522E06.toInt(), 0xFF331B03.toInt()),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, plateR, paint)
        paint.shader = null

        strokePaint.color = 0xFFFFEA9F.toInt()
        strokePaint.strokeWidth = 4.8f
        canvas.drawCircle(cx, cy, plateR, strokePaint)

        // Inner fine gold hairline ring + 8 delicate cardinal gold star-dots framing the calligraphy
        strokePaint.color = 0xBBFAD57F.toInt()
        strokePaint.strokeWidth = 2.0f
        val innerHairR = plateR - 11f
        canvas.drawCircle(cx, cy, innerHairR, strokePaint)
        paint.color = 0xDDFFE89E.toInt()
        for (k in 0 until 8) {
            val a = k * (PI / 4.0)
            val dx = (cx + cos(a) * innerHairR).toFloat()
            val dy = (cy + sin(a) * innerHairR).toFloat()
            canvas.drawCircle(dx, dy, if (k % 2 == 0) 4.2f else 2.8f, paint)
        }

        // 5. Extra-Bold, Thick, High-Contrast Ivory-White Arabic + Luminous Gold Transliteration Typography
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            isFakeBoldText = true
            color = 0xFFFFFDF7.toInt()
            setShadowLayer(8f, 0f, 3f, 0xFF03050F.toInt())
        }

        when (script) {
            MedallionScript.ARABIC_AND_TRANSLITERATION -> {
                // Keep the 3D coin bold, iconic & ultra-legible (Arabic + Transliteration only; clear Meaning sits cleanly on the HUD!)
                textPaint.color = 0xFFFFFDF7.toInt()
                textPaint.strokeWidth = 2.8f
                textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textPaint.textSize = fitTextSize(textPaint, phrase.arabic, maxWidth = plateR * 1.76f, startSize = 88f)
                val arabicY = cy - 10f
                canvas.drawText(phrase.arabic, cx, arabicY, textPaint)

                // Luminous golden ornamental diamond divider
                drawOrnamentalDivider(canvas, cx, arabicY + 26f, width = plateR * 1.12f)

                // Bottom: Extra-bold high-contrast pale-gold uppercase English transliteration
                textPaint.color = 0xFFFFE590.toInt()
                textPaint.strokeWidth = 2.0f
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.letterSpacing = 0.06f
                textPaint.textSize = fitTextSize(textPaint, phrase.transliteration.uppercase(), maxWidth = plateR * 1.76f, startSize = 42f)
                val transY = arabicY + 72f
                canvas.drawText(phrase.transliteration.uppercase(), cx, transY, textPaint)
                textPaint.letterSpacing = 0f
            }

            MedallionScript.ARABIC_ONLY -> {
                textPaint.color = 0xFFFFFDF7.toInt()
                textPaint.strokeWidth = 2.8f
                textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textPaint.textSize = fitTextSize(textPaint, phrase.arabic, maxWidth = plateR * 1.76f, startSize = 94f)
                val y = if (showMeaning) cy + 4f else cy + 28f
                canvas.drawText(phrase.arabic, cx, y, textPaint)
                if (showMeaning) {
                    drawOrnamentalDivider(canvas, cx, y + 26f, width = plateR * 0.96f)
                    textPaint.color = 0xFFFFE590.toInt()
                    textPaint.strokeWidth = 0.8f
                    textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                    textPaint.textSize = fitTextSize(textPaint, phrase.englishMeaning, maxWidth = plateR * 1.56f, startSize = 24f)
                    canvas.drawText(phrase.englishMeaning, cx, y + 58f, textPaint)
                }
            }

            MedallionScript.ENGLISH_ONLY -> {
                textPaint.color = 0xFFFFFDF7.toInt()
                textPaint.strokeWidth = 2.1f
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.letterSpacing = 0.06f
                textPaint.textSize = fitTextSize(textPaint, phrase.transliteration.uppercase(), maxWidth = plateR * 1.76f, startSize = 46f)
                val y = if (showMeaning) cy - 4f else cy + 16f
                canvas.drawText(phrase.transliteration.uppercase(), cx, y, textPaint)
                textPaint.letterSpacing = 0f
                if (showMeaning) {
                    drawOrnamentalDivider(canvas, cx, y + 24f, width = plateR * 0.96f)
                    textPaint.color = 0xFFFFE590.toInt()
                    textPaint.strokeWidth = 0.8f
                    textPaint.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                    textPaint.textSize = fitTextSize(textPaint, phrase.englishMeaning, maxWidth = plateR * 1.56f, startSize = 24f)
                    canvas.drawText(phrase.englishMeaning, cx, y + 56f, textPaint)
                }
            }
        }

        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        textureCache[key] = tex
        return tex
    }

    private fun buildShockwaveRingTexture(): Texture {
        val size = 512
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f

        // Concentric glowing golden shockwave ring + 16-point Andalusian geometric starburst rays!
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, size * 0.49f,
                intArrayOf(
                    0x00FFE89E,
                    0x44FFD66B.toInt(),
                    0xFFFFF6CC.toInt(),
                    0xCCF4B844.toInt(),
                    0x00E29D32
                ),
                floatArrayOf(0.0f, 0.56f, 0.76f, 0.88f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, size * 0.49f, ringPaint)

        val starStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.6f
            color = 0xEEFFF5C8.toInt()
        }
        val starPath = Path()
        val pts = 16
        val rOut = size * 0.44f
        val rIn = size * 0.31f
        for (i in 0 until pts) {
            val a1 = i * (2.0 * PI / pts)
            val a2 = a1 + (PI / pts)
            val x1 = (cx + cos(a1) * rOut).toFloat()
            val y1 = (cy + sin(a1) * rOut).toFloat()
            val x2 = (cx + cos(a2) * rIn).toFloat()
            val y2 = (cy + sin(a2) * rIn).toFloat()
            if (i == 0) starPath.moveTo(x1, y1) else starPath.lineTo(x1, y1)
            starPath.lineTo(x2, y2)
        }
        starPath.close()
        canvas.drawPath(starPath, starStroke)

        // Luminous cardinal sparkle diamonds around the shockwave perimeter
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFAEA.toInt()
            style = Paint.Style.FILL
        }
        for (i in 0 until pts) {
            val a = i * (2.0 * PI / pts)
            val px = (cx + cos(a) * (size * 0.455f)).toFloat()
            val py = (cy + sin(a) * (size * 0.455f)).toFloat()
            canvas.drawCircle(px, py, if (i % 2 == 0) 5.5f else 3.2f, dotPaint)
        }

        val tex = uploadBitmapToTexture(bmp)
        bmp.recycle()
        return tex
    }

    private fun buildHaloTexture(): Texture {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size * 0.5f
        val cy = size * 0.5f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = RadialGradient(
            cx, cy, size * 0.5f,
            intArrayOf(
                0xDDFFE999.toInt(),
                0x88F5BE58.toInt(),
                0x28E29D32.toInt(),
                0x00E29D32
            ),
            floatArrayOf(0.18f, 0.45f, 0.76f, 1.0f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, cy, size * 0.5f, paint)
        paint.shader = null

        // Delicate warm golden sparkle motes around the medallion halo (matching concept art!)
        paint.color = 0xCCFFF4C8.toInt()
        val moteAngles = floatArrayOf(0.3f, 0.95f, 1.65f, 2.3f, 3.05f, 3.8f, 4.55f, 5.25f, 5.9f)
        val moteRadii = floatArrayOf(0.33f, 0.38f, 0.35f, 0.41f, 0.34f, 0.39f, 0.36f, 0.42f, 0.35f)
        for (i in moteAngles.indices) {
            val mx = cx + cos(moteAngles[i]) * size * moteRadii[i]
            val my = cy + sin(moteAngles[i]) * size * moteRadii[i]
            canvas.drawCircle(mx, my, if (i % 2 == 0) 3.2f else 2.2f, paint)
        }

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
        while (sz > 15f && paint.measureText(text) > maxWidth) {
            sz -= 1.5f
            paint.textSize = sz
        }
        return sz
    }

    private fun drawOrnamentalDivider(canvas: Canvas, cx: Float, y: Float, width: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCE8C36A.toInt()
            strokeWidth = 2.4f
            style = Paint.Style.STROKE
        }
        val half = width * 0.5f
        canvas.drawLine(cx - half, y, cx - 10f, y, p)
        canvas.drawLine(cx + 10f, y, cx + half, y, p)
        val diamond = Path().apply {
            moveTo(cx, y - 5.5f)
            lineTo(cx + 6.5f, y)
            lineTo(cx, y + 5.5f)
            lineTo(cx - 6.5f, y)
            close()
        }
        p.style = Paint.Style.FILL
        canvas.drawPath(diamond, p)
    }

    fun destroy() {
        textureCache.values.forEach { engine.destroyTexture(it) }
        textureCache.clear()
        engine.destroyTexture(haloTexture)
        engine.destroyTexture(shockwaveTexture)
        engine.destroyVertexBuffer(quadVertexBuffer)
        engine.destroyIndexBuffer(quadIndexBuffer)
        engine.destroyMaterial(discMaterial)
        engine.destroyMaterial(haloMaterial)
        MaterialBuilder.shutdown()
    }
}
