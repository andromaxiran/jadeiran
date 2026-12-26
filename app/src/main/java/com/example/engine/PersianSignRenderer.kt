package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Generates crisp Persian RTL signboard textures using Android Canvas + bundled Vazirmatn font
 * and draws them in OpenGL ES 2.0 as fog-matched textured quads.
 */
object PersianSignRenderer {

    enum class SignId {
        GANTRY_TEHRAN_RIGHT,
        GANTRY_TEHRAN_LEFT,
        GANTRY_CHALUS_RIGHT,
        GANTRY_CHALUS_LEFT,
        SHOP_FRUIT,
        SHOP_SUPERMARKET,
        SHOP_BAKERY,
        SHOP_KABABI,
        SHOP_MECHANIC,
        SHOP_PHARMACY,
        SHOP_COFFEE,
        BUS_STOP,
        STREET_CREATOR,
        STREET_SPEED,
        STREET_HEMMAT,
        HAZARD_ROADWORK,
    }

    private data class SignSpec(
        val widthPx: Int,
        val heightPx: Int,
        val bgTop: Int,
        val bgBottom: Int,
        val borderColor: Int,
        val textColor: Int,
        val title: String,
        val subtitle: String? = null,
        val accentBadge: String? = null,
        val accentColor: Int = Color.TRANSPARENT,
        val isCross: Boolean = false,
        val isFruitDots: Boolean = false,
        val isBusIcon: Boolean = false,
    )

    private val specs = mapOf(
        SignId.GANTRY_TEHRAN_RIGHT to SignSpec(
            512, 192,
            bgTop = 0xFF0A6B40.toInt(), bgBottom = 0xFF064D2D.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "بزرگراه همت", subtitle = "تهران • غرب   ←",
        ),
        SignId.GANTRY_TEHRAN_LEFT to SignSpec(
            512, 192,
            bgTop = 0xFF0A6B40.toInt(), bgBottom = 0xFF064D2D.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "برج میلاد", subtitle = "میدان آزادی ۲ کیلومتر  →",
        ),
        SignId.GANTRY_CHALUS_RIGHT to SignSpec(
            512, 192,
            bgTop = 0xFF0A6B40.toInt(), bgBottom = 0xFF064D2D.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "جاده چالوس", subtitle = "دریای خزر • شمال   ←",
        ),
        SignId.GANTRY_CHALUS_LEFT to SignSpec(
            512, 192,
            bgTop = 0xFF0A6B40.toInt(), bgBottom = 0xFF064D2D.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "تونل کندوان", subtitle = "هزارچم ۵ کیلومتر  →",
        ),
        SignId.SHOP_FRUIT to SignSpec(
            512, 160,
            bgTop = 0xFF1B8A3B.toInt(), bgBottom = 0xFF0F5E27.toInt(),
            borderColor = 0xFFFFD54F.toInt(), textColor = Color.WHITE,
            title = "میوه فروشی", subtitle = "میوه و تره‌بار تازه",
            isFruitDots = true,
        ),
        SignId.SHOP_SUPERMARKET to SignSpec(
            512, 160,
            bgTop = 0xFF0F4FA8.toInt(), bgBottom = 0xFF0A3270.toInt(),
            borderColor = 0xFFF8FAFC.toInt(), textColor = Color.WHITE,
            title = "سوپرمارکت", subtitle = "مواد غذایی و لبنیات",
        ),
        SignId.SHOP_BAKERY to SignSpec(
            512, 160,
            bgTop = 0xFFB45309.toInt(), bgBottom = 0xFF7C2D12.toInt(),
            borderColor = 0xFFFDE68A.toInt(), textColor = 0xFFFFFBEB.toInt(),
            title = "نانوایی سنگک", subtitle = "نان داغ و تازه",
        ),
        SignId.SHOP_KABABI to SignSpec(
            512, 160,
            bgTop = 0xFFB91C1C.toInt(), bgBottom = 0xFF7F1D1D.toInt(),
            borderColor = 0xFFFBBF24.toInt(), textColor = Color.WHITE,
            title = "کبابی و رستوران", subtitle = "چلوکباب • جوجه",
        ),
        SignId.SHOP_MECHANIC to SignSpec(
            512, 160,
            bgTop = 0xFF1F2937.toInt(), bgBottom = 0xFF111827.toInt(),
            borderColor = 0xFFFACC15.toInt(), textColor = 0xFFFACC15.toInt(),
            title = "مکانیکی و پنچرگیری", subtitle = "تنظیم موتور • تعویض روغن",
        ),
        SignId.SHOP_PHARMACY to SignSpec(
            512, 160,
            bgTop = 0xFFF8FAFC.toInt(), bgBottom = 0xFFE2E8F0.toInt(),
            borderColor = 0xFF059669.toInt(), textColor = 0xFF065F46.toInt(),
            title = "داروخانه", subtitle = "شبانه‌روزی",
            isCross = true,
        ),
        SignId.SHOP_COFFEE to SignSpec(
            512, 160,
            bgTop = 0xFF451A03.toInt(), bgBottom = 0xFF290F02.toInt(),
            borderColor = 0xFFD97706.toInt(), textColor = 0xFFFEF3C7.toInt(),
            title = "کافی‌شاپ", subtitle = "قهوه • چای • کیک",
        ),
        SignId.BUS_STOP to SignSpec(
            320, 224,
            bgTop = 0xFF0284C7.toInt(), bgBottom = 0xFF0369A1.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "ایستگاه اتوبوس", subtitle = "خط ویژه شهر",
            isBusIcon = true,
        ),
        SignId.STREET_CREATOR to SignSpec(
            512, 160,
            bgTop = 0xFF0F172A.toInt(), bgBottom = 0xFF1E293B.toInt(),
            borderColor = 0xFF00C2A8.toInt(), textColor = 0xFFF8FAFC.toInt(),
            title = "ساخته شده توسط احمد شمسایی", subtitle = "جاده ایران • نسخه سه‌بعدی",
        ),
        SignId.STREET_SPEED to SignSpec(
            256, 256,
            bgTop = 0xFFF8FAFC.toInt(), bgBottom = 0xFFF1F5F9.toInt(),
            borderColor = 0xFFDC2626.toInt(), textColor = 0xFF111827.toInt(),
            title = "۹۰", subtitle = "سرعت مجاز",
        ),
        SignId.STREET_HEMMAT to SignSpec(
            384, 160,
            bgTop = 0xFF1D4ED8.toInt(), bgBottom = 0xFF1E3A8A.toInt(),
            borderColor = Color.WHITE, textColor = Color.WHITE,
            title = "خیابان آزادی", subtitle = "منطقه تهران",
        ),
        SignId.HAZARD_ROADWORK to SignSpec(
            448, 176,
            bgTop = 0xFFFACC15.toInt(), bgBottom = 0xFFEAB308.toInt(),
            borderColor = 0xFF111827.toInt(), textColor = 0xFF111827.toInt(),
            title = "تعمیرات خیابان", subtitle = "خطر! کاهش سرعت",
        ),
    )

