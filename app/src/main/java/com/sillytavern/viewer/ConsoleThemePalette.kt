package com.sillytavern.viewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.util.Base64
import android.view.Gravity
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import kotlin.math.PI
import kotlin.math.sin

data class ConsoleBackdropConfig(
    val type: String = "auto",
    val gradientStart: Int? = null,
    val gradientEnd: Int? = null,
    val gradientAngle: String = "top_bottom",
    val patternColor: Int? = null,
    val patternOpacity: Float = 0.25f,
    val patternSpacingDp: Int = 18,
    val cornerText: String = "",
    val cornerTextColor: Int? = null,
    val cornerTextOpacity: Float = 0.35f,
    val bgImageBase64: String? = null,
    val bgImageOpacity: Float = 0.28f,
    val bgImageScale: String = "crop"
)

data class ConsolePresetStates(
    val applyOnSelect: Boolean = false,
    val keepScreenOn: Boolean? = null,
    val keepBgAlive: Boolean? = null,
    val bgReplyNotify: Boolean? = null,
    val backInPageNav: Boolean? = null,
    val perfMode: Boolean? = null,
    val powerSaver: Boolean? = null,
    val eyeCare: Boolean? = null,
    val eyeTone: Int? = null,
    val eyeIntensity: Int? = null,
    val pipKeepAlive: Boolean? = null,
    val modeFx: Boolean? = null,
    val reduceMotion: Boolean? = null
)

data class ConsoleLayoutConfig(
    val sheetRadiusDp: Float? = null,
    val cardRadiusDp: Float? = null,
    val pillRadiusDp: Float? = null,
    val inputRadiusDp: Float? = null,
    val badgeRadiusDp: Float? = null,
    val cardStrokeDp: Int? = null,
    val pillStrokeDp: Int? = null,
    val sheetStrokeDp: Int? = null,
    val tileGapDp: Int? = null,
    val sectionGapDp: Int? = null,
    val cardPaddingDp: Int? = null,
    val rootPaddingHorizontalDp: Int? = null,
    val rowMinHeightDp: Int? = null,
    val tileColumns: Int? = null,
    val cardShadowOffsetDp: Int? = null,
    val cardShadowColor: Int? = null,
    val cardHighlightColor: Int? = null,
    val cardHighlightHeightDp: Int? = null,
    val dividerThicknessPx: Int? = null,
    val fontFamily: String? = null,
    val customFontBase64: String? = null,
    val customFontName: String? = null,
    val presetStates: ConsolePresetStates? = null,
    val titleSizeSp: Float? = null,
    val tileTitleSizeSp: Float? = null,
    val rowTitleSizeSp: Float? = null,
    val summarySizeSp: Float? = null,
    val indicatorShape: String? = null,
    val order: List<String>? = null,
    val hiddenSections: Set<String>? = null,
    val showFooterHint: Boolean? = null,
    val showDividers: Boolean? = null,
    val showStatusDots: Boolean? = null,
    val showVersionBadge: Boolean? = null,
    val titleText: String? = null,
    val verBadgeText: String? = null
)

data class ImportedThemeVariant(
    val colors: JSONObject?,
    val backdrop: ConsoleBackdropConfig?
)

data class ModeEffectSpec(
    val enabled: Boolean = true,
    val template: String = "mech_red",
    val cardTitle: String = "",
    val cardSubOff: String = "",
    val cardSubOn: String = "",
    val cardStatusOn: String = "",
    val cardStatusOff: String = "",
    val heroTitle: String = "OVERDRIVE",
    val heroSubtitle: String = "MAX OUTPUT · 300%",
    val sysLine1: String = "▶ LIMITER RELEASE",
    val sysLabel: String = "OUTPUT",
    val sysPct: String = "300%",
    val sysLine3: String = "PERFORMANCE ··· ENGAGED",
    val primaryColor: Int = Color.argb(255, 255, 84, 112),
    val secondaryColor: Int = Color.argb(255, 239, 68, 68),
    val coreColor: Int = Color.argb(255, 255, 225, 230),
    val textColor: Int = Color.argb(255, 255, 255, 255),
    val scrimColor: Int = Color.argb(255, 45, 6, 12),
    val burstStyle: String = "mech",
    val ambientStyle: String = "scan",
    val exitStyle: String = "cutoff",
    val showSysReadout: Boolean = true,
    val showGrid: Boolean = true,
    val showSpeedLines: Boolean = true,
    val showParticles: Boolean = true,
    val showCornerHud: Boolean = true,
    val showScanlines: Boolean = true,
    val showGauge: Boolean = true,
    val glitchSlice: Boolean = true,
    val durationMs: Long = 2400L,
    val particleCount: Int = 14,
    val ambientOpacity: Float = 1.0f,
    val titleSizeSp: Float = 40f,
    val shakeStrength: Float = 1.0f,
    val targetFps: Int = 0, // 0 = 跟随屏幕最高刷新率 VSYNC (60/90/120Hz+)
    val speedScale: Float = 1.0f,
    val glowStrength: Float = 1.0f,
    val scanlineOpacity: Float = 1.0f,
    val scrimOpacity: Float = 1.0f,
    val ringCount: Int = 2,
    val particleSize: Float = 1.0f,
    val cornerSizeDp: Float = 15f,
    val letterSpacing: Float = 0.12f,
    val titleOffsetY: Float = 0f,
    val cardFillAlpha: Float = 0.18f,
    val cardStrokeAlpha: Float = 0.82f,
    val customHaptic: Boolean = true,
    val showGearAccent: Boolean = true,
    val gaugeBarCount: Int = 6,
    val bannerEnabled: Boolean = true
) {
    companion object {
        fun defaultPerf(): ModeEffectSpec = ModeEffectSpec()

        fun defaultEco(): ModeEffectSpec = ModeEffectSpec(
            enabled = true,
            template = "eco_emerald",
            heroTitle = "ECO MODE",
            heroSubtitle = "QUIET · SAVING",
            sysLine1 = "",
            sysLabel = "ECO",
            sysPct = "LOW",
            sysLine3 = "",
            primaryColor = Color.argb(255, 16, 185, 129),
            secondaryColor = Color.argb(255, 110, 231, 183),
            coreColor = Color.argb(255, 209, 250, 229),
            textColor = Color.argb(255, 220, 252, 231),
            scrimColor = Color.argb(255, 8, 42, 32),
            burstStyle = "ripple",
            ambientStyle = "mist",
            exitStyle = "fade",
            showSysReadout = false,
            showGrid = false,
            showSpeedLines = false,
            showParticles = true,
            showCornerHud = true,
            showScanlines = false,
            showGauge = true,
            glitchSlice = false,
            durationMs = 1900L,
            particleCount = 8,
            ambientOpacity = 0.9f,
            titleSizeSp = 26f,
            shakeStrength = 0f,
            targetFps = 30, // 仅省电模式默认降帧至 30fps，节省功耗
            speedScale = 0.85f,
            glowStrength = 0.8f,
            scanlineOpacity = 0.6f,
            scrimOpacity = 0.9f,
            ringCount = 2,
            particleSize = 1.0f,
            cornerSizeDp = 10f,
            letterSpacing = 0.26f,
            titleOffsetY = 0f,
            cardFillAlpha = 0.16f,
            cardStrokeAlpha = 0.74f,
            customHaptic = false,
            showGearAccent = true,
            gaugeBarCount = 3,
            bannerEnabled = false
        )
    }
}

data class EyeToneSpec(
    val label: String,
    val color: Int,
    val maxAlpha: Float
)

data class ConsoleEyeCareConfig(
    val defaultTone: Int? = null,
    val defaultIntensity: Int? = null,
    val amber: EyeToneSpec = EyeToneSpec("暖黄", Color.argb(255, 255, 208, 146), 0.34f),
    val paper: EyeToneSpec = EyeToneSpec("纸感", Color.argb(255, 238, 228, 204), 0.36f),
    val sage: EyeToneSpec = EyeToneSpec("柔绿", Color.argb(255, 198, 220, 196), 0.28f),
    val night: EyeToneSpec = EyeToneSpec("夜柔", Color.argb(255, 132, 92, 56), 0.46f),
    val custom: EyeToneSpec = EyeToneSpec("自定", Color.argb(255, 245, 217, 174), 0.35f)
) {
    fun specForTone(tone: Int): EyeToneSpec = when (tone) {
        ModeFxConstants.EYE_TONE_PAPER -> paper
        ModeFxConstants.EYE_TONE_SAGE -> sage
        ModeFxConstants.EYE_TONE_NIGHT -> night
        ModeFxConstants.EYE_TONE_CUSTOM -> custom
        else -> amber
    }

    companion object {
        fun defaults(): ConsoleEyeCareConfig = ConsoleEyeCareConfig()
    }
}

