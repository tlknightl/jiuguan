package com.sillytavern.viewer

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import kotlin.math.PI
import kotlin.math.sin

/**
 * 控制台外观主题与绘制工具：
 * - STYLE_MATTE (0)：哑光极简（默认，原汁原味）
 * - STYLE_INK (1)：水墨风（生宣/砚墨底 + 远山淡墨晕染 + 朱砂方印点缀 + 衬线字体）
 * - STYLE_PIXEL_WINTER (2)：像素冬日风（雪昼/雪夜底 + 像素雪檐与雪花剪影 + 直角立体描边 + 等宽字体）
 *
 * 三套外观均同时支持深色与浅色模式。
 */
data class ConsoleThemePalette(
    val style: Int,
    val isDark: Boolean,
    val surfaceBase: Int,
    val surfaceTile: Int,
    val surfaceTileActive: Int,
    val surfacePill: Int,
    val surfacePillActive: Int,
    val surfaceInput: Int,
    val borderSubtle: Int,
    val borderActive: Int,
    val divider: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val accent: Int,
    val statusOn: Int,
    val statusOff: Int,
    val btnPrimaryBg: Int,
    val btnPrimaryText: Int,
    val btnSecondaryBg: Int,
    val btnSecondaryText: Int,
    val danger: Int,
    val pixelShadow: Int = 0,
    val pixelHighlight: Int = 0
) {
    val isInk: Boolean get() = style == STYLE_INK
    val isPixelWinter: Boolean get() = style == STYLE_PIXEL_WINTER

    fun effectiveRadius(defaultRadiusPx: Float, kind: String): Float {
        return when (style) {
            STYLE_PIXEL_WINTER -> 0f
            STYLE_INK -> when (kind) {
                "sheet" -> (defaultRadiusPx * 0.45f).coerceAtMost(defaultRadiusPx)
                "pill" -> (defaultRadiusPx * 0.22f).coerceAtMost(defaultRadiusPx)
                else -> (defaultRadiusPx * 0.28f).coerceAtMost(defaultRadiusPx)
            }
            else -> defaultRadiusPx
        }
    }

    fun roundedCard(
        fillColor: Int = surfaceTile,
        strokeColor: Int = borderSubtle,
        strokePx: Int = 1,
        radiusPx: Float
    ): Drawable {
        if (isPixelWinter) {
            val border = strokePx.coerceAtLeast(1)
            val shadowOffset = border.coerceAtLeast(2)
            val shadowLayer = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(pixelShadow)
            }
            val faceLayer = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(fillColor)
                setStroke(border, strokeColor)
            }
            val highlightLayer = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(pixelHighlight)
            }
            return LayerDrawable(arrayOf(shadowLayer, faceLayer, highlightLayer)).apply {
                setLayerInset(0, shadowOffset, shadowOffset, 0, 0)
                setLayerInset(1, 0, 0, shadowOffset, shadowOffset)
                setLayerGravity(2, Gravity.TOP or Gravity.FILL_HORIZONTAL)
                setLayerInset(2, border, border, shadowOffset + border, 0)
                setLayerHeight(2, (border / 2).coerceAtLeast(1))
            }
        }
        val adjRadius = if (isInk) effectiveRadius(radiusPx, "card") else radiusPx
        val adjStroke = if (isInk) strokePx.coerceAtLeast(1) else strokePx
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            if (adjStroke > 0) {
                setStroke(adjStroke, strokeColor)
            }
            cornerRadius = adjRadius
        }
    }

    fun pillCard(
        fillColor: Int,
        strokeColor: Int,
        strokePx: Int,
        radiusPx: Float
    ): Drawable {
        if (isPixelWinter) {
            val border = strokePx.coerceAtLeast(1)
            return GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(fillColor)
                setStroke(border, strokeColor)
            }
        }
        val adjRadius = if (isInk) effectiveRadius(radiusPx, "pill") else radiusPx
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            if (strokePx > 0) {
                setStroke(strokePx, strokeColor)
            }
            cornerRadius = adjRadius
        }
    }

    fun indicatorDot(color: Int): Drawable {
        return GradientDrawable().apply {
            when (style) {
                STYLE_PIXEL_WINTER -> {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 0f
                }
                STYLE_INK -> {
                    // 朱印式微方点
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 2f
                }
                else -> {
                    shape = GradientDrawable.OVAL
                }
            }
            setColor(color)
        }
    }

    fun badgeDrawable(fillColor: Int, strokeColor: Int, strokePx: Int, radiusPx: Float): Drawable {
        return when (style) {
            STYLE_INK -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.argb(if (isDark) 34 else 22, Color.red(accent), Color.green(accent), Color.blue(accent)))
                setStroke(strokePx.coerceAtLeast(1), accent)
                cornerRadius = 3f
            }
            STYLE_PIXEL_WINTER -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(fillColor)
                setStroke(strokePx.coerceAtLeast(1), accent)
                cornerRadius = 0f
            }
            else -> roundedCard(
                fillColor = fillColor,
                strokeColor = strokeColor,
                strokePx = strokePx,
                radiusPx = radiusPx
            )
        }
    }

    fun topSheetBackground(topRadiusPx: Float, strokePx: Int, density: Float = 2f): Drawable {
        val effRadius = effectiveRadius(topRadiusPx, "sheet")
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(surfaceBase)
            setStroke(strokePx.coerceAtLeast(1), if (isPixelWinter) borderActive else borderSubtle)
            cornerRadii = floatArrayOf(
                effRadius, effRadius,
                effRadius, effRadius,
                0f, 0f,
                0f, 0f
            )
        }
        return when (style) {
            STYLE_INK -> LayerDrawable(arrayOf(base, InkWashBackdropDrawable(isDark, density)))
            STYLE_PIXEL_WINTER -> LayerDrawable(
                arrayOf(base, PixelWinterBackdropDrawable(isDark, density, strokePx.coerceAtLeast(1)))
            )
            else -> base
        }
    }

    /**
     * 水墨风背景装饰：极低透明度的淡墨远山层叠与宣纸纤维短纹，仅绘制在弹窗底层，不影响文字对比度。
     */
    private class InkWashBackdropDrawable(
        private val isDark: Boolean,
        private val density: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ridgePath = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return

            val inkRgb = if (isDark) Color.rgb(214, 204, 186) else Color.rgb(42, 37, 32)
            val sealRgb = if (isDark) Color.rgb(196, 98, 86) else Color.rgb(166, 61, 50)

            // 1. 宣纸纤维微纹（固定伪随机坐标，避免闪烁）
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 0.8f * density
            paint.color = Color.argb(if (isDark) 10 else 11, Color.red(inkRgb), Color.green(inkRgb), Color.blue(inkRgb))
            for (i in 0 until 26) {
                val fx = (((i * 73 + 17) % 97) / 97f) * w
                val fy = (((i * 41 + 29) % 89) / 89f) * h
                val len = (10f + (i % 5) * 6f) * density
                val dy = ((i % 3) - 1) * 1.4f * density
                canvas.drawLine(fx, fy, fx + len, fy + dy, paint)
            }

            // 2. 右上角一抹淡墨云气晕染
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(if (isDark) 12 else 10, Color.red(inkRgb), Color.green(inkRgb), Color.blue(inkRgb))
            canvas.drawCircle(w * 0.90f, h * 0.08f, w * 0.24f, paint)
            paint.color = Color.argb(if (isDark) 9 else 8, Color.red(inkRgb), Color.green(inkRgb), Color.blue(inkRgb))
            canvas.drawCircle(w * 0.78f, h * 0.04f, w * 0.16f, paint)

            // 3. 底部两层远山淡墨轮廓（平缓留白）
            drawMountainLayer(
                canvas, w, h,
                baseY = h * 0.84f,
                amp = h * 0.055f,
                phase = 0.4f,
                alpha = if (isDark) 16 else 14,
                rgb = inkRgb
            )
            drawMountainLayer(
                canvas, w, h,
                baseY = h * 0.91f,
                amp = h * 0.038f,
                phase = 2.1f,
                alpha = if (isDark) 24 else 20,
                rgb = inkRgb
            )

            // 4. 右下角微缩朱砂方印落款装饰（极小不抢眼）
            val stampSize = 8f * density
            val sx = w - stampSize - 14f * density
            val sy = h - stampSize - 14f * density
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f * density
            paint.color = Color.argb(if (isDark) 92 else 82, Color.red(sealRgb), Color.green(sealRgb), Color.blue(sealRgb))
            canvas.drawRect(sx, sy, sx + stampSize, sy + stampSize, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(if (isDark) 70 else 60, Color.red(sealRgb), Color.green(sealRgb), Color.blue(sealRgb))
            canvas.drawRect(sx + stampSize * 0.3f, sy + stampSize * 0.3f, sx + stampSize * 0.7f, sy + stampSize * 0.7f, paint)
        }

        private fun drawMountainLayer(
            canvas: Canvas,
            w: Float,
            h: Float,
            baseY: Float,
            amp: Float,
            phase: Float,
            alpha: Int,
            rgb: Int
        ) {
            ridgePath.reset()
            ridgePath.moveTo(0f, h)
            val steps = 28
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = t * w
                val wave = sin((t * PI * 2.1 + phase).toDouble()).toFloat() * amp +
                    sin((t * PI * 4.3 + phase * 1.7).toDouble()).toFloat() * (amp * 0.32f)
                ridgePath.lineTo(x, baseY - wave)
            }
            ridgePath.lineTo(w, h)
            ridgePath.close()
            paint.style = Paint.Style.FILL
            paint.color = Color.argb(alpha, Color.red(rgb), Color.green(rgb), Color.blue(rgb))
            canvas.drawPath(ridgePath, paint)
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /**
     * 像素冬日风背景装饰：整数格点像素积雪檐边、稀疏十字像素雪花与极淡冬杉山脊剪影。
     */
    private class PixelWinterBackdropDrawable(
        private val isDark: Boolean,
        private val density: Float,
        private val topInsetPx: Int
    ) : Drawable() {
        private val paint = Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width()
            val h = b.height()
            if (w <= 0 || h <= 0) return

            val px = (3f * density).toInt().coerceAtLeast(3)

            val snowColor = if (isDark) Color.argb(38, 224, 240, 255) else Color.argb(145, 255, 255, 255)
            val snowEdgeColor = if (isDark) Color.argb(22, 156, 197, 234) else Color.argb(65, 114, 146, 178)
            val pineColor = if (isDark) Color.argb(26, 112, 158, 196) else Color.argb(24, 48, 82, 114)
            val flakeColor = if (isDark) Color.argb(58, 222, 239, 255) else Color.argb(165, 255, 255, 255)

            // 1. 顶部像素积雪檐边（整数格子错落垂坠）
            val cols = (w / px) + 1
            for (c in 0 until cols) {
                val pattern = (c * 5 + 3) % 7
                val depthBlocks = when (pattern) {
                    0, 1 -> 2
                    2 -> 3
                    3, 4 -> 1
                    5 -> 2
                    else -> 1
                }
                val x = c * px
                val yTop = topInsetPx
                paint.color = snowColor
                canvas.drawRect(x.toFloat(), yTop.toFloat(), (x + px).toFloat(), (yTop + depthBlocks * px).toFloat(), paint)
                paint.color = snowEdgeColor
                canvas.drawRect(
                    x.toFloat(),
                    (yTop + depthBlocks * px).toFloat(),
                    (x + px).toFloat(),
                    (yTop + depthBlocks * px + (px / 2).coerceAtLeast(1)).toFloat(),
                    paint
                )
            }

            // 2. 顶部两侧与边缘稀疏像素十字雪花（克制点缀，避免杂乱）
            val flakes = arrayOf(
                floatArrayOf(0.08f, 0.08f, 1f),
                floatArrayOf(0.24f, 0.12f, 0f),
                floatArrayOf(0.42f, 0.06f, 0f),
                floatArrayOf(0.62f, 0.10f, 1f),
                floatArrayOf(0.79f, 0.07f, 0f),
                floatArrayOf(0.92f, 0.14f, 1f),
                floatArrayOf(0.05f, 0.86f, 1f),
                floatArrayOf(0.16f, 0.92f, 0f),
                floatArrayOf(0.85f, 0.88f, 0f),
                floatArrayOf(0.94f, 0.82f, 1f)
            )
            paint.color = flakeColor
            for (f in flakes) {
                val gx = ((f[0] * w).toInt() / px) * px
                val gy = ((f[1] * h).toInt() / px) * px
                if (f[2] > 0.5f) {
                    // 十字像素雪花
                    canvas.drawRect((gx).toFloat(), (gy - px).toFloat(), (gx + px).toFloat(), (gy + px * 2).toFloat(), paint)
                    canvas.drawRect((gx - px).toFloat(), (gy).toFloat(), (gx + px * 2).toFloat(), (gy + px).toFloat(), paint)
                } else {
                    // 单粒像素雪点
                    canvas.drawRect(gx.toFloat(), gy.toFloat(), (gx + px).toFloat(), (gy + px).toFloat(), paint)
                }
            }

            // 3. 底部像素阶梯雪地与小雪杉剪影
            paint.color = pineColor
            val floorY = h - px * 2
            canvas.drawRect(0f, floorY.toFloat(), w.toFloat(), h.toFloat(), paint)
            val treeXs = intArrayOf(
                ((w * 0.06f).toInt() / px) * px,
                ((w * 0.13f).toInt() / px) * px,
                ((w * 0.86f).toInt() / px) * px,
                ((w * 0.93f).toInt() / px) * px
            )
            treeXs.forEachIndexed { idx, tx ->
                val tall = if (idx % 2 == 0) 3 else 4
                for (row in 0 until tall) {
                    val half = row + 1
                    val ry = floorY - (tall - row) * px * 2
                    canvas.drawRect(
                        (tx - half * px).toFloat(),
                        ry.toFloat(),
                        (tx + (half + 1) * px).toFloat(),
                        (ry + px * 2).toFloat(),
                        paint
                    )
                }
            }
        }

        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    companion object {
        const val STYLE_MATTE = 0
        const val STYLE_INK = 1
        const val STYLE_PIXEL_WINTER = 2

        fun styleDisplayName(style: Int): String = when (style) {
            STYLE_INK -> "水墨风"
            STYLE_PIXEL_WINTER -> "像素冬日"
            else -> "极简哑光"
        }

        fun forMode(isDark: Boolean, style: Int = STYLE_MATTE): ConsoleThemePalette {
            return when (style) {
                STYLE_INK -> forInk(isDark)
                STYLE_PIXEL_WINTER -> forPixelWinter(isDark)
                else -> forMatte(isDark)
            }
        }

        private fun forMatte(isDark: Boolean): ConsoleThemePalette {
            return if (isDark) {
                ConsoleThemePalette(
                    style = STYLE_MATTE,
                    isDark = true,
                    surfaceBase = 0xFF111315.toInt(),
                    surfaceTile = 0xFF1B1E22.toInt(),
                    surfaceTileActive = 0xFF20262E.toInt(),
                    surfacePill = 0xFF181B1F.toInt(),
                    surfacePillActive = 0xFF212830.toInt(),
                    surfaceInput = 0xFF16191D.toInt(),
                    borderSubtle = 0xFF2A2F36.toInt(),
                    borderActive = 0xFF7E9BB0.toInt(),
                    divider = 0xFF252A31.toInt(),
                    textPrimary = 0xFFE5E9EF.toInt(),
                    textSecondary = 0xFF8D96A3.toInt(),
                    accent = 0xFF7E9BB0.toInt(),
                    statusOn = 0xFF58A67D.toInt(),
                    statusOff = 0xFF5E6672.toInt(),
                    btnPrimaryBg = 0xFF7E9BB0.toInt(),
                    btnPrimaryText = 0xFF0E1114.toInt(),
                    btnSecondaryBg = 0xFF1D2126.toInt(),
                    btnSecondaryText = 0xFFD8DEE6.toInt(),
                    danger = 0xFFD97272.toInt()
                )
            } else {
                ConsoleThemePalette(
                    style = STYLE_MATTE,
                    isDark = false,
                    surfaceBase = 0xFFF4F5F7.toInt(),
                    surfaceTile = 0xFFFFFFFF.toInt(),
                    surfaceTileActive = 0xFFF1F5F8.toInt(),
                    surfacePill = 0xFFFFFFFF.toInt(),
                    surfacePillActive = 0xFFEDF2F6.toInt(),
                    surfaceInput = 0xFFFFFFFF.toInt(),
                    borderSubtle = 0xFFE1E4E8.toInt(),
                    borderActive = 0xFF4A697D.toInt(),
                    divider = 0xFFE6E9ED.toInt(),
                    textPrimary = 0xFF181B20.toInt(),
                    textSecondary = 0xFF636C78.toInt(),
                    accent = 0xFF4A697D.toInt(),
                    statusOn = 0xFF3D8B62.toInt(),
                    statusOff = 0xFF9AA3AF.toInt(),
                    btnPrimaryBg = 0xFF232B33.toInt(),
                    btnPrimaryText = 0xFFFFFFFF.toInt(),
                    btnSecondaryBg = 0xFFFFFFFF.toInt(),
                    btnSecondaryText = 0xFF1E232A.toInt(),
                    danger = 0xFFC24D4D.toInt()
                )
            }
        }

        private fun forInk(isDark: Boolean): ConsoleThemePalette {
            return if (isDark) {
                // 砚夜墨 + 暗朱砂印泥点缀
                ConsoleThemePalette(
                    style = STYLE_INK,
                    isDark = true,
                    surfaceBase = 0xFF151413.toInt(),
                    surfaceTile = 0xE61E1C1A.toInt(),
                    surfaceTileActive = 0xF0282421.toInt(),
                    surfacePill = 0xE61B1917.toInt(),
                    surfacePillActive = 0xF02C2622.toInt(),
                    surfaceInput = 0xFF181614.toInt(),
                    borderSubtle = 0xFF38332D.toInt(),
                    borderActive = 0xFFB85A4E.toInt(),
                    divider = 0xFF2C2824.toInt(),
                    textPrimary = 0xFFE8E0D2.toInt(),
                    textSecondary = 0xFF9B9182.toInt(),
                    accent = 0xFFC46256.toInt(),
                    statusOn = 0xFF6E947B.toInt(),
                    statusOff = 0xFF625B52.toInt(),
                    btnPrimaryBg = 0xFFD9CFC0.toInt(),
                    btnPrimaryText = 0xFF1A1714.toInt(),
                    btnSecondaryBg = 0xFF24201C.toInt(),
                    btnSecondaryText = 0xFFE4DACB.toInt(),
                    danger = 0xFFC86458.toInt()
                )
            } else {
                // 生宣米白 + 松烟浓墨 + 朱砂微印
                ConsoleThemePalette(
                    style = STYLE_INK,
                    isDark = false,
                    surfaceBase = 0xFFF2ECE1.toInt(),
                    surfaceTile = 0xEBFAF6EE.toInt(),
                    surfaceTileActive = 0xF2EDE4D5.toInt(),
                    surfacePill = 0xEBFAF5EC.toInt(),
                    surfacePillActive = 0xF2E6DAC7.toInt(),
                    surfaceInput = 0xFFFCF9F3.toInt(),
                    borderSubtle = 0xFFCFC3B0.toInt(),
                    borderActive = 0xFF3D3730.toInt(),
                    divider = 0xFFD9CEBC.toInt(),
                    textPrimary = 0xFF1E1B18.toInt(),
                    textSecondary = 0xFF696054.toInt(),
                    accent = 0xFFA63D32.toInt(),
                    statusOn = 0xFF4E6E58.toInt(),
                    statusOff = 0xFFAAA091.toInt(),
                    btnPrimaryBg = 0xFF221E1A.toInt(),
                    btnPrimaryText = 0xFFF5EFE4.toInt(),
                    btnSecondaryBg = 0xFFEDE5D6.toInt(),
                    btnSecondaryText = 0xFF2A2520.toInt(),
                    danger = 0xFFA63D32.toInt()
                )
            }
        }

        private fun forPixelWinter(isDark: Boolean): ConsoleThemePalette {
            return if (isDark) {
                // 雪夜木屋：深靛夜空 + 霜蓝硬边 + 窗内炉火暖琥珀点缀
                ConsoleThemePalette(
                    style = STYLE_PIXEL_WINTER,
                    isDark = true,
                    surfaceBase = 0xFF111824.toInt(),
                    surfaceTile = 0xEB1B2638.toInt(),
                    surfaceTileActive = 0xF2243752.toInt(),
                    surfacePill = 0xEB172130.toInt(),
                    surfacePillActive = 0xF2273B57.toInt(),
                    surfaceInput = 0xFF131C2A.toInt(),
                    borderSubtle = 0xFF3E5875.toInt(),
                    borderActive = 0xFF9CC5EA.toInt(),
                    divider = 0xFF2F445E.toInt(),
                    textPrimary = 0xFFE8F1FA.toInt(),
                    textSecondary = 0xFF92ACC7.toInt(),
                    accent = 0xFFE59F67.toInt(),
                    statusOn = 0xFF66B891.toInt(),
                    statusOff = 0xFF566E87.toInt(),
                    btnPrimaryBg = 0xFF9CC5EA.toInt(),
                    btnPrimaryText = 0xFF101824.toInt(),
                    btnSecondaryBg = 0xFF203047.toInt(),
                    btnSecondaryText = 0xFFE0ECFA.toInt(),
                    danger = 0xFFD97272.toInt(),
                    pixelShadow = 0xFF090E17.toInt(),
                    pixelHighlight = 0x2EFFFFFF
                )
            } else {
                // 雪原晴昼：霜雪灰蓝 + 深松蓝像素硬边 + 冬莓暖红点缀
                ConsoleThemePalette(
                    style = STYLE_PIXEL_WINTER,
                    isDark = false,
                    surfaceBase = 0xFFDCE6F0.toInt(),
                    surfaceTile = 0xF2F2F7FC.toInt(),
                    surfaceTileActive = 0xF5D2E2F2.toInt(),
                    surfacePill = 0xF2EDF4FA.toInt(),
                    surfacePillActive = 0xF5CAE0F4.toInt(),
                    surfaceInput = 0xFFF8FBFE.toInt(),
                    borderSubtle = 0xFF718DA8.toInt(),
                    borderActive = 0xFF284B6E.toInt(),
                    divider = 0xFF97B0C7.toInt(),
                    textPrimary = 0xFF172638.toInt(),
                    textSecondary = 0xFF4B647D.toInt(),
                    accent = 0xFFC45E3E.toInt(),
                    statusOn = 0xFF3B7D65.toInt(),
                    statusOff = 0xFF8CA2B8.toInt(),
                    btnPrimaryBg = 0xFF284B6E.toInt(),
                    btnPrimaryText = 0xFFF5FAFE.toInt(),
                    btnSecondaryBg = 0xFFE8F1F9.toInt(),
                    btnSecondaryText = 0xFF1E3348.toInt(),
                    danger = 0xFFB84444.toInt(),
                    pixelShadow = 0xFF9EB5CC.toInt(),
                    pixelHighlight = 0xB8FFFFFF.toInt()
                )
            }
        }
    }
}