    class TextureBank(context: Context) {
        private val textures = HashMap<SignId, Int>()
        private val quadBuffer: FloatBuffer
        private val typeface: Typeface

        init {
            typeface = try {
                ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
            } catch (_: Throwable) {
                Typeface.DEFAULT_BOLD
            }

            // Interleaved pos(x,y,z) + uv(u,v) facing +Z (toward driver/camera)
            val verts = floatArrayOf(
                -0.5f, -0.5f, 0f, 0f, 1f,
                 0.5f, -0.5f, 0f, 1f, 1f,
                 0.5f,  0.5f, 0f, 1f, 0f,
                -0.5f, -0.5f, 0f, 0f, 1f,
                 0.5f,  0.5f, 0f, 1f, 0f,
                -0.5f,  0.5f, 0f, 0f, 0f,
            )
            quadBuffer = ByteBuffer.allocateDirect(verts.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .apply {
                    put(verts)
                    position(0)
                }
        }

        fun getTextureId(id: SignId): Int {
            textures[id]?.let { return it }
            val spec = specs.getValue(id)
            val bmp = renderBitmap(spec, typeface)
            val texIds = IntArray(1)
            GLES20.glGenTextures(1, texIds, 0)
            val texId = texIds[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            bmp.recycle()
            textures[id] = texId
            return texId
        }

        fun bindQuad(aPos: Int, aTex: Int) {
            quadBuffer.position(0)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 20, quadBuffer)
            GLES20.glEnableVertexAttribArray(aPos)
            quadBuffer.position(3)
            GLES20.glVertexAttribPointer(aTex, 2, GLES20.GL_FLOAT, false, 20, quadBuffer)
            GLES20.glEnableVertexAttribArray(aTex)
        }

        fun release() {
            if (textures.isNotEmpty()) {
                val arr = textures.values.toIntArray()
                GLES20.glDeleteTextures(arr.size, arr, 0)
                textures.clear()
            }
        }
    }

