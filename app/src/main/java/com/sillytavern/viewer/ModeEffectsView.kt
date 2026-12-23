package com.sillytavern.viewer

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * 原生轻量视觉特效与护眼色调配置（纯 Canvas 绘制，点击穿透，不占 WebView 主线程）：
 * - 使用 [Choreographer] 驱动：targetFps == 0 时满帧跟随屏幕刷新率 (60/90/120Hz+)，
 *   省电模式默认 30fps 或由外观 JSON `targetFps` 自定义 (10..120)。
 * - staticOnly == true（防卡顿/减少动态效果）时仅渲染静态配色帧，完全停掉循环动画与爆发过场。
 */
object ModeFxConstants {
    const val MODE_NONE = 0
    const val MODE_PERF_RED = 1
    const val MODE_ECO_GREEN = 2

    const val EYE_TONE_AMBER = 0
    const val EYE_TONE_PAPER = 1
    const val EYE_TONE_SAGE = 2
    const val EYE_TONE_NIGHT = 3
    const val EYE_TONE_CUSTOM = 4

    fun toneLabel(tone: Int, cfg: ConsoleEyeCareConfig? = null): String {
        val c = cfg ?: ConsoleEyeCareConfig.defaults()
        return c.specForTone(tone).label
    }

    fun computeEyeCareColor(
        enabled: Boolean,
        tone: Int,
        intensityPercent: Int,
        cfg: ConsoleEyeCareConfig? = null,
        customColorOverride: Int? = null
    ): Int {
        if (!enabled) return Color.TRANSPARENT
        val clamped = intensityPercent.coerceIn(0, 100)
        if (clamped <= 0) return Color.TRANSPARENT
        val c = cfg ?: ConsoleEyeCareConfig.defaults()
        val spec = c.specForTone(tone)
        val baseRgb = if (tone == EYE_TONE_CUSTOM && customColorOverride != null) customColorOverride else spec.color
        val alpha = (clamped / 100f * spec.maxAlpha.coerceIn(0.10f, 0.65f) * 255f).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(baseRgb), Color.green(baseRgb), Color.blue(baseRgb))
    }

    fun withAlpha(color: Int, factor: Float): Int {
        val a = (factor.coerceIn(0f, 1f) * 255f).toInt().coerceIn(0, 255)
        return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun withAlphaInt(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    fun darken(color: Int, factor: Float): Int {
        val f = factor.coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(color) * f).toInt().coerceIn(0, 255),
            (Color.green(color) * f).toInt().coerceIn(0, 255),
            (Color.blue(color) * f).toInt().coerceIn(0, 255)
        )
    }

    fun lighten(color: Int, ratio: Float): Int {
        val r = ratio.coerceIn(0f, 1f)
        return Color.argb(
            255,
            (Color.red(color) + (255 - Color.red(color)) * r).toInt().coerceIn(0, 255),
            (Color.green(color) + (255 - Color.green(color)) * r).toInt().coerceIn(0, 255),
            (Color.blue(color) + (255 - Color.blue(color)) * r).toInt().coerceIn(0, 255)
        )
    }

    val GREEN_MAIN = Color.argb(255, 16, 185, 129)
}

/**
 * 纯色护眼滤镜层：仅在父容器第二遍 EXACTLY 测量时贴合实际窗口尺寸，
 * 避免挂载到 WRAP_CONTENT 弹窗的 decorView 时把弹窗撑到全屏高并把面板顶起。
 */
class EyeCareTintOverlayView(context: Context) : View(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(w, h)
    }
}

/**
 * 标题栏旁的迷你能量指示器（支持 `targetFps` 满帧 VSYNC 或限帧、`staticOnly` 静态常亮、`gaugeBarCount` 格数自定义）。
 */
class ConsoleGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var activeSpec: ModeEffectSpec? = null
    private var isDark = true
    private var staticOnly = false
    private var running = false
    private var lastFrameNs = 0L
    private val density = resources.displayMetrics.density
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val barPath = Path()

    private fun isBarGauge(spec: ModeEffectSpec): Boolean =
        spec.burstStyle == "pixel" || spec.ambientStyle == "scan" || spec.ambientStyle == "rain"

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            val spec = activeSpec ?: run { running = false; return }
            if (!running || staticOnly || !isAttachedToWindow || visibility != VISIBLE) {
                running = false
                return
            }
            val fps = spec.targetFps
            val minIntervalNs = if (fps <= 0) 0L else (1_000_000_000L / fps.coerceIn(10, 120))
            if (minIntervalNs == 0L || lastFrameNs == 0L || frameTimeNanos - lastFrameNs >= minIntervalNs) {
                lastFrameNs = frameTimeNanos
                invalidate()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setSpec(spec: ModeEffectSpec?, dark: Boolean, isStaticOnly: Boolean = false) {
        val prev = activeSpec
        activeSpec = spec
        isDark = dark
        staticOnly = isStaticOnly
        if (spec == null || !spec.enabled || !spec.showGauge || spec.ambientStyle == "none") {
            stop()
            visibility = GONE
            return
        }
        val changed = prev?.template != spec.template ||
            prev?.burstStyle != spec.burstStyle ||
            prev?.ambientStyle != spec.ambientStyle ||
            prev?.gaugeBarCount != spec.gaugeBarCount
        visibility = VISIBLE
        if (changed) requestLayout()
        if (staticOnly) {
            stop()
        } else if (isAttachedToWindow && !running) {
            start()
        }
        invalidate()
    }

    fun start() {
        val spec = activeSpec ?: return
        if (staticOnly || !spec.enabled || !spec.showGauge || spec.ambientStyle == "none" || !isAttachedToWindow) return
        if (running) return
        running = true
        lastFrameNs = 0L
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!staticOnly && activeSpec != null && visibility == VISIBLE) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val spec = activeSpec
        val count = (spec?.gaugeBarCount ?: 6).coerceIn(3, 10)
        val w = if (spec != null && isBarGauge(spec)) {
            ((count * 5.4f + 4f) * density).toInt()
        } else {
            ((min(count, 5) * 6.5f + 4f) * density).toInt()
        }
        val h = (14f * density).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val spec = activeSpec ?: return
        val spd = spec.speedScale.coerceIn(0.3f, 3.0f)
        val scaledNow = (SystemClock.uptimeMillis() * spd).toLong()
        val cy = height * 0.5f
        val baseColor = if (isDark) spec.primaryColor else ModeFxConstants.darken(spec.primaryColor, 0.78f)
        val op = spec.ambientOpacity.coerceIn(0.15f, 1.3f)
        val count = spec.gaugeBarCount.coerceIn(3, 10)

        if (isBarGauge(spec)) {
            val bw = 3.2f * density
            val gap = 2.2f * density
            val skew = if (spec.burstStyle == "pixel") 0f else 2.2f * density
            val bh = 9f * density
            val top = cy - bh * 0.5f
            val startX = 2f * density
            for (i in 0 until count) {
                val alphaFactor = if (staticOnly) {
                    0.78f * op
                } else {
                    val phase = ((scaledNow - i * 130L) % 2600L + 2600L) % 2600L / 2600f
                    when {
                        phase < 0.08f -> 0.22f + 0.78f * (phase / 0.08f)
                        phase < 0.30f -> 1f - 0.45f * ((phase - 0.08f) / 0.22f)
                        else -> (0.55f - 0.33f * ((phase - 0.30f) / 0.70f)).coerceAtLeast(0.22f)
                    } * op
                }
                barPaint.color = ModeFxConstants.withAlpha(baseColor, alphaFactor)
                val x = startX + i * (bw + gap)
                barPath.reset()
                barPath.moveTo(x + skew, top)
                barPath.lineTo(x + skew + bw, top)
                barPath.lineTo(x + bw, top + bh)
                barPath.lineTo(x, top + bh)
                barPath.close()
                canvas.drawPath(barPath, barPaint)
            }
        } else {
            val dots = min(count, 5)
            val r = 2.1f * density
            val gap = 6.5f * density
            val startX = 4f * density
            val dotColor = if (isDark) spec.secondaryColor else ModeFxConstants.darken(spec.primaryColor, 0.75f)
            for (i in 0 until dots) {
                val wave = if (staticOnly) 0.7f else (sin(((scaledNow - i * 550L) / 4200.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
                barPaint.color = ModeFxConstants.withAlpha(dotColor, (0.28f + 0.62f * wave) * op)
                canvas.drawCircle(startX + i * gap, cy, r * (0.85f + 0.2f * wave), barPaint)
            }
        }
    }
}

/**
 * 控制台底部卡片常驻氛围层（Choreographer 满帧或限帧驱动；`staticOnly` 时零循环动画仅画静帧）。
 */
class ConsoleAmbientFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var activeSpec: ModeEffectSpec? = null
    private var isDark = true
    private var staticOnly = false
    private var topRadiusPx = 0f
    private var running = false
    private var lastFrameNs = 0L
    private val density = resources.displayMetrics.density

    private val clipPath = Path()
    private val clipRect = RectF()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val scanlinePaint = Paint().apply { style = Paint.Style.FILL }
    private val ovalRect = RectF()

    private var cachedKey = ""
    private var scanBeamShader: Shader? = null
    private var sideBeamShader: Shader? = null
    private var mistShader: Shader? = null

    private data class FloatSeed(val xRatio: Float, val delayMs: Long, val durMs: Long, val sizeDp: Float, val swayDp: Float, val side: Int)

    private val seeds = List(24) { idx ->
        val xr = ((idx * 37 + 11) % 94 + 3) / 100f
        val dly = (idx * 733L) % 9000L
        val dur = 6400L + (idx * 571L) % 5800L
        val sz = 1.6f + (idx % 4) * 0.55f
        val sw = 5f + (idx % 5) * 2.2f
        val side = idx and 1
        FloatSeed(xr, dly, dur, sz, sw, side)
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            val spec = activeSpec ?: run { running = false; return }
            if (!running || staticOnly || !isAttachedToWindow || visibility != VISIBLE) {
                running = false
                return
            }
            val fps = spec.targetFps
            val minIntervalNs = if (fps <= 0) 0L else (1_000_000_000L / fps.coerceIn(10, 120))
            if (minIntervalNs == 0L || lastFrameNs == 0L || frameTimeNanos - lastFrameNs >= minIntervalNs) {
                lastFrameNs = frameTimeNanos
                invalidate()
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        topRadiusPx = 20f * density
    }

    fun setTopRadiusPx(radiusPx: Float) {
        topRadiusPx = radiusPx
        updateClipPath(width, height)
    }

    fun setSpec(spec: ModeEffectSpec?, dark: Boolean, isStaticOnly: Boolean = false) {
        activeSpec = spec
        isDark = dark
        staticOnly = isStaticOnly
        cachedKey = ""
        if (spec == null || !spec.enabled || spec.ambientStyle == "none") {
            stop()
            visibility = GONE
            return
        }
        visibility = VISIBLE
        rebuildShaders(width, height)
        if (staticOnly) {
            stop()
        } else if (isAttachedToWindow && !running) {
            start()
        }
        invalidate()
    }

    fun start() {
        val spec = activeSpec ?: return
        if (staticOnly || !spec.enabled || spec.ambientStyle == "none" || !isAttachedToWindow) return
        if (running) return
        running = true
        lastFrameNs = 0L
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(frameCallback)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!staticOnly && activeSpec != null && visibility == VISIBLE) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // 仅在父容器第二遍 EXACTLY 测量时贴合实际面板尺寸；
        // 避免 WRAP_CONTENT 首遍测量（AT_MOST）时把控制台窗口撑到全屏高并把面板顶起。
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(w, h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateClipPath(w, h)
        rebuildShaders(w, h)
    }

    private fun updateClipPath(w: Int, h: Int) {
        clipPath.reset()
        if (w <= 0 || h <= 0) return
        clipRect.set(0f, 0f, w.toFloat(), h.toFloat())
        val r = topRadiusPx
        clipPath.addRoundRect(
            clipRect,
            floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f),
            Path.Direction.CW
        )
    }

    private fun rebuildShaders(w: Int, h: Int) {
        val spec = activeSpec ?: return
        if (w <= 0 || h <= 0) return
        val key = "${w}x${h}_${spec.ambientStyle}_${spec.primaryColor}_${spec.secondaryColor}_${spec.coreColor}_${spec.glowStrength}_$isDark"
        if (key == cachedKey) return
        cachedKey = key

        val glow = spec.glowStrength.coerceIn(0f, 2f)
        val p = spec.primaryColor
        val s = spec.secondaryColor
        val c = spec.coreColor
        val beamH = (h * 0.22f).coerceAtLeast(48f * density)
        scanBeamShader = LinearGradient(
            0f, 0f, 0f, beamH,
            intArrayOf(
                ModeFxConstants.withAlphaInt(s, 0),
                ModeFxConstants.withAlphaInt(s, ((if (isDark) 34 else 16) * glow).toInt()),
                ModeFxConstants.withAlphaInt(p, ((if (isDark) 136 else 78) * glow).toInt()),
                ModeFxConstants.withAlphaInt(c, 0)
            ),
            floatArrayOf(0f, 0.7f, 0.96f, 1f),
            Shader.TileMode.CLAMP
        )
        val sideH = (h * 0.34f).coerceAtLeast(80f * density)
        sideBeamShader = LinearGradient(
            0f, sideH, 0f, 0f,
            intArrayOf(
                ModeFxConstants.withAlphaInt(p, 0),
                ModeFxConstants.withAlphaInt(p, ((if (isDark) 210 else 140) * glow).toInt()),
                ModeFxConstants.withAlphaInt(c, ((if (isDark) 245 else 185) * glow).toInt()),
                ModeFxConstants.withAlphaInt(c, 0)
            ),
            floatArrayOf(0f, 0.65f, 0.95f, 1f),
            Shader.TileMode.CLAMP
        )
        val mistH = (h * 0.34f).coerceAtLeast(90f * density)
        mistShader = LinearGradient(
            0f, 0f, 0f, mistH,
            intArrayOf(
                ModeFxConstants.withAlphaInt(p, ((if (isDark) 42 else 30) * glow).toInt()),
                ModeFxConstants.withAlphaInt(s, ((if (isDark) 14 else 12) * glow).toInt()),
                ModeFxConstants.withAlphaInt(p, 0)
            ),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val spec = activeSpec ?: return
        if (!spec.enabled || spec.ambientStyle == "none" || width <= 0 || height <= 0) return
        rebuildShaders(width, height)

        val spd = spec.speedScale.coerceIn(0.3f, 3.0f)
        val now = (SystemClock.uptimeMillis() * spd).toLong()
        val w = width.toFloat()
        val h = height.toFloat()
        val op = spec.ambientOpacity.coerceIn(0.1f, 1.5f)
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        val pSz = spec.particleSize.coerceIn(0.4f, 2.5f)
        val pColor = spec.primaryColor
        val sColor = spec.secondaryColor
        val cColor = spec.coreColor

        val save = canvas.save()
        canvas.clipPath(clipPath)

        // 可选 CRT 横纹（独立开关 + 浓度滑块）
        if (spec.showScanlines && spec.scanlineOpacity > 0.01f) {
            val step = (4f * density).coerceAtLeast(4f)
            val a = ((if (isDark) 13 else 8) * op * spec.scanlineOpacity).toInt().coerceIn(0, 90)
            scanlinePaint.color = ModeFxConstants.withAlphaInt(sColor, a)
            var y = 0f
            while (y < h) {
                canvas.drawRect(0f, y, w, y + density, scanlinePaint)
                y += step
            }
        }

        // 防卡顿静态模式：只画静止边框/柔雾/角标，不画运动扫描线与粒子
        if (staticOnly) {
            strokePaint.color = ModeFxConstants.withAlphaInt(pColor, ((if (isDark) 128 else 102) * op * glow).toInt())
            strokePaint.strokeWidth = 1.6f * density
            canvas.drawPath(clipPath, strokePaint)
            if (spec.ambientStyle == "mist" && mistShader != null) {
                val mistH = (h * 0.30f).coerceAtLeast(80f * density)
                fillPaint.shader = mistShader
                fillPaint.alpha = (160 * op).toInt().coerceIn(0, 255)
                canvas.drawRect(0f, 0f, w, mistH, fillPaint)
                fillPaint.shader = null
                fillPaint.alpha = 255
            }
            if (spec.showCornerHud) {
                val hudColor = if (isDark) sColor else ModeFxConstants.darken(pColor, 0.78f)
                strokePaint.color = ModeFxConstants.withAlpha(hudColor, 0.65f * op)
                strokePaint.strokeWidth = if (spec.burstStyle == "mech" || spec.burstStyle == "pixel") 2f * density else 1.4f * density
                drawCornerBrackets(canvas, w, h, 8f * density, spec.cornerSizeDp * density, strokePaint)
            }
            canvas.restoreToCount(save)
            return
        }

        when (spec.ambientStyle) {
            "scan" -> {
                strokePaint.color = ModeFxConstants.withAlphaInt(sColor, ((if (isDark) 138 else 110) * op * glow).toInt())
                strokePaint.strokeWidth = 1.6f * density
                canvas.drawPath(clipPath, strokePaint)

                val scanP = (now % 6200L) / 6200f
                if (scanP < 0.355f && scanBeamShader != null) {
                    val beamH = (h * 0.22f).coerceAtLeast(48f * density)
                    val dy = -beamH + (h + beamH * 1.15f) * (scanP / 0.355f)
                    val s = canvas.save()
                    canvas.translate(0f, dy)
                    fillPaint.shader = scanBeamShader
                    fillPaint.alpha = (255 * op).toInt().coerceIn(0, 255)
                    canvas.drawRect(0f, 0f, w, beamH, fillPaint)
                    fillPaint.shader = null
                    fillPaint.alpha = 255
                    canvas.restoreToCount(s)
                }

                val railInset = 2.5f * density
                val dashH = 14f * density
                val dashGap = 12f * density
                fillPaint.shader = null
                fillPaint.color = ModeFxConstants.withAlphaInt(sColor, ((if (isDark) 78 else 56) * op).toInt())
                var ry = 16f * density
                while (ry < h - 8f * density) {
                    canvas.drawRect(railInset, ry, railInset + 1.5f * density, ry + dashH, fillPaint)
                    canvas.drawRect(w - railInset - 1.5f * density, ry, w - railInset, ry + dashH, fillPaint)
                    ry += dashH + dashGap
                }

                val flowP = (now % 8000L) / 8000f
                if (flowP < 0.78f && sideBeamShader != null) {
                    val sideH = (h * 0.34f).coerceAtLeast(80f * density)
                    val beamAlpha = when {
                        flowP < 0.10f -> flowP / 0.10f
                        flowP < 0.62f -> 1f
                        else -> (0.78f - flowP) / 0.16f
                    }.coerceIn(0f, 1f) * op
                    val by = h - (h + sideH) * (flowP / 0.78f)
                    val sb = canvas.save()
                    canvas.translate(0f, by)
                    fillPaint.shader = sideBeamShader
                    fillPaint.alpha = (beamAlpha * 255f).toInt().coerceIn(0, 255)
                    canvas.drawRect(railInset - 0.5f * density, 0f, railInset + 2.2f * density, sideH, fillPaint)
                    canvas.drawRect(w - railInset - 2.2f * density, 0f, w - railInset + 0.5f * density, sideH, fillPaint)
                    fillPaint.shader = null
                    fillPaint.alpha = 255
                    canvas.restoreToCount(sb)
                }

                if (spec.showParticles) {
                    val cnt = min(12, (spec.particleCount * 0.5f).toInt().coerceAtLeast(4))
                    for (i in 0 until cnt) {
                        val sd = seeds[i]
                        val t = ((now + sd.delayMs) % sd.durMs).toFloat() / sd.durMs.toFloat()
                        val alpha = (if (t < 0.15f) t / 0.15f else 1f - (t - 0.15f) / 0.85f).coerceIn(0f, 1f) * op
                        val baseX = if (sd.side == 0) railInset + 2f * density else w - railInset - 2f * density
                        val dir = if (sd.side == 0) 1f else -1f
                        val px = baseX + dir * sd.swayDp * 0.6f * density * t
                        val py = h - h * 0.74f * t
                        val pr = (1.5f + 0.8f * (1f - t)) * density * pSz
                        fillPaint.color = ModeFxConstants.withAlpha(pColor, alpha * 0.85f)
                        canvas.drawCircle(px, py, pr, fillPaint)
                        fillPaint.color = ModeFxConstants.withAlpha(cColor, alpha * 0.92f)
                        canvas.drawCircle(px, py, pr * 0.45f, fillPaint)
                    }
                }
            }

            "mist" -> {
                val breath = (sin((now / 6400.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
                if (mistShader != null) {
                    val mistH = (h * 0.34f).coerceAtLeast(90f * density)
                    fillPaint.shader = mistShader
                    fillPaint.alpha = ((0.45f + 0.55f * breath) * 255f * op).toInt().coerceIn(0, 255)
                    canvas.drawRect(0f, 0f, w, mistH, fillPaint)
                    fillPaint.shader = null
                    fillPaint.alpha = 255
                }
                strokePaint.color = ModeFxConstants.withAlphaInt(pColor, (((if (isDark) 90 else 72) + 36 * breath) * op * glow).toInt())
                strokePaint.strokeWidth = 1.3f * density
                canvas.drawPath(clipPath, strokePaint)

                if (spec.showParticles) {
                    val cnt = min(14, spec.particleCount.coerceAtLeast(4))
                    for (i in 0 until cnt) {
                        val sd = seeds[i]
                        val t = ((now + sd.delayMs) % (sd.durMs + 2200L)).toFloat() / (sd.durMs + 2200L).toFloat()
                        val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * op
                        val px = w * sd.xRatio + sin(t * 2.0 * PI).toFloat() * sd.swayDp * density
                        val py = h * (0.94f - 0.80f * t)
                        val r = sd.sizeDp * density * pSz
                        fillPaint.color = ModeFxConstants.withAlpha(sColor, a * (if (isDark) 0.38f else 0.28f))
                        canvas.drawCircle(px, py, r * 1.9f, fillPaint)
                        fillPaint.color = ModeFxConstants.withAlpha(cColor, a * (if (isDark) 0.62f else 0.48f))
                        canvas.drawCircle(px, py, r * 0.72f, fillPaint)
                    }
                }
            }

            "snow" -> {
                strokePaint.color = ModeFxConstants.withAlphaInt(sColor, ((if (isDark) 115 else 95) * op * glow).toInt())
                strokePaint.strokeWidth = 1.5f * density
                canvas.drawPath(clipPath, strokePaint)
                if (spec.showParticles) {
                    val isPixel = spec.burstStyle == "pixel"
                    val cnt = min(22, spec.particleCount.coerceAtLeast(6))
                    for (i in 0 until cnt) {
                        val sd = seeds[i % seeds.size]
                        val t = ((now + sd.delayMs) % sd.durMs).toFloat() / sd.durMs.toFloat()
                        val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * op
                        val px = w * sd.xRatio + sin(t * 2.0 * PI + i).toFloat() * sd.swayDp * density
                        val py = h * (0.02f + 0.96f * t)
                        val r = (if (isPixel) sd.sizeDp * 1.25f else sd.sizeDp) * density * pSz
                        fillPaint.color = ModeFxConstants.withAlpha(cColor, a * (if (isDark) 0.78f else 0.62f))
                        if (isPixel) canvas.drawRect(px - r, py - r, px + r, py + r, fillPaint)
                        else canvas.drawCircle(px, py, r, fillPaint)
                    }
                }
            }

            "rain" -> {
                strokePaint.color = ModeFxConstants.withAlphaInt(pColor, ((if (isDark) 122 else 95) * op * glow).toInt())
                strokePaint.strokeWidth = 1.4f * density
                canvas.drawPath(clipPath, strokePaint)
                if (spec.showParticles) {
                    val cnt = min(20, spec.particleCount.coerceAtLeast(6))
                    for (i in 0 until cnt) {
                        val sd = seeds[i % seeds.size]
                        val dur = (2200L + (i * 313L) % 1800L)
                        val t = ((now + sd.delayMs) % dur).toFloat() / dur.toFloat()
                        val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * op
                        val px = w * sd.xRatio
                        val len = (18f + (i % 4) * 9f) * density * pSz
                        val py = -len + (h + len * 1.4f) * t
                        strokePaint.strokeWidth = 1.2f * density
                        strokePaint.color = ModeFxConstants.withAlpha(if (i % 3 == 0) cColor else pColor, a * 0.55f)
                        canvas.drawLine(px, py, px, py + len, strokePaint)
                    }
                }
            }

            "petals" -> {
                if (mistShader != null) {
                    val mistH = (h * 0.25f).coerceAtLeast(70f * density)
                    fillPaint.shader = mistShader
                    fillPaint.alpha = (130 * op).toInt().coerceIn(0, 255)
                    canvas.drawRect(0f, 0f, w, mistH, fillPaint)
                    fillPaint.shader = null
                    fillPaint.alpha = 255
                }
                strokePaint.color = ModeFxConstants.withAlphaInt(sColor, ((if (isDark) 96 else 80) * op * glow).toInt())
                strokePaint.strokeWidth = 1.3f * density
                canvas.drawPath(clipPath, strokePaint)
                if (spec.showParticles) {
                    val cnt = min(16, spec.particleCount.coerceAtLeast(5))
                    for (i in 0 until cnt) {
                        val sd = seeds[i % seeds.size]
                        val dur = sd.durMs + 1400L
                        val t = ((now + sd.delayMs) % dur).toFloat() / dur.toFloat()
                        val a = sin(t * PI).toFloat().coerceIn(0f, 1f) * op
                        val px = (w * sd.xRatio + t * 44f * density + sin(t * 2.5 * PI + i).toFloat() * 14f * density) % w
                        val py = h * (0.01f + 0.98f * t)
                        val rot = (t * 240f + i * 37f)
                        val pr = (sd.sizeDp + 1.5f) * density * pSz
                        val ps = canvas.save()
                        canvas.translate(px, py)
                        canvas.rotate(rot)
                        ovalRect.set(-pr * 1.4f, -pr * 0.72f, pr * 1.4f, pr * 0.72f)
                        fillPaint.color = ModeFxConstants.withAlpha(if (i % 2 == 0) pColor else sColor, a * (if (isDark) 0.56f else 0.44f))
                        canvas.drawOval(ovalRect, fillPaint)
                        canvas.restoreToCount(ps)
                    }
                }
            }

            "pulse_border" -> {
                val breath = (sin((now / 3800.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
                strokePaint.color = ModeFxConstants.withAlpha(pColor, (0.28f + 0.52f * breath) * op * glow)
                strokePaint.strokeWidth = 1.8f * density
                canvas.drawPath(clipPath, strokePaint)
                strokePaint.color = ModeFxConstants.withAlpha(sColor, (0.10f + 0.20f * breath) * op * glow)
                strokePaint.strokeWidth = 6f * density
                canvas.drawPath(clipPath, strokePaint)
            }
        }

        if (spec.showCornerHud) {
            val breath = (sin((now / 3400.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
            val hudColor = if (isDark) sColor else ModeFxConstants.darken(pColor, 0.78f)
            strokePaint.color = ModeFxConstants.withAlpha(hudColor, (0.30f + 0.52f * breath) * op)
            strokePaint.strokeWidth = if (spec.burstStyle == "mech" || spec.burstStyle == "pixel") 2f * density else 1.4f * density
            drawCornerBrackets(canvas, w, h, 8f * density, spec.cornerSizeDp * density, strokePaint)
        }

        canvas.restoreToCount(save)
    }

    private fun drawCornerBrackets(canvas: Canvas, w: Float, h: Float, pad: Float, len: Float, paint: Paint) {
        val topPad = pad + 4f * density
        canvas.drawLine(pad, topPad, pad + len, topPad, paint)
        canvas.drawLine(pad, topPad, pad, topPad + len, paint)
        canvas.drawLine(w - pad, topPad, w - pad - len, topPad, paint)
        canvas.drawLine(w - pad, topPad, w - pad, topPad + len, paint)
        canvas.drawLine(pad, h - pad, pad + len, h - pad, paint)
        canvas.drawLine(pad, h - pad, pad, h - pad - len, paint)
        canvas.drawLine(w - pad, h - pad, w - pad - len, h - pad, paint)
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - len, paint)
    }
}

/**
 * 一次性全窗口爆发过场 View（完全点击穿透，原生 VSYNC 满帧或限帧播放，支持全部高自由度参数）。
 */
class ModeBurstOverlayView(
    context: Context,
    private val spec: ModeEffectSpec,
    private val isLightMode: Boolean,
    private val onFinished: (() -> Unit)? = null
) : View(context) {

    private val density = resources.displayMetrics.density
    private val spScale = resources.displayMetrics.scaledDensity
    private var progress = 0f
    private var lastDrawMs = 0L
    private var animator: ValueAnimator? = null
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    private val boldItalicTf = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
    private val boldTf = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    private val cleanTf = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val serifTf = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    private val barPath = Path()
    private val gridClipPath = Path()
    private val arcRect = RectF()

    private data class RadialSeed(val dxDp: Float, val dyDp: Float, val delaySec: Float)
    private data class SpeedLine(val yRatio: Float, val delaySec: Float, val rev: Boolean)

    private val radialSeeds = List(28) { idx ->
        val angle = idx * 2.3999632
        val dist = 95f + (idx % 5) * 28f
        RadialSeed((cos(angle) * dist).toFloat(), (sin(angle) * dist).toFloat(), (idx % 4) * 0.04f)
    }

    private val speedLines = listOf(
        SpeedLine(0.20f, 0.05f, false),
        SpeedLine(0.32f, 0.12f, true),
        SpeedLine(0.44f, 0.00f, false),
        SpeedLine(0.56f, 0.18f, true),
        SpeedLine(0.68f, 0.08f, false),
        SpeedLine(0.80f, 0.15f, true)
    )

    private var cachedW = 0
    private var cachedH = 0
    private var scrimShader: Shader? = null
    private var flashShader: Shader? = null
    private var bannerShader: Shader? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // 避免挂载到 WRAP_CONTENT 控制台弹窗 decorView 时因 getDefaultSize 返回 AT_MOST 上限而把窗口撑成全屏高
        val w = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(heightMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(w, h)
    }

    fun startBurst() {
        cancel()
        if (!spec.enabled || spec.burstStyle == "none") {
            cleanupAndFinish()
            return
        }
        if (spec.customHaptic) {
            runCatching { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
        }
        val minStepMs = if (spec.targetFps <= 0) 0L else (1000L / spec.targetFps.coerceIn(10, 120))
        lastDrawMs = 0L
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = spec.durationMs.coerceIn(600L, 4500L)
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                progress = va.animatedValue as Float
                val now = SystemClock.uptimeMillis()
                if (minStepMs == 0L || lastDrawMs == 0L || progress >= 0.99f || now - lastDrawMs >= minStepMs) {
                    lastDrawMs = now
                    invalidate()
                }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = cleanupAndFinish()
                override fun onAnimationCancel(animation: Animator) = cleanupAndFinish()
            })
            start()
        }
    }

    fun cancel() {
        animator?.let {
            it.removeAllListeners()
            it.cancel()
        }
        animator = null
    }

    private fun cleanupAndFinish() {
        animator = null
        setLayerType(LAYER_TYPE_NONE, null)
        (parent as? ViewGroup)?.removeView(this)
        onFinished?.invoke()
    }

    override fun onDetachedFromWindow() {
        cancel()
        setLayerType(LAYER_TYPE_NONE, null)
        super.onDetachedFromWindow()
    }

    private fun ensureShaders(w: Float, h: Float) {
        val iw = w.toInt()
        val ih = h.toInt()
        if (cachedW == iw && cachedH == ih && scrimShader != null) return
        cachedW = iw
        cachedH = ih
        val cx = w * 0.5f
        val cy = h * 0.5f
        val rad = maxOf(w, h) * 0.68f
        val isGentle = spec.burstStyle == "ripple" || spec.burstStyle == "aurora" || spec.burstStyle == "ink" || spec.burstStyle == "minimal"
        if (isGentle && isLightMode) {
            scrimShader = RadialGradient(
                cx, cy, rad,
                ModeFxConstants.withAlphaInt(ModeFxConstants.lighten(spec.secondaryColor, 0.78f), 170),
                ModeFxConstants.withAlphaInt(ModeFxConstants.lighten(spec.primaryColor, 0.72f), 125),
                Shader.TileMode.CLAMP
            )
        } else {
            val darkOuter = ModeFxConstants.darken(spec.scrimColor, 0.35f)
            val aIn = if (isLightMode) 202 else if (isGentle) 128 else 135
            val aOut = if (isLightMode) 222 else if (isGentle) 142 else 188
            scrimShader = RadialGradient(
                cx, cy, rad,
                ModeFxConstants.withAlphaInt(spec.scrimColor, aIn),
                ModeFxConstants.withAlphaInt(darkOuter, aOut),
                Shader.TileMode.CLAMP
            )
        }
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        flashShader = RadialGradient(
            cx, cy, min(w, h) * 0.68f,
            intArrayOf(
                ModeFxConstants.withAlphaInt(spec.coreColor, (125 * glow).toInt()),
                ModeFxConstants.withAlphaInt(spec.primaryColor, (76 * glow).toInt()),
                ModeFxConstants.withAlphaInt(spec.secondaryColor, (26 * glow).toInt()),
                ModeFxConstants.withAlphaInt(spec.secondaryColor, 0)
            ),
            floatArrayOf(0f, 0.35f, 0.62f, 1f),
            Shader.TileMode.CLAMP
        )
        bannerShader = LinearGradient(
            -cx, 0f, cx, 0f,
            intArrayOf(
                ModeFxConstants.withAlphaInt(Color.BLACK, 0),
                ModeFxConstants.withAlphaInt(ModeFxConstants.darken(spec.scrimColor, 0.3f), 160),
                ModeFxConstants.withAlphaInt(ModeFxConstants.darken(spec.scrimColor, 0.3f), 160),
                ModeFxConstants.withAlphaInt(Color.BLACK, 0)
            ),
            floatArrayOf(0f, 0.16f, 0.84f, 1f),
            Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || !spec.enabled || spec.burstStyle == "none") return
        ensureShaders(w, h)
        when (spec.burstStyle) {
            "ripple" -> drawRippleBurst(canvas, w, h, progress)
            "slash" -> drawSlashBurst(canvas, w, h, progress)
            "aurora" -> drawAuroraBurst(canvas, w, h, progress)
            "pixel" -> drawPixelBurst(canvas, w, h, progress)
            "ink" -> drawInkBurst(canvas, w, h, progress)
            "minimal" -> drawMinimalBurst(canvas, w, h, progress)
            else -> drawMechBurst(canvas, w, h, progress)
        }
    }

    private fun computeScrimAlpha(p: Float): Float = (when {
        p < 0.08f -> p / 0.08f
        p < 0.80f -> 1f
        else -> ((1f - p) / 0.20f).coerceIn(0f, 1f)
    } * spec.scrimOpacity).coerceIn(0f, 1f)

    private fun drawScrim(canvas: Canvas, w: Float, h: Float, alpha: Float) {
        if (alpha <= 0.01f) return
        fillPaint.shader = scrimShader
        fillPaint.alpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255
    }

    private fun drawTitleWithExit(
        canvas: Canvas,
        w: Float,
        h: Float,
        cx: Float,
        baseCy: Float,
        p: Float,
        inStart: Float,
        inEnd: Float,
        useBand: Boolean,
        heroTf: Typeface,
        lightInkMode: Boolean
    ) {
        val heroTitle = spec.heroTitle
        val heroSub = spec.heroSubtitle
        if (heroTitle.isEmpty() && heroSub.isEmpty()) return
        val cy = baseCy + spec.titleOffsetY.coerceIn(-0.3f, 0.3f) * h
        val drawBand = useBand && spec.bannerEnabled

        var alpha = 1f
        var scaleX = 1f
        var scaleY = 1f
        var shiftX = 0f
        var skewX = 0f

        if (p < inStart) return
        if (p < inEnd) {
            val k = ((p - inStart) / (inEnd - inStart)).coerceIn(0f, 1f)
            alpha = k
            scaleX = if (drawBand) 1.48f - 0.50f * k else 0.94f + 0.06f * k
            scaleY = scaleX
        } else if (p < 0.82f) {
            if (spec.shakeStrength > 0.01f && p < inEnd + 0.30f) {
                val sp = (p - inEnd) / 0.30f
                val mag = (1f - sp) * 2.4f * density * spec.shakeStrength
                shiftX = if (((sp * 16f).toInt() and 1) == 0) -mag else mag
            }
        } else {
            val ep = ((p - 0.82f) / 0.18f).coerceIn(0f, 1f)
            when (spec.exitStyle) {
                "cutoff" -> when {
                    ep < 0.15f -> { shiftX = 7f * density; skewX = -0.14f }
                    ep < 0.28f -> { shiftX = -9f * density; alpha = 0.92f }
                    ep < 0.36f -> { alpha = 0.20f }
                    ep < 0.52f -> { shiftX = 5f * density; scaleY = 0.85f }
                    ep < 0.64f -> { shiftX = -4f * density }
                    ep < 0.72f -> { alpha = 0f }
                    ep < 0.88f -> { alpha = 0.86f; shiftX = 12f * density; scaleY = 0.50f }
                    else -> { alpha = 0f }
                }
                "shrink" -> {
                    scaleX = 1f + 0.32f * ep
                    scaleY = (1f - 0.96f * ep).coerceAtLeast(0.03f)
                    alpha = (1f - ep * ep).coerceIn(0f, 1f)
                }
                "zoom" -> {
                    scaleX = 1f + 0.24f * ep
                    scaleY = scaleX
                    alpha = (1f - ep).coerceIn(0f, 1f)
                }
                else -> alpha = (1f - ep).coerceIn(0f, 1f)
            }
        }

        if (alpha <= 0.01f) return
        val ts = canvas.save()
        canvas.translate(cx + shiftX, cy)
        canvas.scale(scaleX, scaleY)
        if (skewX != 0f) canvas.skew(skewX, 0f)

        val heroSize = (spec.titleSizeSp * (if (w < 380f * density) 0.86f else 1f)) * spScale
        val bandHalfH = (heroSize * 0.72f + 18f * density).coerceAtLeast(36f * density)
        val glow = spec.glowStrength.coerceIn(0f, 2f)

        if (drawBand) {
            fillPaint.shader = bannerShader
            fillPaint.alpha = (alpha * 245f).toInt()
            canvas.drawRect(-cx - 24f * density, -bandHalfH, cx + 24f * density, bandHalfH, fillPaint)
            fillPaint.shader = null
            val lineGrad = LinearGradient(
                -w * 0.45f, 0f, w * 0.45f, 0f,
                intArrayOf(
                    ModeFxConstants.withAlphaInt(spec.primaryColor, 0),
                    ModeFxConstants.withAlphaInt(spec.primaryColor, (alpha * 230f * glow).toInt()),
                    ModeFxConstants.withAlphaInt(spec.primaryColor, (alpha * 230f * glow).toInt()),
                    ModeFxConstants.withAlphaInt(spec.primaryColor, 0)
                ),
                floatArrayOf(0f, 0.22f, 0.78f, 1f), Shader.TileMode.CLAMP
            )
            fillPaint.shader = lineGrad
            fillPaint.alpha = 255
            canvas.drawRect(-w * 0.45f, -bandHalfH, w * 0.45f, -bandHalfH + 1.3f * density, fillPaint)
            canvas.drawRect(-w * 0.45f, bandHalfH - 1.3f * density, w * 0.45f, bandHalfH, fillPaint)
            fillPaint.shader = null
        }

        val heroY = if (heroSub.isEmpty()) heroSize * 0.32f else -2f * density
        textPaint.typeface = heroTf
        textPaint.textSize = heroSize
        textPaint.letterSpacing = spec.letterSpacing.coerceIn(0f, 0.6f)

        val mainTextCol = if (lightInkMode) ModeFxConstants.darken(spec.primaryColor, 0.42f) else spec.textColor
        if (!lightInkMode && glow > 0.05f) {
            textPaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, alpha * 0.45f * glow)
            canvas.drawText(heroTitle, 0f, heroY + 2f * density, textPaint)
        }
        textPaint.color = ModeFxConstants.withAlpha(mainTextCol, alpha)
        canvas.drawText(heroTitle, 0f, heroY, textPaint)

        if (spec.glitchSlice && heroTitle.isNotEmpty()) {
            val dxA = computeSliceShift(p, true)
            val dxB = computeSliceShift(p, false)
            if (dxA != 0f) {
                val sa = canvas.save()
                canvas.clipRect(-w * 0.5f, heroY - heroSize * 0.76f, w * 0.5f, heroY - heroSize * 0.34f)
                textPaint.color = ModeFxConstants.withAlpha(spec.primaryColor, alpha * 0.88f)
                canvas.drawText(heroTitle, dxA * density, heroY, textPaint)
                canvas.restoreToCount(sa)
            }
            if (dxB != 0f) {
                val sb = canvas.save()
                canvas.clipRect(-w * 0.5f, heroY - heroSize * 0.32f, w * 0.5f, heroY + heroSize * 0.04f)
                textPaint.color = ModeFxConstants.withAlpha(spec.coreColor, alpha * 0.84f)
                canvas.drawText(heroTitle, dxB * density, heroY, textPaint)
                canvas.restoreToCount(sb)
            }
        }

        if (heroSub.isNotEmpty()) {
            val subCol = if (lightInkMode) ModeFxConstants.darken(spec.primaryColor, 0.55f) else spec.coreColor
            if (!drawBand) {
                val lineHalf = (60f * density) * alpha
                strokePaint.strokeWidth = 1.2f * density
                strokePaint.color = ModeFxConstants.withAlpha(spec.primaryColor, alpha * 0.78f)
                canvas.drawLine(-lineHalf, 5f * density, lineHalf, 5f * density, strokePaint)
            }
            textPaint.typeface = boldTf
            textPaint.textSize = 10.5f * spScale
            textPaint.letterSpacing = (spec.letterSpacing + 0.14f).coerceIn(0f, 0.6f)
            textPaint.color = ModeFxConstants.withAlpha(subCol, alpha * 0.92f)
            canvas.drawText(heroSub, 0f, 22f * density, textPaint)
        }
        textPaint.letterSpacing = 0f
        canvas.restoreToCount(ts)
    }

    private fun computeSliceShift(p: Float, first: Boolean): Float = when {
        p in 0.258f..0.311f -> if (first) -10f else 8f
        p in 0.311f..0.363f -> if (first) 8f else -7f
        p in 0.363f..0.416f -> if (first) -6f else 5f
        p in 0.416f..0.480f -> if (first) 4f else -3f
        p in 0.825f..0.865f -> if (first) -16f else 14f
        p in 0.865f..0.905f -> if (first) 14f else -18f
        p in 0.905f..0.945f -> if (first) -20f else 10f
        p in 0.945f..0.968f -> if (first) 9f else -12f
        else -> 0f
    }

    private fun drawSysReadout(canvas: Canvas, h: Float, cx: Float, baseCy: Float, p: Float) {
        if (!spec.showSysReadout || p > 0.90f) return
        val inA = ((p - 0.10f) / 0.14f).coerceIn(0f, 1f)
        val outA = if (p < 0.74f) 1f else ((0.90f - p) / 0.16f).coerceIn(0f, 1f)
        val a = min(inA, outA)
        if (a <= 0.01f) return
        val mainBadge = listOfNotNull(
            spec.sysLabel.takeIf { it.isNotEmpty() },
            spec.sysPct.takeIf { it.isNotEmpty() }
        ).joinToString(" · ")
        val topText = spec.sysLine1.ifEmpty { mainBadge }
        if (topText.isEmpty() && spec.sysLine3.isEmpty()) return

        val badgeY = baseCy + spec.titleOffsetY.coerceIn(-0.3f, 0.3f) * h - 62f * density + (1f - inA) * 8f * density
        monoPaint.textSize = 9.5f * spScale
        monoPaint.isFakeBoldText = true
        monoPaint.textAlign = Paint.Align.CENTER

        if (topText.isNotEmpty()) {
            val tw = monoPaint.measureText(topText)
            val padX = 12f * density
            val pillH = 20f * density
            val dotGap = 10f * density
            val halfW = tw * 0.5f + padX + dotGap * 0.45f
            arcRect.set(cx - halfW, badgeY - pillH * 0.5f, cx + halfW, badgeY + pillH * 0.5f)
            fillPaint.color = ModeFxConstants.withAlpha(spec.primaryColor, a * 0.18f)
            canvas.drawRoundRect(arcRect, pillH * 0.5f, pillH * 0.5f, fillPaint)
            strokePaint.strokeWidth = 1f * density
            strokePaint.color = ModeFxConstants.withAlpha(spec.primaryColor, a * 0.65f)
            canvas.drawRoundRect(arcRect, pillH * 0.5f, pillH * 0.5f, strokePaint)
            fillPaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, a * 0.95f)
            canvas.drawCircle(cx - halfW + padX * 0.72f, badgeY, 2.4f * density, fillPaint)
            monoPaint.color = ModeFxConstants.withAlpha(spec.coreColor, a * 0.96f)
            canvas.drawText(topText, cx + dotGap * 0.35f, badgeY + 3.2f * density, monoPaint)
        }
        if (spec.sysLine3.isNotEmpty()) {
            monoPaint.textSize = 9f * spScale
            monoPaint.color = ModeFxConstants.withAlpha(spec.textColor, a * 0.74f)
            canvas.drawText(spec.sysLine3, cx, badgeY + 22f * density, monoPaint)
        }
    }

    private fun drawCornerHudLock(canvas: Canvas, w: Float, h: Float, cx: Float, cy: Float, p: Float, lightInkMode: Boolean) {
        if (!spec.showCornerHud || p < 0.28f || p > 0.94f) return
        val lp = ((p - 0.28f) / 0.24f).coerceIn(0f, 1f)
        val lockScale = if (lp < 0.70f) 1.55f - 0.63f * (lp / 0.70f) else 0.92f + 0.08f * ((lp - 0.70f) / 0.30f)
        val lockAlpha = if (p > 0.84f) (0.94f - p) / 0.10f else min(1f, lp / 0.45f)
        val hs = canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(lockScale, lockScale)
        strokePaint.strokeWidth = 2.2f * density
        val c = if (lightInkMode) ModeFxConstants.darken(spec.primaryColor, 0.72f) else spec.secondaryColor
        strokePaint.color = ModeFxConstants.withAlpha(c, lockAlpha * 0.92f)
        val hw = w * 0.44f
        val hh = h * 0.42f
        val bl = (spec.cornerSizeDp + 4f) * density
        canvas.drawLine(-hw, -hh, -hw + bl, -hh, strokePaint)
        canvas.drawLine(-hw, -hh, -hw, -hh + bl, strokePaint)
        canvas.drawLine(hw, -hh, hw - bl, -hh, strokePaint)
        canvas.drawLine(hw, -hh, hw, -hh + bl, strokePaint)
        canvas.drawLine(-hw, hh, -hw + bl, hh, strokePaint)
        canvas.drawLine(-hw, hh, -hw, hh - bl, strokePaint)
        canvas.drawLine(hw, hh, hw - bl, hh, strokePaint)
        canvas.drawLine(hw, hh, hw, hh - bl, strokePaint)
        canvas.restoreToCount(hs)
    }

    private fun drawRadialParticles(canvas: Canvas, w: Float, h: Float, cx: Float, cy: Float, p: Float, startP: Float, pixelSquares: Boolean) {
        if (!spec.showParticles || spec.particleCount <= 0) return
        val count = spec.particleCount.coerceIn(0, radialSeeds.size)
        val pScale = (min(w, h) / (380f * density)).coerceIn(0.75f, 1.35f)
        val pSz = spec.particleSize.coerceIn(0.4f, 2.5f)
        for (i in 0 until count) {
            val pt = radialSeeds[i]
            val lt = (p - (startP + pt.delaySec * 0.35f)) / 0.48f
            if (lt !in 0f..1f) continue
            val ease = 1f - (1f - lt) * (1f - lt) * (1f - lt)
            val pa = if (lt < 0.12f) lt / 0.12f else 1f - (lt - 0.12f) / 0.88f
            val px = cx + pt.dxDp * density * pScale * ease
            val py = cy + pt.dyDp * density * pScale * ease
            val pr = (3.4f * (1.15f - 0.85f * lt)).coerceAtLeast(0.9f) * density * pSz
            if (pixelSquares) {
                val sz = pr * 1.65f
                fillPaint.color = ModeFxConstants.withAlpha(if (i % 3 == 0) spec.coreColor else spec.primaryColor, pa * 0.92f)
                canvas.drawRect(px - sz, py - sz, px + sz, py + sz, fillPaint)
            } else {
                fillPaint.color = ModeFxConstants.withAlpha(spec.primaryColor, pa * 0.85f)
                canvas.drawCircle(px, py, pr * 1.6f, fillPaint)
                fillPaint.color = ModeFxConstants.withAlpha(spec.coreColor, pa * 0.96f)
                canvas.drawCircle(px, py, pr * 0.72f, fillPaint)
            }
        }
    }

    private fun drawSpeedLines(canvas: Canvas, w: Float, h: Float, p: Float, startP: Float) {
        if (!spec.showSpeedLines) return
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        for (line in speedLines) {
            val lt = (p - (startP + line.delaySec * 0.35f)) / 0.24f
            if (lt !in 0f..1f) continue
            val la = (if (lt < 0.20f) lt / 0.20f else 1f - (lt - 0.20f) / 0.80f) * glow
            val lw = w * 0.42f
            val ly = h * line.yRatio
            val lx = if (!line.rev) -lw + (w + lw * 1.3f) * lt else w - (w + lw * 1.3f) * lt
            val grad = if (!line.rev) {
                LinearGradient(lx, ly, lx + lw, ly, intArrayOf(
                    ModeFxConstants.withAlphaInt(spec.secondaryColor, 0),
                    ModeFxConstants.withAlphaInt(spec.secondaryColor, (la * 235f).toInt()),
                    ModeFxConstants.withAlphaInt(spec.coreColor, 0)
                ), floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP)
            } else {
                LinearGradient(lx + lw, ly, lx, ly, intArrayOf(
                    ModeFxConstants.withAlphaInt(spec.secondaryColor, 0),
                    ModeFxConstants.withAlphaInt(spec.secondaryColor, (la * 235f).toInt()),
                    ModeFxConstants.withAlphaInt(spec.coreColor, 0)
                ), floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP)
            }
            fillPaint.shader = grad
            fillPaint.alpha = 255
            canvas.drawRect(lx, ly - 0.9f * density, lx + lw, ly + 0.9f * density, fillPaint)
            fillPaint.shader = null
        }
    }

    private fun drawGridMesh(canvas: Canvas, w: Float, h: Float, cx: Float, cy: Float, p: Float, startP: Float, pixelRect: Boolean) {
        if (!spec.showGrid || p < startP || p > startP + 0.62f) return
        val gp = (p - startP) / 0.62f
        val ga = if (gp < 0.18f) gp / 0.18f else 1f - (gp - 0.18f) / 0.82f
        val gridScale = 1.10f - 0.10f * gp
        val gs = canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(gridScale, gridScale)
        val radLimit = min(w, h) * 0.45f
        gridClipPath.reset()
        gridClipPath.addCircle(0f, 0f, radLimit, Path.Direction.CW)
        canvas.clipPath(gridClipPath)
        strokePaint.strokeWidth = density
        strokePaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, ga * 0.22f)
        val step = 28f * density
        var d = -radLimit * 2f
        while (d <= radLimit * 2f) {
            if (pixelRect) {
                canvas.drawLine(d, -radLimit, d, radLimit, strokePaint)
                canvas.drawLine(-radLimit, d, radLimit, d, strokePaint)
            } else {
                canvas.drawLine(d - radLimit, -radLimit, d + radLimit, radLimit, strokePaint)
                canvas.drawLine(d + radLimit, -radLimit, d - radLimit, radLimit, strokePaint)
            }
            d += step
        }
        canvas.restoreToCount(gs)
    }

    private fun drawShockRing(canvas: Canvas, cx: Float, cy: Float, elapsed: Float, dur: Float) {
        if (elapsed !in 0f..dur) return
        val k = elapsed / dur
        val eased = 1f - (1f - k) * (1f - k) * (1f - k)
        val radius = 60f * density * (0.15f + 6.3f * eased)
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        val alpha = ((1f - k) * 230f * glow).toInt().coerceIn(0, 255)
        strokePaint.strokeWidth = 2.2f * density
        strokePaint.color = ModeFxConstants.withAlphaInt(spec.coreColor, alpha)
        canvas.drawCircle(cx, cy, radius, strokePaint)
        strokePaint.strokeWidth = 6f * density
        strokePaint.color = ModeFxConstants.withAlphaInt(spec.primaryColor, (alpha * 0.30f).toInt())
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    private fun drawMechBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val minS = min(w, h)
        val env = computeScrimAlpha(p)
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        val spd = spec.speedScale.coerceIn(0.3f, 3f)
        drawScrim(canvas, w, h, env)
        if (spec.showGrid) drawGridMesh(canvas, w, h, cx, cy, p, 0.16f, pixelRect = false)

        // 柔和径向暖光脉冲（原创「双环跃迁」动效）
        val haloA = sin(p * PI).toFloat().coerceIn(0f, 1f) * 0.72f * glow
        if (haloA > 0.01f && flashShader != null) {
            fillPaint.shader = flashShader
            fillPaint.alpha = (haloA * 255f).toInt()
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
            fillPaint.alpha = 255
        }

        // 斜向玻璃流光掠过一次
        if (p in 0.10f..0.48f) {
            val sp = (p - 0.10f) / 0.38f
            val sa = sin(sp * PI).toFloat().coerceIn(0f, 1f) * 0.24f * glow
            val sweepX = -w * 0.35f + (w * 1.7f) * DecelerateInterpolator(1.2f).getInterpolation(sp)
            val ss = canvas.save()
            canvas.translate(sweepX, cy)
            canvas.rotate(-22f)
            fillPaint.color = ModeFxConstants.withAlpha(spec.coreColor, sa)
            canvas.drawRect(-18f * density, -h, 18f * density, h, fillPaint)
            fillPaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, sa * 0.5f)
            canvas.drawRect(-44f * density, -h, -24f * density, h, fillPaint)
            canvas.restoreToCount(ss)
        }

        // 双层反向旋转精密圆弧轨道（仪表盘跃迁感）
        val dialEase = DecelerateInterpolator(2.1f).getInterpolation(min(1f, p / 0.52f))
        val dialFade = if (p < 0.72f) min(1f, p / 0.14f) else ((1f - p) / 0.28f).coerceIn(0f, 1f)
        val rings = spec.ringCount.coerceIn(0, 4)
        if (dialFade > 0.01f && rings > 0) {
            val baseR = minS * (0.24f + 0.10f * dialEase)
            strokePaint.strokeCap = Paint.Cap.ROUND
            // 细内环底座
            strokePaint.strokeWidth = 1f * density
            strokePaint.color = ModeFxConstants.withAlpha(spec.coreColor, dialFade * 0.26f * glow)
            canvas.drawCircle(cx, cy, baseR * 0.88f, strokePaint)
            // 外环三段弧
            val rOuter = baseR * 1.12f
            arcRect.set(cx - rOuter, cy - rOuter, cx + rOuter, cy + rOuter)
            strokePaint.strokeWidth = 2.6f * density
            strokePaint.color = ModeFxConstants.withAlpha(spec.primaryColor, dialFade * 0.88f * glow)
            val rotA = p * 165f * spd - 30f
            for (s in 0 until 3) {
                canvas.drawArc(arcRect, rotA + s * 120f, 62f, false, strokePaint)
            }
            // 中环两段反向弧
            if (rings >= 2) {
                val rMid = baseR * 0.96f
                arcRect.set(cx - rMid, cy - rMid, cx + rMid, cy + rMid)
                strokePaint.strokeWidth = 1.8f * density
                strokePaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, dialFade * 0.82f * glow)
                val rotB = -p * 210f * spd + 40f
                for (s in 0 until 2) {
                    canvas.drawArc(arcRect, rotB + s * 180f, 96f, false, strokePaint)
                }
            }
            // 可选外扩涟漪环
            for (r in 2 until rings) {
                val rp = ((p - (r - 1) * 0.14f) / 0.62f)
                if (rp in 0f..1f) {
                    strokePaint.strokeWidth = 1.2f * density
                    strokePaint.color = ModeFxConstants.withAlpha(spec.coreColor, (1f - rp) * 0.45f * glow)
                    canvas.drawCircle(cx, cy, baseR * (1.15f + 0.55f * rp), strokePaint)
                }
            }
            strokePaint.strokeCap = Paint.Cap.BUTT
        }

        // 轻柔上浮菱形微光（替代径向爆炸圆点）
        if (spec.showParticles && spec.particleCount > 0) {
            val cnt = spec.particleCount.coerceIn(0, 24)
            val pSz = spec.particleSize.coerceIn(0.4f, 2.5f)
            for (i in 0 until cnt) {
                val lt = (p - (i % 5) * 0.04f) / 0.86f
                if (lt !in 0f..1f) continue
                val da = sin(lt * PI).toFloat().coerceIn(0f, 1f) * env
                val px = w * (((i * 37 + 13) % 84 + 8) / 100f) + sin(lt * PI * 2.0 + i).toFloat() * 10f * density
                val py = h * (0.68f + (i % 3) * 0.06f) - (110f + (i % 4) * 28f) * density * lt
                val rr = (2.6f + (i % 3) * 0.8f) * density * pSz
                val ss = canvas.save()
                canvas.translate(px, py)
                canvas.rotate(45f)
                fillPaint.color = ModeFxConstants.withAlpha(if (i % 2 == 0) spec.primaryColor else spec.secondaryColor, da * 0.72f)
                canvas.drawRect(-rr * 0.65f, -rr * 0.65f, rr * 0.65f, rr * 0.65f, fillPaint)
                fillPaint.color = ModeFxConstants.withAlpha(spec.coreColor, da * 0.92f)
                canvas.drawRect(-rr * 0.30f, -rr * 0.30f, rr * 0.30f, rr * 0.30f, fillPaint)
                canvas.restoreToCount(ss)
            }
        }

        // 柔和单圈呼吸细边
        if (dialFade > 0.01f) {
            val pad = 5f * density
            arcRect.set(pad, pad, w - pad, h - pad)
            strokePaint.strokeWidth = 1.4f * density
            strokePaint.color = ModeFxConstants.withAlpha(spec.primaryColor, dialFade * 0.50f * glow)
            canvas.drawRoundRect(arcRect, 14f * density, 14f * density, strokePaint)
        }

        if (spec.showSpeedLines) drawSpeedLines(canvas, w, h, p, 0.20f)
        drawSysReadout(canvas, h, cx, cy, p)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.14f, 0.30f, spec.bannerEnabled, boldTf, false)
        if (spec.showCornerHud) drawCornerHudLock(canvas, w, h, cx, cy, p, false)
    }

    private fun drawSlashBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        drawScrim(canvas, w, h, computeScrimAlpha(p))
        drawGridMesh(canvas, w, h, cx, cy, p, 0.16f, pixelRect = false)
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        for (i in 0..1) {
            val sp = (p - (0.06f + i * 0.10f)) / 0.34f
            if (sp !in 0f..1f) continue
            val sa = sin(sp * PI).toFloat().coerceIn(0f, 1f) * glow
            val ss = canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(if (i == 0) -26f else 18f)
            val thick = (if (i == 0) 20f else 10f) * density * (1f - sp * 0.65f)
            val span = maxOf(w, h) * 1.4f
            val curLen = span * DecelerateInterpolator(1.5f).getInterpolation(min(1f, sp * 1.4f))
            fillPaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, sa * 0.45f)
            canvas.drawRect(-curLen * 0.5f, -thick * 1.4f, curLen * 0.5f, thick * 1.4f, fillPaint)
            fillPaint.color = ModeFxConstants.withAlpha(spec.coreColor, sa * 0.95f)
            canvas.drawRect(-curLen * 0.5f, -thick * 0.35f, curLen * 0.5f, thick * 0.35f, fillPaint)
            canvas.restoreToCount(ss)
        }
        drawRadialParticles(canvas, w, h, cx, cy, p, 0.18f, pixelSquares = false)
        drawSpeedLines(canvas, w, h, p, 0.20f)
        drawSysReadout(canvas, h, cx, cy, p)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.18f, 0.29f, true, boldItalicTf, false)
        drawCornerHudLock(canvas, w, h, cx, cy, p, false)
    }

    private fun drawPixelBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        drawScrim(canvas, w, h, computeScrimAlpha(p))
        drawGridMesh(canvas, w, h, cx, cy, p, 0.08f, pixelRect = true)
        for (i in 0 until spec.ringCount.coerceIn(0, 4)) {
            val rp = (p - (0.14f + i * 0.10f)) / 0.42f
            if (rp !in 0f..1f) continue
            val half = 36f * density + min(w, h) * 0.52f * rp
            strokePaint.strokeWidth = 3f * density
            strokePaint.color = ModeFxConstants.withAlpha(if (i % 2 == 0) spec.primaryColor else spec.coreColor, (1f - rp) * 0.92f)
            canvas.drawRect(cx - half, cy - half * 0.72f, cx + half, cy + half * 0.72f, strokePaint)
        }
        drawRadialParticles(canvas, w, h, cx, cy, p, 0.16f, pixelSquares = true)
        drawSysReadout(canvas, h, cx, cy, p)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.18f, 0.28f, true, Typeface.MONOSPACE, false)
        drawCornerHudLock(canvas, w, h, cx, cy, p, false)
    }

    private fun drawInkBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val env = computeScrimAlpha(p)
        drawScrim(canvas, w, h, env)
        val blotBase = min(w, h) * 0.48f
        val inkColor = if (isLightMode) ModeFxConstants.darken(spec.scrimColor, 0.85f) else spec.secondaryColor
        for (i in 0..3) {
            val bp = (p - i * 0.05f) / 0.72f
            if (bp !in 0f..1f) continue
            val e = DecelerateInterpolator(1.8f).getInterpolation(bp)
            val ox = cos(i * 1.7 + 0.5).toFloat() * 34f * density * e
            val oy = sin(i * 1.9).toFloat() * 24f * density * e
            fillPaint.color = ModeFxConstants.withAlpha(inkColor, (1f - bp * 0.72f) * env * 0.22f)
            canvas.drawCircle(cx + ox, cy + oy, blotBase * (0.28f + 0.65f * e), fillPaint)
        }
        val stampA = when {
            p < 0.22f -> 0f
            p < 0.36f -> (p - 0.22f) / 0.14f
            p < 0.80f -> 1f
            else -> ((1f - p) / 0.20f).coerceIn(0f, 1f)
        }
        if (stampA > 0.01f) {
            val sx = cx + 68f * density
            val sy = cy - 42f * density
            val sr = 11f * density
            strokePaint.strokeWidth = 1.8f * density
            strokePaint.color = ModeFxConstants.withAlpha(spec.primaryColor, stampA * 0.92f)
            canvas.drawRect(sx - sr, sy - sr, sx + sr, sy + sr, strokePaint)
            fillPaint.color = ModeFxConstants.withAlpha(spec.primaryColor, stampA * 0.22f)
            canvas.drawRect(sx - sr, sy - sr, sx + sr, sy + sr, fillPaint)
        }
        drawRadialParticles(canvas, w, h, cx, cy, p, 0.18f, pixelSquares = false)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.16f, 0.30f, false, serifTf, isLightMode)
        drawCornerHudLock(canvas, w, h, cx, cy, p, isLightMode)
    }

    private fun drawAuroraBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val env = computeScrimAlpha(p)
        drawScrim(canvas, w, h, env)
        val glow = spec.glowStrength.coerceIn(0f, 2f)
        for (band in 0..2) {
            val col = when (band) { 0 -> spec.primaryColor; 1 -> spec.secondaryColor; else -> spec.coreColor }
            val baseY = cy + (band - 1) * 52f * density
            val amp = (20f + band * 12f) * density
            val phase = p * 5.2f * spec.speedScale.coerceIn(0.3f, 3f) + band * 1.6f
            barPath.reset()
            val step = (w / 14f).coerceAtLeast(16f)
            var x = 0f
            barPath.moveTo(0f, baseY + sin(phase).toFloat() * amp)
            while (x <= w + step) {
                barPath.lineTo(x, baseY + sin(x / w * 4.5 + phase).toFloat() * amp)
                x += step
            }
            strokePaint.strokeWidth = (28f - band * 6f) * density
            strokePaint.color = ModeFxConstants.withAlpha(col, env * (if (isLightMode) 0.18f else 0.24f) * glow)
            canvas.drawPath(barPath, strokePaint)
        }
        drawFloatingDrops(canvas, w, h, p, env)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.14f, 0.32f, false, cleanTf, isLightMode)
        drawCornerHudLock(canvas, w, h, cx, cy, p, isLightMode)
    }

    private fun drawRippleBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val env = (when {
            p < 0.22f -> DecelerateInterpolator(1.6f).getInterpolation(p / 0.22f)
            p < 0.72f -> 1f
            else -> (1f - (p - 0.72f) / 0.28f).coerceIn(0f, 1f)
        } * spec.scrimOpacity).coerceIn(0f, 1f)
        drawScrim(canvas, w, h, env * 0.9f)
        fillPaint.shader = flashShader
        fillPaint.alpha = (env * 165f).toInt()
        canvas.drawCircle(cx, cy, min(w, h) * 0.58f, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255
        for (i in 0 until spec.ringCount.coerceIn(0, 4)) {
            val rp = (p - i * 0.14f) / 0.80f
            if (rp !in 0f..1f) continue
            val eased = 1f - (1f - rp) * (1f - rp)
            val radius = 24f * density + (min(w, h) * (0.44f + i * 0.08f) - 24f * density) * eased
            val a = sin(rp * PI).toFloat() * (if (isLightMode) 0.55f else 0.68f) * spec.glowStrength.coerceIn(0f, 2f)
            strokePaint.strokeWidth = 1.6f * density
            strokePaint.color = ModeFxConstants.withAlpha(if (isLightMode) spec.primaryColor else spec.secondaryColor, a)
            canvas.drawCircle(cx, cy, radius, strokePaint)
        }
        drawFloatingDrops(canvas, w, h, p, env)
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.14f, 0.34f, false, cleanTf, isLightMode)
        drawCornerHudLock(canvas, w, h, cx, cy, p, isLightMode)
    }

    private fun drawMinimalBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val env = computeScrimAlpha(p)
        drawScrim(canvas, w, h, env * 0.75f)
        if (spec.ringCount > 0) {
            val rp = (p / 0.72f).coerceIn(0f, 1f)
            val radius = 32f * density + min(w, h) * 0.36f * DecelerateInterpolator(1.7f).getInterpolation(rp)
            strokePaint.strokeWidth = 1.4f * density
            strokePaint.color = ModeFxConstants.withAlpha(if (isLightMode) spec.primaryColor else spec.coreColor, sin(rp * PI).toFloat() * 0.72f)
            canvas.drawCircle(cx, cy, radius, strokePaint)
        }
        drawTitleWithExit(canvas, w, h, cx, cy, p, 0.12f, 0.28f, false, cleanTf, isLightMode)
    }

    private fun drawFloatingDrops(canvas: Canvas, w: Float, h: Float, p: Float, env: Float) {
        if (!spec.showParticles || spec.particleCount <= 0) return
        val cnt = min(20, spec.particleCount)
        val pSz = spec.particleSize.coerceIn(0.4f, 2.5f)
        for (i in 0 until cnt) {
            val delay = (i % 5) * 0.045f
            val lt = (p - delay) / 0.84f
            if (lt !in 0f..1f) continue
            val da = sin(lt * PI).toFloat().coerceIn(0f, 1f) * env
            val xRatio = ((i * 31 + 14) % 86 + 7) / 100f
            val dx = w * xRatio + sin(lt * 2.0 * PI + i).toFloat() * 10f * density
            val dy = h * (0.62f + (i % 3) * 0.08f) - (85f + (i % 4) * 18f) * density * lt
            val rr = (1.9f + (i % 3) * 0.5f) * density * pSz
            fillPaint.color = ModeFxConstants.withAlpha(spec.secondaryColor, da * 0.52f)
            canvas.drawCircle(dx, dy, rr * 1.9f, fillPaint)
            fillPaint.color = ModeFxConstants.withAlpha(spec.coreColor, da * 0.84f)
            canvas.drawCircle(dx, dy, rr * 0.72f, fillPaint)
        }
    }
}