data class ConsoleEasterConfig(
    val enabled: Boolean = true,
    val mode: String = "random", // "fixed" | "random" | "sequence"
    val fixedIndex: Int = 0,
    val rotateOnOpen: Boolean = true,
    val rotateOnTap: Boolean = true,
    val rotateIntervalSec: Int = 0, // 0 = 关闭定时轮换，3..60 秒
    val position: String = "bottom", // "top" | "above_rows" | "bottom"
    val align: String = "center", // "left" | "center" | "right"
    val fontSizeSp: Float = 9.5f,
    val lineSpacing: Float = 0.96f,
    val letterSpacing: Float = 0f,
    val opacity: Float = 0.82f,
    val color: Int? = null,
    val fontFamily: String = "mono", // "mono" | "sans" | "serif"
    val paddingTopDp: Int = 10,
    val paddingBottomDp: Int = 4,
    val showDivider: Boolean = true,
    val wrapText: Boolean = false,
    val items: List<String>? = null
) {
    companion object {
        fun defaults(): ConsoleEasterConfig = ConsoleEasterConfig()
    }
}

data class ConsoleEffectsConfig(
    val perf: ModeEffectSpec = ModeEffectSpec.defaultPerf(),
    val eco: ModeEffectSpec = ModeEffectSpec.defaultEco()
)