    private fun renderBitmap(spec: SignSpec, font: Typeface): Bitmap {
        val w = spec.widthPx
        val h = spec.heightPx
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, h.toFloat(), spec.bgTop, spec.bgBottom, Shader.TileMode.CLAMP)
        }
        val radius = if (w == h) w * 0.5f else 22f
        val rect = RectF(6f, 6f, w - 6f, h - 6f)
        if (w == h) {
            canvas.drawCircle(w * 0.5f, h * 0.5f, w * 0.46f, bgPaint)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 22f
                color = spec.borderColor
            }
            canvas.drawCircle(w * 0.5f, h * 0.5f, w * 0.42f, border)
        } else {
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 9f
                color = spec.borderColor
            }
            val inner = RectF(12f, 12f, w - 12f, h - 12f)
            canvas.drawRoundRect(inner, radius - 4f, radius - 4f, border)
        }

        // Decorative Iranian icon badges
        if (spec.isCross) {
            val green = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF059669.toInt() }
            canvas.drawRoundRect(RectF(42f, h * 0.5f - 14f, 110f, h * 0.5f + 14f), 6f, 6f, green)
            canvas.drawRoundRect(RectF(62f, h * 0.5f - 34f, 90f, h * 0.5f + 34f), 6f, 6f, green)
        }
        if (spec.isFruitDots) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = 0xFFEF4444.toInt(); canvas.drawCircle(54f, h * 0.5f - 12f, 20f, p)
            p.color = 0xFFF97316.toInt(); canvas.drawCircle(80f, h * 0.5f + 16f, 18f, p)
            p.color = 0xFFFACC15.toInt(); canvas.drawCircle(46f, h * 0.5f + 22f, 14f, p)
        }
        if (spec.isBusIcon) {
            val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val blue = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0284C7.toInt() }
            val busLeft = w * 0.5f - 48f
            val busTop = 26f
            canvas.drawRoundRect(RectF(busLeft, busTop, busLeft + 96f, busTop + 66f), 14f, 14f, white)
            canvas.drawRoundRect(RectF(busLeft + 10f, busTop + 10f, busLeft + 86f, busTop + 36f), 6f, 6f, blue)
            canvas.drawCircle(busLeft + 22f, busTop + 52f, 6f, blue)
            canvas.drawCircle(busLeft + 74f, busTop + 52f, 6f, blue)
            canvas.drawRect(busLeft + 16f, busTop + 64f, busLeft + 30f, busTop + 74f, white)
            canvas.drawRect(busLeft + 66f, busTop + 64f, busLeft + 80f, busTop + 74f, white)
        }

        // Title text (auto-fit width for longer Persian phrases like creator credit)
        val baseTitleSize = when {
            w == h -> 92f
            spec.isBusIcon -> 44f
            spec.title.length > 20 -> 36f
            spec.title.length > 14 -> 46f
            else -> 58f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(font, Typeface.BOLD)
            color = spec.textColor
            textAlign = Paint.Align.CENTER
            textSize = baseTitleSize
        }
        val maxTextW = w - (if (spec.isCross || spec.isFruitDots) 140f else 48f)
        while (titlePaint.measureText(spec.title) > maxTextW && titlePaint.textSize > 22f) {
            titlePaint.textSize -= 2f
        }
        val centerX = if (spec.isCross || spec.isFruitDots) (w * 0.56f) else (w * 0.5f)
        val titleY = when {
            w == h -> h * 0.54f
            spec.isBusIcon -> 148f
            spec.subtitle != null -> h * 0.48f
            else -> h * 0.60f
        }
        canvas.drawText(spec.title, centerX, titleY, titlePaint)

        // Subtitle text
        if (spec.subtitle != null) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                typeface = Typeface.create(font, Typeface.NORMAL)
                color = if (spec.textColor == Color.WHITE) 0xFFE2E8F0.toInt() else spec.textColor
                textAlign = Paint.Align.CENTER
                textSize = when {
                    w == h -> 30f
                    spec.isBusIcon -> 26f
                    else -> 28f
                }
            }
            while (subPaint.measureText(spec.subtitle) > maxTextW && subPaint.textSize > 16f) {
                subPaint.textSize -= 1.5f
            }
            val subY = when {
                w == h -> h * 0.72f
                spec.isBusIcon -> 188f
                else -> h * 0.79f
            }
            canvas.drawText(spec.subtitle, centerX, subY, subPaint)
        }

        return bmp
    }
}