data class ImportedConsoleTheme(
    val name: String,
    val baseStyle: Int?,
    val colors: JSONObject?,
    val layout: ConsoleLayoutConfig?,
    val backdrop: ConsoleBackdropConfig?,
    val darkVariant: ImportedThemeVariant? = null,
    val lightVariant: ImportedThemeVariant? = null,
    val effects: ConsoleEffectsConfig? = null,
    val eyeCare: ConsoleEyeCareConfig? = null,
    val easter: ConsoleEasterConfig? = null
) {
    fun colorsForMode(isDark: Boolean): JSONObject? {
        val variantColors = if (isDark) darkVariant?.colors else lightVariant?.colors
        if (variantColors == null) return colors
        if (colors == null) return variantColors
        val merged = JSONObject()
        val baseKeys = colors.keys()
        while (baseKeys.hasNext()) {
            val k = baseKeys.next()
            merged.put(k, colors.opt(k))
        }
        val varKeys = variantColors.keys()
        while (varKeys.hasNext()) {
            val k = varKeys.next()
            merged.put(k, variantColors.opt(k))
        }
        return merged
    }

    fun backdropForMode(isDark: Boolean): ConsoleBackdropConfig? {
        val variantBd = if (isDark) darkVariant?.backdrop else lightVariant?.backdrop
        return variantBd ?: backdrop
    }
}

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
    val pixelHighlight: Int = 0,
    val layoutConfig: ConsoleLayoutConfig? = null,
    val backdropConfig: ConsoleBackdropConfig? = null,
    val effectsConfig: ConsoleEffectsConfig? = null,
    val eyeCareConfig: ConsoleEyeCareConfig? = null,
    val easterConfig: ConsoleEasterConfig? = null,
    val customFontTypeface: Typeface? = null
) {
    val isInk: Boolean get() = style == STYLE_INK
    val isPixelWinter: Boolean get() = style == STYLE_PIXEL_WINTER

    fun fontFamilyTypeface(): Typeface {
        return resolveTypeface(layoutConfig?.fontFamily, customFontTypeface, isInk, isPixelWinter)
    }

    fun effectiveRadius(defaultRadiusPx: Float, kind: String, density: Float = 2f): Float {
        val overrideDp = when (kind) {
            "sheet" -> layoutConfig?.sheetRadiusDp
            "pill" -> layoutConfig?.pillRadiusDp
            "input" -> layoutConfig?.inputRadiusDp ?: layoutConfig?.pillRadiusDp
            "badge" -> layoutConfig?.badgeRadiusDp ?: layoutConfig?.pillRadiusDp
            else -> layoutConfig?.cardRadiusDp
        }
        if (overrideDp != null) {
            return overrideDp.coerceIn(0f, 36f) * density
        }
        return when (style) {
            STYLE_PIXEL_WINTER -> 0f
            STYLE_INK -> when (kind) {
                "sheet" -> (defaultRadiusPx * 0.45f).coerceAtMost(defaultRadiusPx)
                "pill", "input", "badge" -> (defaultRadiusPx * 0.22f).coerceAtMost(defaultRadiusPx)
                else -> (defaultRadiusPx * 0.28f).coerceAtMost(defaultRadiusPx)
            }
            else -> defaultRadiusPx
        }
    }

    fun roundedCard(
        fillColor: Int = surfaceTile,
        strokeColor: Int = borderSubtle,
        strokePx: Int = 1,
        radiusPx: Float,
        density: Float = 2f
    ): Drawable {
        val effRadius = effectiveRadius(radiusPx, "card", density)
        val effStroke = layoutConfig?.cardStrokeDp?.let { (it * density).toInt().coerceAtLeast(0) } ?: strokePx
        val customShadowDp = layoutConfig?.cardShadowOffsetDp
        val useOffsetShadow = when {
            customShadowDp != null -> customShadowDp > 0
            isPixelWinter && effRadius <= 0.5f -> true
            else -> false
        }
        if (useOffsetShadow) {
            val border = effStroke.coerceAtLeast(0)
            val shadowOffset = customShadowDp?.let { (it * density).toInt().coerceAtLeast(1) }
                ?: border.coerceAtLeast(2)
            val shadowCol = layoutConfig?.cardShadowColor
                ?: if (pixelShadow != 0) pixelShadow else if (isDark) 0xFF080A0E.toInt() else 0x55000000
            val hlCol = layoutConfig?.cardHighlightColor ?: pixelHighlight
            val hlHeight = layoutConfig?.cardHighlightHeightDp?.let { (it * density).toInt() }
                ?: if (hlCol != 0 && border > 0) (border / 2).coerceAtLeast(1) else 0

            val shadowLayer = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = effRadius
                setColor(shadowCol)
            }
            val faceLayer = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = effRadius
                setColor(fillColor)
                if (border > 0) setStroke(border, strokeColor)
            }
            return if (hlCol != 0 && hlHeight > 0 && effRadius <= 1f) {
                val highlightLayer = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(hlCol)
                }
                LayerDrawable(arrayOf(shadowLayer, faceLayer, highlightLayer)).apply {
                    setLayerInset(0, shadowOffset, shadowOffset, 0, 0)
                    setLayerInset(1, 0, 0, shadowOffset, shadowOffset)
                    setLayerGravity(2, Gravity.TOP or Gravity.FILL_HORIZONTAL)
                    setLayerInset(2, border, border, shadowOffset + border, 0)
                    setLayerHeight(2, hlHeight)
                }
            } else {
                LayerDrawable(arrayOf(shadowLayer, faceLayer)).apply {
                    setLayerInset(0, shadowOffset, shadowOffset, 0, 0)
                    setLayerInset(1, 0, 0, shadowOffset, shadowOffset)
                }
            }
        }
        val adjStroke = if (isInk && layoutConfig?.cardStrokeDp == null) effStroke.coerceAtLeast(1) else effStroke
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            if (adjStroke > 0) {
                setStroke(adjStroke, strokeColor)
            }
            cornerRadius = effRadius
        }
    }

    fun pillCard(
        fillColor: Int,
        strokeColor: Int,
        strokePx: Int,
        radiusPx: Float,
        density: Float = 2f,
        kind: String = "pill"
    ): Drawable {
        val effRadius = effectiveRadius(radiusPx, kind, density)
        val effStroke = layoutConfig?.pillStrokeDp?.let { (it * density).toInt().coerceAtLeast(0) } ?: strokePx
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            if (effStroke > 0) {
                setStroke(effStroke, strokeColor)
            }
            cornerRadius = effRadius
        }
    }

    fun indicatorDot(color: Int): Drawable {
        val overrideShape = layoutConfig?.indicatorShape?.lowercase()
        val effectiveShape = when (overrideShape) {
            "square", "rounded_square", "circle", "diamond", "bar" -> overrideShape
            else -> when (style) {
                STYLE_PIXEL_WINTER -> "square"
                STYLE_INK -> "rounded_square"
                else -> "circle"
            }
        }
        return when (effectiveShape) {
            "diamond" -> DiamondDrawable(color)
            "bar" -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 99f
                setColor(color)
            }
            "square" -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 0f
                setColor(color)
            }
            "rounded_square" -> GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 2f
                setColor(color)
            }
            else -> GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
            }
        }
    }

    fun badgeDrawable(fillColor: Int, strokeColor: Int, strokePx: Int, radiusPx: Float, density: Float = 2f): Drawable {
        if (layoutConfig?.badgeRadiusDp != null) {
            return pillCard(
                fillColor = fillColor,
                strokeColor = if (isInk || isPixelWinter) accent else strokeColor,
                strokePx = strokePx,
                radiusPx = radiusPx,
                density = density,
                kind = "badge"
            )
        }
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
                radiusPx = radiusPx,
                density = density
            )
        }
    }

    fun topSheetBackground(topRadiusPx: Float, strokePx: Int, density: Float = 2f): Drawable {
        val effRadius = effectiveRadius(topRadiusPx, "sheet", density)
        val effStroke = layoutConfig?.sheetStrokeDp?.let { (it * density).toInt().coerceAtLeast(0) }
            ?: layoutConfig?.cardStrokeDp?.let { (it * density).toInt().coerceAtLeast(0) }
            ?: strokePx
        val radii = floatArrayOf(
            effRadius, effRadius,
            effRadius, effRadius,
            0f, 0f,
            0f, 0f
        )
        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(surfaceBase)
            if (effStroke > 0) {
                setStroke(effStroke, if (isPixelWinter) borderActive else borderSubtle)
            }
            cornerRadii = radii
        }

        val bd = backdropConfig
        val resolvedType = when (bd?.type?.lowercase()) {
            null, "", "auto" -> when (style) {
                STYLE_INK -> "ink"
                STYLE_PIXEL_WINTER -> "pixel_winter"
                else -> "none"
            }
            else -> bd.type.lowercase()
        }

        val layers = mutableListOf<Drawable>(base)
        if (bd?.gradientStart != null && bd.gradientEnd != null && resolvedType == "gradient") {
            layers.add(GradientBackdropDrawable(bd.gradientStart, bd.gradientEnd, bd.gradientAngle, effRadius))
        }
        val decodedBg = bd?.bgImageBase64?.let { decodeBase64BitmapSafe(it) }
        if (decodedBg != null) {
            layers.add(
                ImageBackdropDrawable(
                    bitmap = decodedBg,
                    opacity = bd.bgImageOpacity.coerceIn(0f, 1f),
                    scaleMode = bd.bgImageScale,
                    topRadiusPx = effRadius
                )
            )
        }
        when (resolvedType) {
            "ink" -> layers.add(InkWashBackdropDrawable(isDark, density, bd?.patternColor))
            "pixel_winter" -> layers.add(PixelWinterBackdropDrawable(isDark, density, effStroke.coerceAtLeast(1)))
            "dots", "grid", "scanlines" -> layers.add(
                PatternBackdropDrawable(
                    kind = resolvedType,
                    color = bd?.patternColor ?: borderSubtle,
                    opacity = (bd?.patternOpacity ?: 0.25f).coerceIn(0.02f, 1f),
                    spacingPx = ((bd?.patternSpacingDp ?: 18).coerceIn(6, 64) * density).toInt().coerceAtLeast(6),
                    density = density,
                    topRadiusPx = effRadius
                )
            )
        }
        if (bd != null && bd.cornerText.isNotBlank()) {
            layers.add(
                CornerTextBackdropDrawable(
                    text = bd.cornerText.take(8),
                    color = bd.cornerTextColor ?: accent,
                    opacity = bd.cornerTextOpacity.coerceIn(0.05f, 1f),
                    typeface = fontFamilyTypeface(),
                    density = density
                )
            )
        }
        if (effStroke > 0 && layers.size > 1) {
            layers.add(GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                setColor(Color.TRANSPARENT)
                setStroke(effStroke, if (isPixelWinter) borderActive else borderSubtle)
                cornerRadii = radii
            })
        }
        return if (layers.size == 1) base else LayerDrawable(layers.toTypedArray())
    }

    private class DiamondDrawable(private val color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        private val path = Path()
        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            path.reset()
            path.moveTo(cx, b.top.toFloat())
            path.lineTo(b.right.toFloat(), cy)
            path.lineTo(cx, b.bottom.toFloat())
            path.lineTo(b.left.toFloat(), cy)
            path.close()
            paint.color = color
            canvas.drawPath(path, paint)
        }
        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class GradientBackdropDrawable(
        private val startColor: Int,
        private val endColor: Int,
        private val angle: String,
        private val topRadiusPx: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val clipPath = Path()
        private val rectF = RectF()
        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            val (x0, y0, x1, y1) = when (angle.lowercase()) {
                "left_right" -> floatArrayOf(0f, 0f, w, 0f)
                "tl_br" -> floatArrayOf(0f, 0f, w, h)
                "tr_bl" -> floatArrayOf(w, 0f, 0f, h)
                else -> floatArrayOf(0f, 0f, 0f, h)
            }
            paint.shader = LinearGradient(x0, y0, x1, y1, startColor, endColor, Shader.TileMode.CLAMP)
            rectF.set(b)
            clipPath.reset()
            clipPath.addRoundRect(
                rectF,
                floatArrayOf(topRadiusPx, topRadiusPx, topRadiusPx, topRadiusPx, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawRect(rectF, paint)
            canvas.restore()
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class PatternBackdropDrawable(
        private val kind: String,
        private val color: Int,
        private val opacity: Float,
        private val spacingPx: Int,
        private val density: Float,
        private val topRadiusPx: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val clipPath = Path()
        private val rectF = RectF()
        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val alpha = (opacity * 255f).toInt().coerceIn(4, 255)
            paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            rectF.set(b)
            clipPath.reset()
            clipPath.addRoundRect(
                rectF,
                floatArrayOf(topRadiusPx, topRadiusPx, topRadiusPx, topRadiusPx, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
            canvas.save()
            canvas.clipPath(clipPath)
            when (kind) {
                "dots" -> {
                    paint.style = Paint.Style.FILL
                    val r = (1.1f * density).coerceAtLeast(1.2f)
                    var y = spacingPx / 2
                    while (y < b.height()) {
                        var x = spacingPx / 2
                        while (x < b.width()) {
                            canvas.drawCircle(x.toFloat(), y.toFloat(), r, paint)
                            x += spacingPx
                        }
                        y += spacingPx
                    }
                }
                "grid" -> {
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = (0.8f * density).coerceAtLeast(1f)
                    var x = 0
                    while (x < b.width()) {
                        canvas.drawLine(x.toFloat(), 0f, x.toFloat(), b.height().toFloat(), paint)
                        x += spacingPx
                    }
                    var y = 0
                    while (y < b.height()) {
                        canvas.drawLine(0f, y.toFloat(), b.width().toFloat(), y.toFloat(), paint)
                        y += spacingPx
                    }
                }
                "scanlines" -> {
                    paint.style = Paint.Style.FILL
                    val lineH = (1.2f * density).coerceAtLeast(1f)
                    val step = (spacingPx / 3).coerceAtLeast(4)
                    var y = 0
                    while (y < b.height()) {
                        canvas.drawRect(0f, y.toFloat(), b.width().toFloat(), y + lineH, paint)
                        y += step
                    }
                }
            }
            canvas.restore()
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class ImageBackdropDrawable(
        private val bitmap: Bitmap,
        private val opacity: Float,
        private val scaleMode: String,
        private val topRadiusPx: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private val clipPath = Path()
        private val rectF = RectF()
        private val dstRect = Rect()
        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty || bitmap.isRecycled) return
            val bw = bitmap.width.toFloat()
            val bh = bitmap.height.toFloat()
            val vw = b.width().toFloat()
            val vh = b.height().toFloat()
            if (bw <= 0f || bh <= 0f) return
            val scale = if (scaleMode.equals("fit", ignoreCase = true)) {
                minOf(vw / bw, vh / bh)
            } else {
                maxOf(vw / bw, vh / bh)
            }
            val dw = (bw * scale).toInt()
            val dh = (bh * scale).toInt()
            val left = b.left + (b.width() - dw) / 2
            val top = b.top + (b.height() - dh) / 2
            dstRect.set(left, top, left + dw, top + dh)
            paint.alpha = (opacity * 255f).toInt().coerceIn(0, 255)
            rectF.set(b)
            clipPath.reset()
            clipPath.addRoundRect(
                rectF,
                floatArrayOf(topRadiusPx, topRadiusPx, topRadiusPx, topRadiusPx, 0f, 0f, 0f, 0f),
                Path.Direction.CW
            )
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bitmap, null, dstRect, paint)
            canvas.restore()
        }
        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class CornerTextBackdropDrawable(
        private val text: String,
        private val color: Int,
        private val opacity: Float,
        private val typeface: Typeface,
        private val density: Float
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.RIGHT
        }
        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return
            val alpha = (opacity * 255f).toInt().coerceIn(8, 255)
            paint.color = Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
            paint.typeface = Typeface.create(typeface, Typeface.BOLD)
            paint.textSize = 26f * density
            canvas.drawText(text, b.right - 14f * density, b.bottom - 14f * density, paint)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(colorFilter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class InkWashBackdropDrawable(
        private val isDark: Boolean,
        private val density: Float,
        private val customInkColor: Int? = null
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ridgePath = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return

            val inkRgb = customInkColor ?: if (isDark) Color.rgb(214, 204, 186) else Color.rgb(42, 37, 32)
            val sealRgb = if (isDark) Color.rgb(196, 98, 86) else Color.rgb(166, 61, 50)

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

            paint.style = Paint.Style.FILL
            paint.color = Color.argb(if (isDark) 12 else 10, Color.red(inkRgb), Color.green(inkRgb), Color.blue(inkRgb))
            canvas.drawCircle(w * 0.90f, h * 0.08f, w * 0.24f, paint)
            paint.color = Color.argb(if (isDark) 9 else 8, Color.red(inkRgb), Color.green(inkRgb), Color.blue(inkRgb))
            canvas.drawCircle(w * 0.78f, h * 0.04f, w * 0.16f, paint)

            drawMountainLayer(canvas, w, h, h * 0.84f, h * 0.055f, 0.4f, if (isDark) 16 else 14, inkRgb)
            drawMountainLayer(canvas, w, h, h * 0.91f, h * 0.038f, 2.1f, if (isDark) 24 else 20, inkRgb)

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
                    canvas.drawRect(gx.toFloat(), (gy - px).toFloat(), (gx + px).toFloat(), (gy + px * 2).toFloat(), paint)
                    canvas.drawRect((gx - px).toFloat(), gy.toFloat(), (gx + px * 2).toFloat(), (gy + px).toFloat(), paint)
                } else {
                    canvas.drawRect(gx.toFloat(), gy.toFloat(), (gx + px).toFloat(), (gy + px).toFloat(), paint)
                }
            }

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

        private var cachedBgBase64Key: String? = null
        private var cachedBgBitmap: Bitmap? = null

        private fun decodeBase64BitmapSafe(raw: String): Bitmap? {
            if (raw.isBlank()) return null
            val stripped = raw.substringAfter("base64,", raw).trim()
            if (stripped.length > 480_000) return null
            if (stripped == cachedBgBase64Key && cachedBgBitmap?.isRecycled == false) {
                return cachedBgBitmap
            }
            return try {
                val bytes = Base64.decode(stripped, Base64.DEFAULT)
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, boundsOpts)
                var sample = 1
                while (boundsOpts.outWidth / sample > 1280 || boundsOpts.outHeight / sample > 1280) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                cachedBgBase64Key = stripped
                cachedBgBitmap = bmp
                bmp
            } catch (_: Exception) {
                null
            }
        }

        fun styleDisplayName(style: Int): String = when (style) {
            STYLE_INK -> "外观2"
            STYLE_PIXEL_WINTER -> "外观3"
            else -> "外观1"
        }

        fun parseHexColor(raw: String?): Int? {
            if (raw.isNullOrBlank()) return null
            val cleaned = raw.trim().removePrefix("#")
            val expanded = when (cleaned.length) {
                3 -> buildString {
                    append("FF")
                    for (ch in cleaned) { append(ch); append(ch) }
                }
                6 -> "FF$cleaned"
                8 -> cleaned
                else -> return null
            }
            return try {
                expanded.toLong(16).toInt()
            } catch (_: Exception) {
                null
            }
        }

        fun formatHexColor(color: Int, includeAlpha: Boolean = false): String {
            val a = Color.alpha(color)
            return if (includeAlpha || a != 0xFF) {
                String.format("#%08X", color)
            } else {
                String.format("#%06X", color and 0x00FFFFFF)
            }
        }

        fun applyColorOverrides(base: ConsoleThemePalette, colorsObj: JSONObject?): ConsoleThemePalette {
            if (colorsObj == null || colorsObj.length() == 0) return base
            fun pick(key: String, fallback: Int): Int {
                return if (colorsObj.has(key)) {
                    parseHexColor(colorsObj.optString(key, "")) ?: fallback
                } else {
                    fallback
                }
            }
            val newAccent = pick("accent", base.accent)
            val accentChanged = colorsObj.has("accent") && newAccent != base.accent
            val newBorderActive = if (colorsObj.has("borderActive")) {
                pick("borderActive", base.borderActive)
            } else if (accentChanged) {
                newAccent
            } else {
                base.borderActive
            }
            val newBtnPrimaryBg = if (colorsObj.has("btnPrimaryBg")) {
                pick("btnPrimaryBg", base.btnPrimaryBg)
            } else if (accentChanged) {
                newAccent
            } else {
                base.btnPrimaryBg
            }
            return base.copy(
                surfaceBase = pick("surfaceBase", base.surfaceBase),
                surfaceTile = pick("surfaceTile", base.surfaceTile),
                surfaceTileActive = pick("surfaceTileActive", base.surfaceTileActive),
                surfacePill = pick("surfacePill", base.surfacePill),
                surfacePillActive = pick("surfacePillActive", base.surfacePillActive),
                surfaceInput = pick("surfaceInput", base.surfaceInput),
                borderSubtle = pick("borderSubtle", base.borderSubtle),
                borderActive = newBorderActive,
                divider = pick("divider", base.divider),
                textPrimary = pick("textPrimary", base.textPrimary),
                textSecondary = pick("textSecondary", base.textSecondary),
                accent = newAccent,
                statusOn = pick("statusOn", base.statusOn),
                statusOff = pick("statusOff", base.statusOff),
                btnPrimaryBg = newBtnPrimaryBg,
                btnPrimaryText = pick("btnPrimaryText", base.btnPrimaryText),
                btnSecondaryBg = pick("btnSecondaryBg", base.btnSecondaryBg),
                btnSecondaryText = pick("btnSecondaryText", base.btnSecondaryText),
                danger = pick("danger", base.danger),
                pixelShadow = pick("pixelShadow", base.pixelShadow),
                pixelHighlight = pick("pixelHighlight", base.pixelHighlight)
            )
        }

        fun parseImportedThemeJson(jsonStr: String): ImportedConsoleTheme? {
            if (jsonStr.isBlank()) return null
            val root = try {
                JSONObject(jsonStr.trim())
            } catch (_: Exception) {
                return null
            }
            val rawName = root.optString("name", "").trim().take(24)
            val displayName = rawName.ifEmpty { "JSON" }
            val baseStyle = if (root.has("baseStyle") && !root.isNull("baseStyle")) {
                root.optInt("baseStyle", STYLE_MATTE).coerceIn(STYLE_MATTE, STYLE_PIXEL_WINTER)
            } else {
                null
            }
            val colorsObj = root.optJSONObject("colors") ?: run {
                val flat = JSONObject()
                val keys = arrayOf(
                    "surfaceBase", "surfaceTile", "surfaceTileActive",
                    "surfacePill", "surfacePillActive", "surfaceInput",
                    "borderSubtle", "borderActive", "divider",
                    "textPrimary", "textSecondary", "accent",
                    "statusOn", "statusOff",
                    "btnPrimaryBg", "btnPrimaryText",
                    "btnSecondaryBg", "btnSecondaryText",
                    "danger", "pixelShadow", "pixelHighlight"
                )
                for (k in keys) {
                    if (root.has(k) && parseHexColor(root.optString(k, "")) != null) {
                        flat.put(k, root.optString(k))
                    }
                }
                if (flat.length() > 0) flat else null
            }

            val layoutConfig = root.optJSONObject("layout")?.let { lo ->
                fun optFloat(k: String, minV: Float, maxV: Float): Float? {
                    if (!lo.has(k) || lo.isNull(k)) return null
                    val d = lo.optDouble(k, Double.NaN)
                    return if (d.isNaN()) null else d.toFloat().coerceIn(minV, maxV)
                }
                fun optIntClamped(k: String, minV: Int, maxV: Int): Int? {
                    if (!lo.has(k) || lo.isNull(k)) return null
                    val v = lo.optInt(k, Int.MIN_VALUE)
                    return if (v == Int.MIN_VALUE) null else v.coerceIn(minV, maxV)
                }
                fun optBool(k: String): Boolean? {
                    return if (lo.has(k) && !lo.isNull(k)) lo.optBoolean(k) else null
                }
                fun optColor(k: String): Int? {
                    return if (lo.has(k) && !lo.isNull(k)) parseHexColor(lo.optString(k, "")) else null
                }
                val allowedFonts = setOf(
                    "sans", "sans_serif", "sans-serif", "serif", "mono", "monospace",
                    "rounded", "casual", "cursive", "condensed", "thin", "light",
                    "medium", "black", "smallcaps", "kai", "custom"
                )
                val fontStr = lo.optString("fontFamily", "").trim().lowercase().takeIf {
                    it in allowedFonts
                }
                val customFontBase64 = lo.optString("customFontBase64", "").trim().takeIf {
                    it.isNotEmpty() && it.length <= 4 * 1024 * 1024
                }
                val customFontName = lo.optString("customFontName", "").trim().take(40).takeIf { it.isNotEmpty() }
                val presetStates = lo.optJSONObject("presetStates")?.let { ps ->
                    fun optPsBool(k: String): Boolean? = if (ps.has(k) && !ps.isNull(k)) ps.optBoolean(k) else null
                    fun optPsInt(k: String, loV: Int, hiV: Int): Int? =
                        if (ps.has(k) && !ps.isNull(k)) ps.optInt(k, loV).coerceIn(loV, hiV) else null
                    ConsolePresetStates(
                        applyOnSelect = ps.optBoolean("applyOnSelect", false),
                        keepScreenOn = optPsBool("keepScreenOn"),
                        keepBgAlive = optPsBool("keepBgAlive"),
                        bgReplyNotify = optPsBool("bgReplyNotify"),
                        backInPageNav = optPsBool("backInPageNav"),
                        perfMode = optPsBool("perfMode"),
                        powerSaver = optPsBool("powerSaver"),
                        eyeCare = optPsBool("eyeCare"),
                        eyeTone = optPsInt("eyeTone", 0, 4),
                        eyeIntensity = optPsInt("eyeIntensity", 0, 100),
                        pipKeepAlive = optPsBool("pipKeepAlive"),
                        modeFx = optPsBool("modeFx"),
                        reduceMotion = optPsBool("reduceMotion")
                    )
                }
                val indStr = lo.optString("indicatorShape", "").trim().lowercase().takeIf {
                    it in setOf("circle", "square", "rounded_square", "diamond", "bar")
                }
                val allowedOrder = setOf("bookmarks", "tiles", "perf", "power", "eye", "pip", "rows", "easter")
                val orderList = lo.optJSONArray("order")?.let { arr ->
                    val list = mutableListOf<String>()
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim().lowercase()
                        if (item in allowedOrder && item !in list) list.add(item)
                    }
                    list.takeIf { it.isNotEmpty() }
                }
                val allowedHidden = setOf(
                    "topbar", "header_badge", "header_gauge", "header_refresh", "header_theme", "header_close",
                    "bookmarks", "bookmark_pills", "site_url", "account_btn",
                    "tiles", "tile_screen", "tile_bg", "tile_notify", "tile_back",
                    "perf", "power", "eye", "eye_adjust", "pip",
                    "rows", "row_notify", "row_display", "row_trigger", "row_appearance",
                    "row_mode_fx", "row_reduce_motion", "row_update",
                    "footer", "easter"
                )
                val hiddenSet = lo.optJSONArray("hiddenSections")?.let { arr ->
                    val set = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i, "").trim().lowercase()
                        if (item in allowedHidden) set.add(item)
                    }
                    set.takeIf { it.isNotEmpty() }
                }
                val tileCols = optIntClamped("tileColumns", 1, 2)
                val titleText = lo.optString("titleText", "").trim().take(12).takeIf { it.isNotEmpty() }
                val verBadgeText = lo.optString("verBadgeText", "").trim().take(10).takeIf { it.isNotEmpty() }

                ConsoleLayoutConfig(
                    sheetRadiusDp = optFloat("sheetRadiusDp", 0f, 36f),
                    cardRadiusDp = optFloat("cardRadiusDp", 0f, 28f),
                    pillRadiusDp = optFloat("pillRadiusDp", 0f, 28f),
                    inputRadiusDp = optFloat("inputRadiusDp", 0f, 24f),
                    badgeRadiusDp = optFloat("badgeRadiusDp", 0f, 18f),
                    cardStrokeDp = optIntClamped("cardStrokeDp", 0, 4),
                    pillStrokeDp = optIntClamped("pillStrokeDp", 0, 4),
                    sheetStrokeDp = optIntClamped("sheetStrokeDp", 0, 4),
                    tileGapDp = optIntClamped("tileGapDp", 0, 24),
                    sectionGapDp = optIntClamped("sectionGapDp", 0, 28),
                    cardPaddingDp = optIntClamped("cardPaddingDp", 6, 24),
                    rootPaddingHorizontalDp = optIntClamped("rootPaddingHorizontalDp", 8, 28),
                    rowMinHeightDp = optIntClamped("rowMinHeightDp", 36, 72),
                    tileColumns = tileCols,
                    cardShadowOffsetDp = optIntClamped("cardShadowOffsetDp", 0, 8),
                    cardShadowColor = optColor("cardShadowColor"),
                    cardHighlightColor = optColor("cardHighlightColor"),
                    cardHighlightHeightDp = optIntClamped("cardHighlightHeightDp", 0, 4),
                    dividerThicknessPx = optIntClamped("dividerThicknessPx", 0, 6),
                    fontFamily = fontStr,
                    customFontBase64 = customFontBase64,
                    customFontName = customFontName,
                    presetStates = presetStates,
                    titleSizeSp = optFloat("titleSizeSp", 14f, 24f),
                    tileTitleSizeSp = optFloat("tileTitleSizeSp", 11f, 18f),
                    rowTitleSizeSp = optFloat("rowTitleSizeSp", 11f, 18f),
                    summarySizeSp = optFloat("summarySizeSp", 9f, 15f),
                    indicatorShape = indStr,
                    order = orderList,
                    hiddenSections = hiddenSet,
                    showFooterHint = optBool("showFooterHint"),
                    showDividers = optBool("showDividers"),
                    showStatusDots = optBool("showStatusDots"),
                    showVersionBadge = optBool("showVersionBadge"),
                    titleText = titleText,
                    verBadgeText = verBadgeText
                )
            }

            fun parseBackdropObject(bd: JSONObject?): ConsoleBackdropConfig? {
                if (bd == null) return null
                val rawType = bd.optString("type", "auto").trim().lowercase()
                val validType = if (rawType in setOf("auto", "none", "ink", "pixel_winter", "dots", "grid", "scanlines", "gradient")) {
                    rawType
                } else {
                    "auto"
                }
                val rawAngle = bd.optString("gradientAngle", "top_bottom").trim().lowercase()
                val validAngle = if (rawAngle in setOf("top_bottom", "left_right", "tl_br", "tr_bl")) {
                    rawAngle
                } else {
                    "top_bottom"
                }
                val rawScale = bd.optString("bgImageScale", "crop").trim().lowercase()
                val validScale = if (rawScale == "fit") "fit" else "crop"
                return ConsoleBackdropConfig(
                    type = validType,
                    gradientStart = parseHexColor(bd.optString("gradientStart", "")),
                    gradientEnd = parseHexColor(bd.optString("gradientEnd", "")),
                    gradientAngle = validAngle,
                    patternColor = parseHexColor(bd.optString("patternColor", "")),
                    patternOpacity = bd.optDouble("patternOpacity", 0.25).toFloat().coerceIn(0.02f, 1f),
                    patternSpacingDp = bd.optInt("patternSpacingDp", 18).coerceIn(6, 64),
                    cornerText = bd.optString("cornerText", "").trim().take(8),
                    cornerTextColor = parseHexColor(bd.optString("cornerTextColor", "")),
                    cornerTextOpacity = bd.optDouble("cornerTextOpacity", 0.35).toFloat().coerceIn(0.05f, 1f),
                    bgImageBase64 = bd.optString("bgImageBase64", "").trim().takeIf { it.isNotEmpty() && it.length <= 480_000 },
                    bgImageOpacity = bd.optDouble("bgImageOpacity", 0.28).toFloat().coerceIn(0f, 1f),
                    bgImageScale = validScale
                )
            }

            fun parseVariantObject(vo: JSONObject?): ImportedThemeVariant? {
                if (vo == null) return null
                val vc = vo.optJSONObject("colors")
                val vb = parseBackdropObject(vo.optJSONObject("backdrop"))
                return if (vc != null || vb != null) ImportedThemeVariant(vc, vb) else null
            }

            val backdropConfig = parseBackdropObject(root.optJSONObject("backdrop"))
            val darkVariant = parseVariantObject(root.optJSONObject("dark"))
            val lightVariant = parseVariantObject(root.optJSONObject("light"))

            fun parseEffectSpec(eo: JSONObject?, fallback: ModeEffectSpec): ModeEffectSpec {
                if (eo == null) return fallback
                fun optText(k: String, maxLen: Int, fb: String): String {
                    return if (eo.has(k) && !eo.isNull(k)) {
                        eo.optString(k, fb).trim().take(maxLen)
                    } else fb
                }
                fun optColor(k: String, fb: Int): Int {
                    return if (eo.has(k) && !eo.isNull(k)) {
                        parseHexColor(eo.optString(k, "")) ?: fb
                    } else fb
                }
                fun optBool(k: String, fb: Boolean): Boolean {
                    return if (eo.has(k) && !eo.isNull(k)) eo.optBoolean(k, fb) else fb
                }
                val rawBurst = eo.optString("burstStyle", fallback.burstStyle).trim().lowercase()
                val validBurst = if (rawBurst in setOf("mech", "ripple", "slash", "aurora", "pixel", "ink", "minimal", "none")) {
                    rawBurst
                } else fallback.burstStyle
                val rawAmbient = eo.optString("ambientStyle", fallback.ambientStyle).trim().lowercase()
                val validAmbient = if (rawAmbient in setOf("scan", "mist", "snow", "rain", "petals", "pulse_border", "none")) {
                    rawAmbient
                } else fallback.ambientStyle
                val rawExit = eo.optString("exitStyle", fallback.exitStyle).trim().lowercase()
                val validExit = if (rawExit in setOf("cutoff", "fade", "shrink", "zoom")) {
                    rawExit
                } else fallback.exitStyle
                val dur = eo.optLong("durationMs", fallback.durationMs).coerceIn(600L, 4500L)
                val pCount = eo.optInt("particleCount", fallback.particleCount).coerceIn(0, 28)
                val ambOp = eo.optDouble("ambientOpacity", fallback.ambientOpacity.toDouble()).toFloat().coerceIn(0.1f, 1.5f)
                val tSize = eo.optDouble("titleSizeSp", fallback.titleSizeSp.toDouble()).toFloat().coerceIn(16f, 48f)
                val shake = eo.optDouble("shakeStrength", fallback.shakeStrength.toDouble()).toFloat().coerceIn(0f, 1.5f)
                val fpsRaw = eo.optInt("targetFps", fallback.targetFps)
                val fps = if (fpsRaw <= 0) 0 else fpsRaw.coerceIn(10, 120)
                val spd = eo.optDouble("speedScale", fallback.speedScale.toDouble()).toFloat().coerceIn(0.3f, 3.0f)
                val glow = eo.optDouble("glowStrength", fallback.glowStrength.toDouble()).toFloat().coerceIn(0f, 2.0f)
                val scanOp = eo.optDouble("scanlineOpacity", fallback.scanlineOpacity.toDouble()).toFloat().coerceIn(0f, 2.5f)
                val scrOp = eo.optDouble("scrimOpacity", fallback.scrimOpacity.toDouble()).toFloat().coerceIn(0f, 1.5f)
                val rCnt = eo.optInt("ringCount", fallback.ringCount).coerceIn(0, 4)
                val pSz = eo.optDouble("particleSize", fallback.particleSize.toDouble()).toFloat().coerceIn(0.4f, 2.5f)
                val cSz = eo.optDouble("cornerSizeDp", fallback.cornerSizeDp.toDouble()).toFloat().coerceIn(6f, 32f)
                val lSp = eo.optDouble("letterSpacing", fallback.letterSpacing.toDouble()).toFloat().coerceIn(0f, 0.6f)
                val offY = eo.optDouble("titleOffsetY", fallback.titleOffsetY.toDouble()).toFloat().coerceIn(-0.30f, 0.30f)
                val cfA = eo.optDouble("cardFillAlpha", fallback.cardFillAlpha.toDouble()).toFloat().coerceIn(0f, 0.6f)
                val csA = eo.optDouble("cardStrokeAlpha", fallback.cardStrokeAlpha.toDouble()).toFloat().coerceIn(0f, 1.0f)
                val gCnt = eo.optInt("gaugeBarCount", fallback.gaugeBarCount).coerceIn(3, 10)
                return ModeEffectSpec(
                    enabled = optBool("enabled", fallback.enabled),
                    template = optText("template", 32, fallback.template),
                    cardTitle = optText("cardTitle", 16, fallback.cardTitle),
                    cardSubOff = optText("cardSubOff", 32, fallback.cardSubOff),
                    cardSubOn = optText("cardSubOn", 32, fallback.cardSubOn),
                    cardStatusOn = optText("cardStatusOn", 8, fallback.cardStatusOn),
                    cardStatusOff = optText("cardStatusOff", 8, fallback.cardStatusOff),
                    heroTitle = optText("heroTitle", 20, fallback.heroTitle),
                    heroSubtitle = optText("heroSubtitle", 32, fallback.heroSubtitle),
                    sysLine1 = optText("sysLine1", 32, fallback.sysLine1),
                    sysLabel = optText("sysLabel", 16, fallback.sysLabel),
                    sysPct = optText("sysPct", 10, fallback.sysPct),
                    sysLine3 = optText("sysLine3", 36, fallback.sysLine3),
                    primaryColor = optColor("primaryColor", fallback.primaryColor),
                    secondaryColor = optColor("secondaryColor", fallback.secondaryColor),
                    coreColor = optColor("coreColor", fallback.coreColor),
                    textColor = optColor("textColor", fallback.textColor),
                    scrimColor = optColor("scrimColor", fallback.scrimColor),
                    burstStyle = validBurst,
                    ambientStyle = validAmbient,
                    exitStyle = validExit,
                    showSysReadout = optBool("showSysReadout", fallback.showSysReadout),
                    showGrid = optBool("showGrid", fallback.showGrid),
                    showSpeedLines = optBool("showSpeedLines", fallback.showSpeedLines),
                    showParticles = optBool("showParticles", fallback.showParticles),
                    showCornerHud = optBool("showCornerHud", fallback.showCornerHud),
                    showScanlines = optBool("showScanlines", fallback.showScanlines),
                    showGauge = optBool("showGauge", fallback.showGauge),
                    glitchSlice = optBool("glitchSlice", fallback.glitchSlice),
                    durationMs = dur,
                    particleCount = pCount,
                    ambientOpacity = ambOp,
                    titleSizeSp = tSize,
                    shakeStrength = shake,
                    targetFps = fps,
                    speedScale = spd,
                    glowStrength = glow,
                    scanlineOpacity = scanOp,
                    scrimOpacity = scrOp,
                    ringCount = rCnt,
                    particleSize = pSz,
                    cornerSizeDp = cSz,
                    letterSpacing = lSp,
                    titleOffsetY = offY,
                    cardFillAlpha = cfA,
                    cardStrokeAlpha = csA,
                    customHaptic = optBool("customHaptic", fallback.customHaptic),
                    showGearAccent = optBool("showGearAccent", fallback.showGearAccent),
                    gaugeBarCount = gCnt,
                    bannerEnabled = optBool("bannerEnabled", fallback.bannerEnabled)
                )
            }

            val effectsConfig = root.optJSONObject("effects")?.let { fx ->
                ConsoleEffectsConfig(
                    perf = parseEffectSpec(fx.optJSONObject("perf"), ModeEffectSpec.defaultPerf()),
                    eco = parseEffectSpec(fx.optJSONObject("eco"), ModeEffectSpec.defaultEco())
                )
            }

            val eyeCareConfig = root.optJSONObject("eyeCare")?.let { ec ->
                val def = ConsoleEyeCareConfig.defaults()
                fun parseTone(tonesObj: JSONObject?, key: String, fb: EyeToneSpec): EyeToneSpec {
                    val tObj = tonesObj?.optJSONObject(key) ?: return fb
                    val lbl = tObj.optString("label", fb.label).trim().take(6).ifEmpty { fb.label }
                    val col = parseHexColor(tObj.optString("color", "")) ?: fb.color
                    val maxA = tObj.optDouble("maxAlpha", fb.maxAlpha.toDouble()).toFloat().coerceIn(0.10f, 0.65f)
                    return EyeToneSpec(lbl, col, maxA)
                }
                val tonesObj = ec.optJSONObject("tones")
                val defTone = if (ec.has("defaultTone") && !ec.isNull("defaultTone")) {
                    ec.optInt("defaultTone", 0).coerceIn(0, 4)
                } else null
                val defInt = if (ec.has("defaultIntensity") && !ec.isNull("defaultIntensity")) {
                    ec.optInt("defaultIntensity", 32).coerceIn(0, 100)
                } else null
                ConsoleEyeCareConfig(
                    defaultTone = defTone,
                    defaultIntensity = defInt,
                    amber = parseTone(tonesObj, "amber", def.amber),
                    paper = parseTone(tonesObj, "paper", def.paper),
                    sage = parseTone(tonesObj, "sage", def.sage),
                    night = parseTone(tonesObj, "night", def.night),
                    custom = parseTone(tonesObj, "custom", def.custom)
                )
            }

            val easterConfig = root.optJSONObject("easter")?.let { es ->
                val def = ConsoleEasterConfig.defaults()
                val rawMode = es.optString("mode", def.mode).trim().lowercase()
                val mode = if (rawMode in setOf("fixed", "random", "sequence")) rawMode else def.mode
                val rawPos = es.optString("position", def.position).trim().lowercase()
                val pos = if (rawPos in setOf("top", "above_rows", "bottom")) rawPos else def.position
                val rawAlign = es.optString("align", def.align).trim().lowercase()
                val align = if (rawAlign in setOf("left", "center", "right")) rawAlign else def.align
                val allowedEasterFonts = setOf(
                    "follow", "mono", "monospace", "sans", "sans_serif", "sans-serif", "serif",
                    "rounded", "casual", "cursive", "condensed", "thin", "light",
                    "medium", "black", "smallcaps", "kai", "custom"
                )
                val rawFont = es.optString("fontFamily", def.fontFamily).trim().lowercase()
                val font = if (rawFont in allowedEasterFonts) rawFont else def.fontFamily
                val itemsList = es.optJSONArray("items")?.let { arr ->
                    val out = mutableListOf<String>()
                    for (i in 0 until arr.length().coerceAtMost(24)) {
                        val s = arr.optString(i, "")
                        if (s.isNotBlank()) out.add(s.take(1500))
                    }
                    out.takeIf { it.isNotEmpty() }
                }
                ConsoleEasterConfig(
                    enabled = if (es.has("enabled") && !es.isNull("enabled")) es.optBoolean("enabled", def.enabled) else def.enabled,
                    mode = mode,
                    fixedIndex = es.optInt("fixedIndex", def.fixedIndex).coerceIn(0, 23),
                    rotateOnOpen = if (es.has("rotateOnOpen") && !es.isNull("rotateOnOpen")) es.optBoolean("rotateOnOpen", def.rotateOnOpen) else def.rotateOnOpen,
                    rotateOnTap = if (es.has("rotateOnTap") && !es.isNull("rotateOnTap")) es.optBoolean("rotateOnTap", def.rotateOnTap) else def.rotateOnTap,
                    rotateIntervalSec = es.optInt("rotateIntervalSec", def.rotateIntervalSec).let { if (it <= 0) 0 else it.coerceIn(3, 60) },
                    position = pos,
                    align = align,
                    fontSizeSp = es.optDouble("fontSizeSp", def.fontSizeSp.toDouble()).toFloat().coerceIn(6f, 20f),
                    lineSpacing = es.optDouble("lineSpacing", def.lineSpacing.toDouble()).toFloat().coerceIn(0.8f, 1.8f),
                    letterSpacing = es.optDouble("letterSpacing", def.letterSpacing.toDouble()).toFloat().coerceIn(-0.05f, 0.35f),
                    opacity = es.optDouble("opacity", def.opacity.toDouble()).toFloat().coerceIn(0.15f, 1.0f),
                    color = parseHexColor(es.optString("color", "")),
                    fontFamily = font,
                    paddingTopDp = es.optInt("paddingTopDp", def.paddingTopDp).coerceIn(0, 36),
                    paddingBottomDp = es.optInt("paddingBottomDp", def.paddingBottomDp).coerceIn(0, 36),
                    showDivider = if (es.has("showDivider") && !es.isNull("showDivider")) es.optBoolean("showDivider", def.showDivider) else def.showDivider,
                    wrapText = if (es.has("wrapText") && !es.isNull("wrapText")) es.optBoolean("wrapText", def.wrapText) else def.wrapText,
                    items = itemsList
                )
            }

            if (colorsObj == null && layoutConfig == null && backdropConfig == null &&
                darkVariant == null && lightVariant == null && baseStyle == null &&
                effectsConfig == null && eyeCareConfig == null && easterConfig == null
            ) {
                return null
            }
            return ImportedConsoleTheme(displayName, baseStyle, colorsObj, layoutConfig, backdropConfig, darkVariant, lightVariant, effectsConfig, eyeCareConfig, easterConfig)
        }

        fun exportThemeToJson(palette: ConsoleThemePalette, name: String): String {
            val colors = JSONObject().apply {
                put("surfaceBase", formatHexColor(palette.surfaceBase))
                put("surfaceTile", formatHexColor(palette.surfaceTile, includeAlpha = Color.alpha(palette.surfaceTile) != 255))
                put("surfaceTileActive", formatHexColor(palette.surfaceTileActive, includeAlpha = Color.alpha(palette.surfaceTileActive) != 255))
                put("surfacePill", formatHexColor(palette.surfacePill, includeAlpha = Color.alpha(palette.surfacePill) != 255))
                put("surfacePillActive", formatHexColor(palette.surfacePillActive, includeAlpha = Color.alpha(palette.surfacePillActive) != 255))
                put("surfaceInput", formatHexColor(palette.surfaceInput))
                put("borderSubtle", formatHexColor(palette.borderSubtle))
                put("borderActive", formatHexColor(palette.borderActive))
                put("divider", formatHexColor(palette.divider))
                put("textPrimary", formatHexColor(palette.textPrimary))
                put("textSecondary", formatHexColor(palette.textSecondary))
                put("accent", formatHexColor(palette.accent))
                put("statusOn", formatHexColor(palette.statusOn))
                put("statusOff", formatHexColor(palette.statusOff))
                put("btnPrimaryBg", formatHexColor(palette.btnPrimaryBg))
                put("btnPrimaryText", formatHexColor(palette.btnPrimaryText))
                put("btnSecondaryBg", formatHexColor(palette.btnSecondaryBg))
                put("btnSecondaryText", formatHexColor(palette.btnSecondaryText))
                put("danger", formatHexColor(palette.danger))
                if (palette.pixelShadow != 0) put("pixelShadow", formatHexColor(palette.pixelShadow))
                if (palette.pixelHighlight != 0) put("pixelHighlight", formatHexColor(palette.pixelHighlight, includeAlpha = true))
            }
            val cfg = palette.layoutConfig
            val defaultFont = when {
                palette.isInk -> "serif"
                palette.isPixelWinter -> "mono"
                else -> "sans"
            }
            val defaultInd = when {
                palette.isPixelWinter -> "square"
                palette.isInk -> "rounded_square"
                else -> "circle"
            }
            val layout = JSONObject().apply {
                put("sheetRadiusDp", (cfg?.sheetRadiusDp ?: when { palette.isPixelWinter -> 0; palette.isInk -> 9; else -> 20 }).toDouble())
                put("cardRadiusDp", (cfg?.cardRadiusDp ?: when { palette.isPixelWinter -> 0; palette.isInk -> 4; else -> 14 }).toDouble())
                put("pillRadiusDp", (cfg?.pillRadiusDp ?: when { palette.isPixelWinter -> 0; palette.isInk -> 4; else -> 18 }).toDouble())
                put("inputRadiusDp", (cfg?.inputRadiusDp ?: when { palette.isPixelWinter -> 0; palette.isInk -> 3; else -> 10 }).toDouble())
                put("badgeRadiusDp", (cfg?.badgeRadiusDp ?: when { palette.isPixelWinter -> 0; palette.isInk -> 2; else -> 10 }).toDouble())
                put("cardStrokeDp", cfg?.cardStrokeDp ?: if (palette.isPixelWinter) 2 else 1)
                put("pillStrokeDp", cfg?.pillStrokeDp ?: 1)
                put("sheetStrokeDp", cfg?.sheetStrokeDp ?: if (palette.isPixelWinter) 2 else 1)
                put("tileGapDp", cfg?.tileGapDp ?: 10)
                put("sectionGapDp", cfg?.sectionGapDp ?: 14)
                put("cardPaddingDp", cfg?.cardPaddingDp ?: 14)
                put("rootPaddingHorizontalDp", cfg?.rootPaddingHorizontalDp ?: 18)
                put("rowMinHeightDp", cfg?.rowMinHeightDp ?: 50)
                put("tileColumns", cfg?.tileColumns ?: 2)
                put("cardShadowOffsetDp", cfg?.cardShadowOffsetDp ?: if (palette.isPixelWinter) 2 else 0)
                cfg?.cardShadowColor?.let { put("cardShadowColor", formatHexColor(it, includeAlpha = Color.alpha(it) != 255)) }
                cfg?.cardHighlightColor?.let { put("cardHighlightColor", formatHexColor(it, includeAlpha = Color.alpha(it) != 255)) }
                put("cardHighlightHeightDp", cfg?.cardHighlightHeightDp ?: if (palette.isPixelWinter) 1 else 0)
                put("dividerThicknessPx", cfg?.dividerThicknessPx ?: 1)
                put("fontFamily", cfg?.fontFamily ?: defaultFont)
                cfg?.customFontBase64?.let { put("customFontBase64", it) }
                cfg?.customFontName?.let { put("customFontName", it) }
                cfg?.presetStates?.let { ps ->
                    put("presetStates", JSONObject().apply {
                        put("applyOnSelect", ps.applyOnSelect)
                        ps.keepScreenOn?.let { put("keepScreenOn", it) }
                        ps.keepBgAlive?.let { put("keepBgAlive", it) }
                        ps.bgReplyNotify?.let { put("bgReplyNotify", it) }
                        ps.backInPageNav?.let { put("backInPageNav", it) }
                        ps.perfMode?.let { put("perfMode", it) }
                        ps.powerSaver?.let { put("powerSaver", it) }
                        ps.eyeCare?.let { put("eyeCare", it) }
                        ps.eyeTone?.let { put("eyeTone", it) }
                        ps.eyeIntensity?.let { put("eyeIntensity", it) }
                        ps.pipKeepAlive?.let { put("pipKeepAlive", it) }
                        ps.modeFx?.let { put("modeFx", it) }
                        ps.reduceMotion?.let { put("reduceMotion", it) }
                    })
                }
                put("titleSizeSp", (cfg?.titleSizeSp ?: 18.5f).toDouble())
                put("tileTitleSizeSp", (cfg?.tileTitleSizeSp ?: 14f).toDouble())
                put("rowTitleSizeSp", (cfg?.rowTitleSizeSp ?: 13.5f).toDouble())
                put("summarySizeSp", (cfg?.summarySizeSp ?: 11.5f).toDouble())
                put("indicatorShape", cfg?.indicatorShape ?: defaultInd)
                put("showFooterHint", cfg?.showFooterHint ?: true)
                put("showDividers", cfg?.showDividers ?: true)
                put("showStatusDots", cfg?.showStatusDots ?: true)
                put("showVersionBadge", cfg?.showVersionBadge ?: true)
                cfg?.titleText?.let { put("titleText", it) }
                cfg?.verBadgeText?.let { put("verBadgeText", it) }
                put("order", JSONArray(cfg?.order ?: listOf("bookmarks", "tiles", "perf", "power", "eye", "pip", "rows", "easter")))
                put("hiddenSections", JSONArray(cfg?.hiddenSections?.toList() ?: emptyList<String>()))
            }
            val bd = palette.backdropConfig
            val backdrop = JSONObject().apply {
                put("type", bd?.type ?: when {
                    palette.isInk -> "ink"
                    palette.isPixelWinter -> "pixel_winter"
                    else -> "none"
                })
                bd?.gradientStart?.let { put("gradientStart", formatHexColor(it, includeAlpha = Color.alpha(it) != 255)) }
                bd?.gradientEnd?.let { put("gradientEnd", formatHexColor(it, includeAlpha = Color.alpha(it) != 255)) }
                put("gradientAngle", bd?.gradientAngle ?: "top_bottom")
                bd?.patternColor?.let { put("patternColor", formatHexColor(it, includeAlpha = Color.alpha(it) != 255)) }
                put("patternOpacity", (bd?.patternOpacity ?: 0.25f).toDouble())
                put("patternSpacingDp", bd?.patternSpacingDp ?: 18)
                put("cornerText", bd?.cornerText ?: "")
                bd?.cornerTextColor?.let { put("cornerTextColor", formatHexColor(it)) }
                put("cornerTextOpacity", (bd?.cornerTextOpacity ?: 0.35f).toDouble())
                bd?.bgImageBase64?.let { put("bgImageBase64", it) }
                put("bgImageOpacity", (bd?.bgImageOpacity ?: 0.28f).toDouble())
                put("bgImageScale", bd?.bgImageScale ?: "crop")
            }
            fun effectSpecToJson(spec: ModeEffectSpec): JSONObject = JSONObject().apply {
                put("enabled", spec.enabled)
                put("template", spec.template)
                if (spec.cardTitle.isNotEmpty()) put("cardTitle", spec.cardTitle)
                if (spec.cardSubOff.isNotEmpty()) put("cardSubOff", spec.cardSubOff)
                if (spec.cardSubOn.isNotEmpty()) put("cardSubOn", spec.cardSubOn)
                if (spec.cardStatusOn.isNotEmpty()) put("cardStatusOn", spec.cardStatusOn)
                if (spec.cardStatusOff.isNotEmpty()) put("cardStatusOff", spec.cardStatusOff)
                put("heroTitle", spec.heroTitle)
                put("heroSubtitle", spec.heroSubtitle)
                put("sysLine1", spec.sysLine1)
                put("sysLabel", spec.sysLabel)
                put("sysPct", spec.sysPct)
                put("sysLine3", spec.sysLine3)
                put("primaryColor", formatHexColor(spec.primaryColor))
                put("secondaryColor", formatHexColor(spec.secondaryColor))
                put("coreColor", formatHexColor(spec.coreColor))
                put("textColor", formatHexColor(spec.textColor))
                put("scrimColor", formatHexColor(spec.scrimColor))
                put("burstStyle", spec.burstStyle)
                put("ambientStyle", spec.ambientStyle)
                put("exitStyle", spec.exitStyle)
                put("showSysReadout", spec.showSysReadout)
                put("showGrid", spec.showGrid)
                put("showSpeedLines", spec.showSpeedLines)
                put("showParticles", spec.showParticles)
                put("showCornerHud", spec.showCornerHud)
                put("showScanlines", spec.showScanlines)
                put("showGauge", spec.showGauge)
                put("glitchSlice", spec.glitchSlice)
                put("durationMs", spec.durationMs)
                put("particleCount", spec.particleCount)
                put("ambientOpacity", spec.ambientOpacity.toDouble())
                put("titleSizeSp", spec.titleSizeSp.toDouble())
                put("shakeStrength", spec.shakeStrength.toDouble())
                put("targetFps", spec.targetFps)
                put("speedScale", spec.speedScale.toDouble())
                put("glowStrength", spec.glowStrength.toDouble())
                put("scanlineOpacity", spec.scanlineOpacity.toDouble())
                put("scrimOpacity", spec.scrimOpacity.toDouble())
                put("ringCount", spec.ringCount)
                put("particleSize", spec.particleSize.toDouble())
                put("cornerSizeDp", spec.cornerSizeDp.toDouble())
                put("letterSpacing", spec.letterSpacing.toDouble())
                put("titleOffsetY", spec.titleOffsetY.toDouble())
                put("cardFillAlpha", spec.cardFillAlpha.toDouble())
                put("cardStrokeAlpha", spec.cardStrokeAlpha.toDouble())
                put("customHaptic", spec.customHaptic)
                put("showGearAccent", spec.showGearAccent)
                put("gaugeBarCount", spec.gaugeBarCount)
                put("bannerEnabled", spec.bannerEnabled)
            }
            return JSONObject().apply {
                put("name", name)
                put("baseStyle", palette.style)
                put("colors", colors)
                put("layout", layout)
                put("backdrop", backdrop)
                palette.effectsConfig?.let { fx ->
                    put("effects", JSONObject().apply {
                        put("perf", effectSpecToJson(fx.perf))
                        put("eco", effectSpecToJson(fx.eco))
                    })
                }
                palette.eyeCareConfig?.let { ec ->
                    fun toneJson(t: EyeToneSpec): JSONObject = JSONObject().apply {
                        put("label", t.label)
                        put("color", formatHexColor(t.color))
                        put("maxAlpha", t.maxAlpha.toDouble())
                    }
                    put("eyeCare", JSONObject().apply {
                        ec.defaultTone?.let { put("defaultTone", it) }
                        ec.defaultIntensity?.let { put("defaultIntensity", it) }
                        put("tones", JSONObject().apply {
                            put("amber", toneJson(ec.amber))
                            put("paper", toneJson(ec.paper))
                            put("sage", toneJson(ec.sage))
                            put("night", toneJson(ec.night))
                            put("custom", toneJson(ec.custom))
                        })
                    })
                }
                palette.easterConfig?.let { es ->
                    put("easter", JSONObject().apply {
                        put("enabled", es.enabled)
                        put("mode", es.mode)
                        put("fixedIndex", es.fixedIndex)
                        put("rotateOnOpen", es.rotateOnOpen)
                        put("rotateOnTap", es.rotateOnTap)
                        put("rotateIntervalSec", es.rotateIntervalSec)
                        put("position", es.position)
                        put("align", es.align)
                        put("fontSizeSp", es.fontSizeSp.toDouble())
                        put("lineSpacing", es.lineSpacing.toDouble())
                        put("letterSpacing", es.letterSpacing.toDouble())
                        put("opacity", es.opacity.toDouble())
                        es.color?.let { put("color", formatHexColor(it)) }
                        put("fontFamily", es.fontFamily)
                        put("paddingTopDp", es.paddingTopDp)
                        put("paddingBottomDp", es.paddingBottomDp)
                        put("showDivider", es.showDivider)
                        put("wrapText", es.wrapText)
                        es.items?.let { put("items", JSONArray(it)) }
                    })
                }
            }.toString(2)
        }

        private val fontCache = HashMap<String, Typeface>()

        fun resolveTypeface(
            fontKey: String?,
            customTypeface: Typeface? = null,
            isInk: Boolean = false,
            isPixelWinter: Boolean = false
        ): Typeface {
            return when (fontKey?.trim()?.lowercase()) {
                "custom" -> customTypeface ?: Typeface.SANS_SERIF
                "serif" -> Typeface.SERIF
                "mono", "monospace" -> Typeface.MONOSPACE
                "sans", "sans_serif", "sans-serif" -> Typeface.SANS_SERIF
                "rounded" -> createSystemFontWithFallback("sans-serif-rounded", "miui-round", "sans-serif-light")
                "casual" -> createSystemFontWithFallback("casual", "sans-serif-light")
                "cursive" -> createSystemFontWithFallback("cursive", "serif")
                "condensed" -> Typeface.create("sans-serif-condensed", Typeface.NORMAL)
                "thin" -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
                "light" -> Typeface.create("sans-serif-light", Typeface.NORMAL)
                "medium" -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                "black" -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                "smallcaps" -> Typeface.create("sans-serif-smallcaps", Typeface.NORMAL)
                "kai" -> createSystemFontWithFallback("kaiti", "stkaiti", "fzkt", "serif")
                else -> when {
                    isInk -> Typeface.SERIF
                    isPixelWinter -> Typeface.MONOSPACE
                    else -> Typeface.SANS_SERIF
                }
            }
        }

        private fun createSystemFontWithFallback(vararg names: String): Typeface {
            val baseDefault = Typeface.DEFAULT
            for (name in names) {
                try {
                    val tf = Typeface.create(name, Typeface.NORMAL)
                    if (tf != null && tf != baseDefault) return tf
                } catch (_: Throwable) {
                }
            }
            return Typeface.SANS_SERIF
        }

        fun loadFontFromBase64(context: Context, rawBase64: String): Typeface? {
            return try {
                val cleaned = rawBase64.substringAfter("base64,", rawBase64).trim()
                if (cleaned.isEmpty()) return null
                val digest = MessageDigest.getInstance("SHA-256")
                    .digest(cleaned.toByteArray(Charsets.UTF_8))
                    .take(8)
                    .joinToString("") { "%02x".format(it) }
                val cacheKey = "b64_$digest"
                fontCache[cacheKey]?.let { return it }
                val dir = File(context.cacheDir, "console_fonts").apply { if (!exists()) mkdirs() }
                val outFile = File(dir, "theme_$digest.ttf")
                if (!outFile.exists() || outFile.length() == 0L) {
                    val bytes = Base64.decode(cleaned, Base64.DEFAULT)
                    if (bytes.size < 1024) return null
                    outFile.writeBytes(bytes)
                }
                val tf = Typeface.createFromFile(outFile) ?: return null
                if (fontCache.size > 10) fontCache.clear()
                fontCache[cacheKey] = tf
                tf
            } catch (_: Throwable) {
                null
            }
        }

        fun userFontFile(context: Context): File {
            val dir = File(context.filesDir, "console_fonts").apply { if (!exists()) mkdirs() }
            return File(dir, "user_custom_font.ttf")
        }

        fun loadUserFontTypeface(context: Context): Typeface? {
            return try {
                val file = userFontFile(context)
                if (!file.exists() || file.length() < 1024L) return null
                val key = "user_${file.lastModified()}_${file.length()}"
                fontCache[key]?.let { return it }
                val tf = Typeface.createFromFile(file) ?: return null
                fontCache.keys.filter { it.startsWith("user_") }.toList().forEach { fontCache.remove(it) }
                fontCache[key] = tf
                tf
            } catch (_: Throwable) {
                null
            }
        }

        fun clearUserFontCache() {
            fontCache.keys.filter { it.startsWith("user_") }.toList().forEach { fontCache.remove(it) }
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
