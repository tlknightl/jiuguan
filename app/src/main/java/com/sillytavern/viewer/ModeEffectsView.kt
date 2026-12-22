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
 * - MODE_PERF_RED：进入性能模式时的三段式机甲赤红爆发 + 控制台常驻扫描/流光/HUD/能量条
 * - MODE_ECO_GREEN：进入省电模式时的翠绿静谧涟漪微粒 + 低帧率柔光护栏
 * - EyeCareConfig：零开销纯色滤镜（暖黄 / 纸感 / 柔绿 / 夜柔）
 */
object ModeFxConstants {
    const val MODE_NONE = 0
    const val MODE_PERF_RED = 1
    const val MODE_ECO_GREEN = 2

    const val EYE_TONE_AMBER = 0
    const val EYE_TONE_PAPER = 1
    const val EYE_TONE_SAGE = 2
    const val EYE_TONE_NIGHT = 3

    fun toneLabel(tone: Int): String = when (tone) {
        EYE_TONE_PAPER -> "纸感"
        EYE_TONE_SAGE -> "柔绿"
        EYE_TONE_NIGHT -> "夜柔"
        else -> "暖黄"
    }

    fun computeEyeCareColor(enabled: Boolean, tone: Int, intensityPercent: Int): Int {
        if (!enabled) return Color.TRANSPARENT
        val clamped = intensityPercent.coerceIn(0, 100)
        if (clamped <= 0) return Color.TRANSPARENT
        val maxAlpha = if (tone == EYE_TONE_NIGHT) 0.52f else 0.40f
        val alpha = (clamped / 100f * maxAlpha * 255f).toInt().coerceIn(0, 255)
        return when (tone) {
            EYE_TONE_PAPER -> Color.argb(alpha, 240, 220, 178)
            EYE_TONE_SAGE -> Color.argb(alpha, 172, 228, 184)
            EYE_TONE_NIGHT -> Color.argb(alpha, 168, 102, 42)
            else -> Color.argb(alpha, 255, 192, 92)
        }
    }

    // 统一颜色常量（使用 Color.argb 避开无符号字面量问题）
    val RED_CORE = Color.argb(255, 255, 84, 112)
    val RED_BRIGHT = Color.argb(255, 255, 225, 230)
    val RED_MAIN = Color.argb(255, 239, 68, 68)
    val RED_SOFT = Color.argb(255, 248, 113, 113)
    val RED_LIGHT_INK = Color.argb(255, 185, 28, 28)

    val GREEN_MAIN = Color.argb(255, 16, 185, 129)
    val GREEN_SOFT = Color.argb(255, 110, 231, 183)
    val GREEN_DEEP = Color.argb(255, 5, 150, 105)
    val GREEN_MIST = Color.argb(255, 209, 250, 229)
}

/**
 * 标题栏旁的迷你斜切能量条（性能模式赤红流水灯 / 省电模式静谧绿呼吸点）。
 */
class ConsoleGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var mode = ModeFxConstants.MODE_NONE
    private var isDark = true
    private var running = false
    private val density = resources.displayMetrics.density
    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val barPath = Path()
    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!running || !isAttachedToWindow || visibility != VISIBLE) return
            invalidate()
            val interval = if (mode == ModeFxConstants.MODE_ECO_GREEN) 95L else 33L
            postDelayed(this, interval)
        }
    }

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun setState(newMode: Int, dark: Boolean) {
        val changed = mode != newMode || isDark != dark
        mode = newMode
        isDark = dark
        if (newMode == ModeFxConstants.MODE_NONE) {
            stop()
            visibility = GONE
            return
        }
        visibility = VISIBLE
        if (changed) {
            requestLayout()
        }
        if (isAttachedToWindow && (!running || changed)) {
            start()
        }
        invalidate()
    }

    fun start() {
        if (mode == ModeFxConstants.MODE_NONE || !isAttachedToWindow) return
        if (running) return
        running = true
        removeCallbacks(tickRunnable)
        post(tickRunnable)
    }

    fun stop() {
        running = false
        removeCallbacks(tickRunnable)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (mode != ModeFxConstants.MODE_NONE && visibility == VISIBLE) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = if (mode == ModeFxConstants.MODE_ECO_GREEN) (22f * density).toInt() else (36f * density).toInt()
        val h = (14f * density).toInt()
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(h, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (mode == ModeFxConstants.MODE_NONE) return
        val now = SystemClock.uptimeMillis()
        val cy = height * 0.5f

        if (mode == ModeFxConstants.MODE_PERF_RED) {
            val count = 6
            val bw = 3.2f * density
            val gap = 2.2f * density
            val skew = 2.2f * density
            val bh = 9f * density
            val top = cy - bh * 0.5f
            val baseColor = if (isDark) ModeFxConstants.RED_CORE else ModeFxConstants.RED_LIGHT_INK
            val startX = 2f * density
            for (i in 0 until count) {
                val phase = ((now - i * 130L) % 2600L + 2600L) % 2600L / 2600f
                val alphaFactor = when {
                    phase < 0.08f -> 0.22f + 0.78f * (phase / 0.08f)
                    phase < 0.30f -> 1f - 0.45f * ((phase - 0.08f) / 0.22f)
                    else -> (0.55f - 0.33f * ((phase - 0.30f) / 0.70f)).coerceAtLeast(0.22f)
                }
                barPaint.color = Color.argb(
                    (alphaFactor * 255f).toInt().coerceIn(0, 255),
                    Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)
                )
                val x = startX + i * (bw + gap)
                barPath.reset()
                barPath.moveTo(x + skew, top)
                barPath.lineTo(x + skew + bw, top)
                barPath.lineTo(x + bw, top + bh)
                barPath.lineTo(x, top + bh)
                barPath.close()
                canvas.drawPath(barPath, barPaint)
            }
        } else if (mode == ModeFxConstants.MODE_ECO_GREEN) {
            // 静谧绿：3 颗极慢呼吸的小光点
            val baseColor = if (isDark) ModeFxConstants.GREEN_SOFT else ModeFxConstants.GREEN_DEEP
            val r = 2.1f * density
            val gap = 6.5f * density
            val startX = 4f * density
            for (i in 0 until 3) {
                val wave = (sin(((now - i * 550L) / 4200.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
                val alpha = (0.28f + 0.62f * wave) * 255f
                barPaint.color = Color.argb(
                    alpha.toInt().coerceIn(0, 255),
                    Color.red(baseColor), Color.green(baseColor), Color.blue(baseColor)
                )
                canvas.drawCircle(startX + i * gap, cy, r * (0.85f + 0.2f * wave), barPaint)
            }
        }
    }
}

/**
 * 控制台底部卡片常驻氛围特效层（纯点击穿透、裁切到顶部圆角）：
 * - 性能模式：细密 CRT 赤红横纹 + 6.2s 扫光带 + 左右上升流光轨道与粒子 + 四角 HUD 呼吸角标
 * - 省电模式：超低帧率 (~12fps) 静谧翠绿顶部柔雾呼吸 + 纤细圆角护角 + 极缓上浮露珠光点
 */
class ConsoleAmbientFxView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var mode = ModeFxConstants.MODE_NONE
    private var isDark = true
    private var topRadiusPx = 0f
    private var running = false
    private val density = resources.displayMetrics.density

    private val clipPath = Path()
    private val clipRect = RectF()
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val scanlinePaint = Paint().apply { style = Paint.Style.FILL }

    private var cachedW = 0
    private var cachedH = 0
    private var cachedMode = -1
    private var scanBeamShader: Shader? = null
    private var sideBeamShader: Shader? = null
    private var ecoMistShader: Shader? = null

    private data class SideParticle(val delayMs: Long, val durMs: Long, val dxDp: Float, val dyRatio: Float, val side: Int)
    private data class EcoMote(val xRatio: Float, val delayMs: Long, val durMs: Long, val radiusDp: Float, val swayDp: Float)

    private val redSideParticles = listOf(
        SideParticle(600L, 7400L, 5f, 0.72f, 0),
        SideParticle(2800L, 6800L, 7f, 0.62f, 0),
        SideParticle(4900L, 7900L, 4f, 0.80f, 0),
        SideParticle(1100L, 7300L, -5f, 0.70f, 1),
        SideParticle(3400L, 6700L, -7f, 0.60f, 1),
        SideParticle(5400L, 7800L, -4f, 0.78f, 1)
    )

    private val ecoMotes = listOf(
        EcoMote(0.14f, 0L, 9500L, 2.2f, 8f),
        EcoMote(0.32f, 2400L, 11200L, 1.8f, 6f),
        EcoMote(0.68f, 1100L, 10200L, 2.0f, 9f),
        EcoMote(0.86f, 4300L, 12000L, 1.6f, 7f)
    )

    private val frameRunnable = object : Runnable {
        override fun run() {
            if (!running || !isAttachedToWindow || visibility != VISIBLE) return
            invalidate()
            // 性能模式维持流畅扫光 (~30fps 省 GPU 又不卡顿)；省电模式大幅降频至 ~12fps
            val delay = if (mode == ModeFxConstants.MODE_ECO_GREEN) 84L else 32L
            postDelayed(this, delay)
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

    fun setState(newMode: Int, dark: Boolean) {
        val changed = mode != newMode || isDark != dark
        mode = newMode
        isDark = dark
        cachedMode = -1
        if (newMode == ModeFxConstants.MODE_NONE) {
            stop()
            visibility = GONE
            return
        }
        visibility = VISIBLE
        if (changed) {
            rebuildShaders(width, height)
        }
        if (isAttachedToWindow) start()
        invalidate()
    }

    fun start() {
        if (mode == ModeFxConstants.MODE_NONE || !isAttachedToWindow) return
        if (running) return
        running = true
        removeCallbacks(frameRunnable)
        post(frameRunnable)
    }

    fun stop() {
        running = false
        removeCallbacks(frameRunnable)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (mode != ModeFxConstants.MODE_NONE && visibility == VISIBLE) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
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
        if (w <= 0 || h <= 0) return
        cachedW = w
        cachedH = h
        cachedMode = mode
        if (mode == ModeFxConstants.MODE_PERF_RED) {
            val beamH = (h * 0.22f).coerceAtLeast(48f * density)
            val tailAlpha = if (isDark) 32 else 16
            val edgeAlpha = if (isDark) 128 else 72
            scanBeamShader = LinearGradient(
                0f, 0f, 0f, beamH,
                intArrayOf(
                    Color.argb(0, 239, 68, 68),
                    Color.argb(tailAlpha, 239, 68, 68),
                    Color.argb(edgeAlpha, 255, 130, 140),
                    Color.argb(0, 255, 225, 230)
                ),
                floatArrayOf(0f, 0.7f, 0.96f, 1f),
                Shader.TileMode.CLAMP
            )
            val sideH = (h * 0.34f).coerceAtLeast(80f * density)
            sideBeamShader = LinearGradient(
                0f, sideH, 0f, 0f,
                intArrayOf(
                    Color.argb(0, 255, 84, 112),
                    Color.argb(if (isDark) 210 else 140, 255, 84, 112),
                    Color.argb(if (isDark) 245 else 185, 255, 225, 230),
                    Color.argb(0, 255, 225, 230)
                ),
                floatArrayOf(0f, 0.65f, 0.95f, 1f),
                Shader.TileMode.CLAMP
            )
            ecoMistShader = null
        } else if (mode == ModeFxConstants.MODE_ECO_GREEN) {
            val mistH = (h * 0.32f).coerceAtLeast(90f * density)
            ecoMistShader = LinearGradient(
                0f, 0f, 0f, mistH,
                intArrayOf(
                    Color.argb(if (isDark) 38 else 30, 16, 185, 129),
                    Color.argb(if (isDark) 14 else 12, 110, 231, 183),
                    Color.argb(0, 16, 185, 129)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            scanBeamShader = null
            sideBeamShader = null
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (mode == ModeFxConstants.MODE_NONE || width <= 0 || height <= 0) return
        if (cachedMode != mode || cachedW != width || cachedH != height) {
            rebuildShaders(width, height)
        }
        val now = SystemClock.uptimeMillis()
        val w = width.toFloat()
        val h = height.toFloat()

        val save = canvas.save()
        canvas.clipPath(clipPath)

        if (mode == ModeFxConstants.MODE_PERF_RED) {
            drawPerfRedAmbient(canvas, w, h, now)
        } else if (mode == ModeFxConstants.MODE_ECO_GREEN) {
            drawEcoGreenAmbient(canvas, w, h, now)
        }

        canvas.restoreToCount(save)
    }

    private fun drawPerfRedAmbient(canvas: Canvas, w: Float, h: Float, now: Long) {
        // 1. 极细 CRT 赤红横纹（浅色底大幅降低不透明度保持通透）
        val step = (4f * density).coerceAtLeast(4f)
        scanlinePaint.color = if (isDark) Color.argb(13, 239, 68, 68) else Color.argb(8, 220, 38, 38)
        var y = 0f
        while (y < h) {
            canvas.drawRect(0f, y, w, y + density, scanlinePaint)
            y += step
        }

        // 2. 顶部红色发光描边 + 四边微弱内红晕
        strokePaint.color = Color.argb(if (isDark) 135 else 110, 239, 68, 68)
        strokePaint.strokeWidth = 1.6f * density
        canvas.drawPath(clipPath, strokePaint)

        // 3. 扫光带（6.2s 周期：前 2.2s 从上往下扫过，后 4.0s 静默休息）
        val scanP = (now % 6200L) / 6200f
        if (scanP < 0.355f && scanBeamShader != null) {
            val beamH = (h * 0.22f).coerceAtLeast(48f * density)
            val norm = scanP / 0.355f
            val dy = -beamH + (h + beamH * 1.15f) * norm
            val s = canvas.save()
            canvas.translate(0f, dy)
            fillPaint.shader = scanBeamShader
            fillPaint.alpha = 255
            canvas.drawRect(0f, 0f, w, beamH, fillPaint)
            fillPaint.shader = null
            canvas.restoreToCount(s)
        }

        // 4. 左右上升 GN 风格流光轨道 + 稀疏粒子
        val railInset = 2.5f * density
        val dashH = 14f * density
        val dashGap = 12f * density
        fillPaint.shader = null
        fillPaint.color = Color.argb(if (isDark) 78 else 56, 239, 68, 68)
        var ry = 16f * density
        while (ry < h - 8f * density) {
            canvas.drawRect(railInset, ry, railInset + 1.5f * density, ry + dashH, fillPaint)
            canvas.drawRect(w - railInset - 1.5f * density, ry, w - railInset, ry + dashH, fillPaint)
            ry += dashH + dashGap
        }

        val flowP = (now % 8000L) / 8000f
        if (flowP < 0.78f && sideBeamShader != null) {
            val sideH = (h * 0.34f).coerceAtLeast(80f * density)
            val moveNorm = flowP / 0.78f
            val beamAlpha = when {
                flowP < 0.10f -> flowP / 0.10f
                flowP < 0.62f -> 1f
                else -> (0.78f - flowP) / 0.16f
            }.coerceIn(0f, 1f)
            val by = h - (h + sideH) * moveNorm
            val sb = canvas.save()
            canvas.translate(0f, by)
            fillPaint.shader = sideBeamShader
            fillPaint.alpha = (beamAlpha * 255f).toInt()
            canvas.drawRect(railInset - 0.5f * density, 0f, railInset + 2.2f * density, sideH, fillPaint)
            canvas.drawRect(w - railInset - 2.2f * density, 0f, w - railInset + 0.5f * density, sideH, fillPaint)
            fillPaint.shader = null
            fillPaint.alpha = 255
            canvas.restoreToCount(sb)
        }

        // 上升微粒（左右各 3 颗，极轻量）
        for (p in redSideParticles) {
            val localMs = (now + p.delayMs) % p.durMs
            val t = localMs.toFloat() / p.durMs.toFloat()
            val alpha = when {
                t < 0.15f -> t / 0.15f
                else -> 1f - (t - 0.15f) / 0.85f
            }.coerceIn(0f, 1f)
            val baseX = if (p.side == 0) railInset + 2f * density else w - railInset - 2f * density
            val px = baseX + p.dxDp * density * t
            val py = h - h * p.dyRatio * t
            val pr = (1.6f + 0.8f * (1f - t)) * density
            fillPaint.color = Color.argb((alpha * 220f).toInt(), 255, 110, 130)
            canvas.drawCircle(px, py, pr, fillPaint)
            fillPaint.color = Color.argb((alpha * 240f).toInt(), 255, 228, 232)
            canvas.drawCircle(px, py, pr * 0.45f, fillPaint)
        }

        // 5. 四角呼吸 L 型 HUD 角标（3.2s 呼吸）
        val breath = (sin((now / 3200.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
        val hudAlpha = ((0.38f + 0.52f * breath) * 255f).toInt()
        strokePaint.color = Color.argb(hudAlpha, if (isDark) 248 else 220, if (isDark) 113 else 38, if (isDark) 113 else 38)
        strokePaint.strokeWidth = 2f * density
        drawCornerBrackets(canvas, w, h, 8f * density, 15f * density, strokePaint)
    }

    private fun drawEcoGreenAmbient(canvas: Canvas, w: Float, h: Float, now: Long) {
        // 1. 极缓呼吸的顶部翠绿柔雾（6.4s 周期）
        val breath = (sin((now / 6400.0) * 2.0 * PI) * 0.5 + 0.5).toFloat()
        if (ecoMistShader != null) {
            val mistH = (h * 0.32f).coerceAtLeast(90f * density)
            fillPaint.shader = ecoMistShader
            fillPaint.alpha = ((0.45f + 0.55f * breath) * 255f).toInt()
            canvas.drawRect(0f, 0f, w, mistH, fillPaint)
            fillPaint.shader = null
            fillPaint.alpha = 255
        }

        // 2. 柔润翡翠顶边细线
        strokePaint.color = Color.argb(
            ((if (isDark) 90 else 75) + (35 * breath).toInt()).coerceIn(0, 255),
            16, 185, 129
        )
        strokePaint.strokeWidth = 1.3f * density
        canvas.drawPath(clipPath, strokePaint)

        // 3. 极少数缓缓上浮的静谧露珠光点
        for (m in ecoMotes) {
            val t = ((now + m.delayMs) % m.durMs).toFloat() / m.durMs.toFloat()
            val a = sin(t * PI).toFloat().coerceIn(0f, 1f)
            val px = w * m.xRatio + sin(t * 2f * PI).toFloat() * m.swayDp * density
            val py = h * (0.94f - 0.80f * t)
            val r = m.radiusDp * density
            fillPaint.color = Color.argb((a * (if (isDark) 95 else 70)).toInt(), 110, 231, 183)
            canvas.drawCircle(px, py, r * 1.9f, fillPaint)
            fillPaint.color = Color.argb((a * (if (isDark) 155 else 120)).toInt(), 209, 250, 229)
            canvas.drawCircle(px, py, r * 0.72f, fillPaint)
        }

        // 4. 极简圆润微角标（低亮度呼吸，安静不抢眼）
        strokePaint.color = Color.argb(
            ((0.26f + 0.30f * breath) * 255f).toInt(),
            if (isDark) 110 else 5,
            if (isDark) 231 else 150,
            if (isDark) 183 else 105
        )
        strokePaint.strokeWidth = 1.4f * density
        drawCornerBrackets(canvas, w, h, 10f * density, 10f * density, strokePaint)
    }

    private fun drawCornerBrackets(
        canvas: Canvas,
        w: Float,
        h: Float,
        pad: Float,
        len: Float,
        paint: Paint
    ) {
        val topPad = pad + 4f * density
        // TL
        canvas.drawLine(pad, topPad, pad + len, topPad, paint)
        canvas.drawLine(pad, topPad, pad, topPad + len, paint)
        // TR
        canvas.drawLine(w - pad, topPad, w - pad - len, topPad, paint)
        canvas.drawLine(w - pad, topPad, w - pad, topPad + len, paint)
        // BL
        canvas.drawLine(pad, h - pad, pad + len, h - pad, paint)
        canvas.drawLine(pad, h - pad, pad, h - pad - len, paint)
        // BR
        canvas.drawLine(w - pad, h - pad, w - pad - len, h - pad, paint)
        canvas.drawLine(w - pad, h - pad, w - pad, h - pad - len, paint)
    }
}

/**
 * 一次性全屏/全窗口切换爆发特效（挂在当前顶层 decorView 上，完全点击穿透，播完自动移除）：
 * - 性能模式（赤红，2.4s）：暗红幕布（浅色底同样醒目）→ 三行读数与12格斜切输出表充能 →
 *   中心闪光 + 双冲击波环 + 速度线 + 14 粒子 + 淡网格 + 四角锁定 →
 *   OVERDRIVE 大字砸入 + 红白双切片残像错位 + 「信号切断」收尾
 * - 省电模式（翠绿，1.9s）：柔和薄雾光晕 → 双层静谧水波涟漪 + 8 颗缓升光点 →
 *   居中展开细线与 ECO MODE 淡入淡出
 */
class ModeBurstOverlayView(
    context: Context,
    private val mode: Int,
    private val isLightMode: Boolean,
    private val onFinished: (() -> Unit)? = null
) : View(context) {

    private val density = resources.displayMetrics.density
    private val spScale = resources.displayMetrics.scaledDensity
    private var progress = 0f
    private var animator: ValueAnimator? = null
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.MONOSPACE
    }
    private val titleTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD_ITALIC)
    private val ecoTitleTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    private val barPath = Path()
    private val gridClipPath = Path()

    // 与参考脚本相同的 14 颗放射粒子坐标（按 dp 缩放）
    private data class BurstParticle(val dxDp: Float, val dyDp: Float, val delaySec: Float)
    private data class SpeedLine(val yRatio: Float, val delaySec: Float, val rev: Boolean)
    private data class EcoDrop(val xRatio: Float, val yStartRatio: Float, val riseDp: Float, val rDp: Float, val delay: Float)

    private val redParticles = listOf(
        BurstParticle(147f, 24f, 0.00f),
        BurstParticle(155f, 94f, 0.04f),
        BurstParticle(109f, 171f, 0.08f),
        BurstParticle(4f, 120f, 0.12f),
        BurstParticle(-80f, 142f, 0.00f),
        BurstParticle(-184f, 123f, 0.04f),
        BurstParticle(-145f, 30f, 0.08f),
        BurstParticle(-191f, -31f, 0.12f),
        BurstParticle(-191f, -116f, 0.00f),
        BurstParticle(-68f, -107f, 0.04f),
        BurstParticle(-5f, -156f, 0.08f),
        BurstParticle(99f, -175f, 0.12f),
        BurstParticle(115f, -77f, 0.00f),
        BurstParticle(189f, -38f, 0.04f)
    )

    private val speedLines = listOf(
        SpeedLine(0.20f, 0.05f, false),
        SpeedLine(0.32f, 0.12f, true),
        SpeedLine(0.44f, 0.00f, false),
        SpeedLine(0.56f, 0.18f, true),
        SpeedLine(0.68f, 0.08f, false),
        SpeedLine(0.80f, 0.15f, true)
    )

    private val ecoDrops = listOf(
        EcoDrop(0.18f, 0.72f, 110f, 2.8f, 0.02f),
        EcoDrop(0.29f, 0.64f, 95f, 2.0f, 0.12f),
        EcoDrop(0.38f, 0.78f, 130f, 3.1f, 0.06f),
        EcoDrop(0.48f, 0.58f, 88f, 2.2f, 0.18f),
        EcoDrop(0.58f, 0.76f, 122f, 2.6f, 0.08f),
        EcoDrop(0.67f, 0.62f, 100f, 1.9f, 0.15f),
        EcoDrop(0.76f, 0.74f, 118f, 3.0f, 0.04f),
        EcoDrop(0.85f, 0.66f, 92f, 2.2f, 0.10f)
    )

    private var cachedBgW = 0
    private var cachedBgH = 0
    private var scrimShader: Shader? = null
    private var flashShader: Shader? = null
    private var bannerShader: Shader? = null
    private var ecoAuraShader: Shader? = null

    init {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun startBurst() {
        cancel()
        val durationMs = if (mode == ModeFxConstants.MODE_PERF_RED) 2400L else 1900L
        runCatching { performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY) }
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = durationMs
            interpolator = LinearInterpolator()
            addUpdateListener { va ->
                progress = va.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    cleanupAndFinish()
                }
                override fun onAnimationCancel(animation: Animator) {
                    cleanupAndFinish()
                }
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
        if (cachedBgW == iw && cachedBgH == ih && (scrimShader != null || ecoAuraShader != null)) return
        cachedBgW = iw
        cachedBgH = ih
        val cx = w * 0.5f
        val cy = h * 0.5f
        val rad = maxOf(w, h) * 0.68f
        if (mode == ModeFxConstants.MODE_PERF_RED) {
            // 浅色模式下叠加更扎实的暗红幕布，深色模式下做电影感暗角聚光
            val innerColor = if (isLightMode) Color.argb(196, 45, 6, 12) else Color.argb(120, 32, 4, 8)
            val outerColor = if (isLightMode) Color.argb(218, 14, 5, 8) else Color.argb(176, 6, 2, 4)
            scrimShader = RadialGradient(cx, cy, rad, innerColor, outerColor, Shader.TileMode.CLAMP)
            flashShader = RadialGradient(
                cx, cy, min(w, h) * 0.72f,
                intArrayOf(
                    Color.argb(115, 255, 165, 175),
                    Color.argb(72, 239, 68, 68),
                    Color.argb(24, 239, 68, 68),
                    Color.argb(0, 239, 68, 68)
                ),
                floatArrayOf(0f, 0.36f, 0.62f, 1f),
                Shader.TileMode.CLAMP
            )
            bannerShader = LinearGradient(
                -cx, 0f, cx, 0f,
                intArrayOf(
                    Color.argb(0, 6, 3, 5),
                    Color.argb(150, 6, 3, 5),
                    Color.argb(150, 6, 3, 5),
                    Color.argb(0, 6, 3, 5)
                ),
                floatArrayOf(0f, 0.16f, 0.84f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            val auraInner = if (isLightMode) Color.argb(165, 230, 248, 240) else Color.argb(105, 8, 42, 32)
            val auraOuter = if (isLightMode) Color.argb(95, 212, 238, 228) else Color.argb(115, 4, 18, 15)
            scrimShader = RadialGradient(cx, cy, rad, auraInner, auraOuter, Shader.TileMode.CLAMP)
            ecoAuraShader = RadialGradient(
                cx, cy, min(w, h) * 0.56f,
                intArrayOf(
                    Color.argb(if (isLightMode) 90 else 86, 110, 231, 183),
                    Color.argb(if (isLightMode) 48 else 42, 16, 185, 129),
                    Color.argb(0, 16, 185, 129)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        ensureShaders(w, h)

        if (mode == ModeFxConstants.MODE_PERF_RED) {
            drawRedMechBurst(canvas, w, h, progress)
        } else {
            drawGreenEcoBurst(canvas, w, h, progress)
        }
    }

    private fun drawRedMechBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val tSec = p * 2.4f
        val cx = w * 0.5f
        val cy = h * 0.47f

        // 0. 幕布（浅色模式强化对比，0..6% 迅速压暗，84% 后退场）
        val scrimAlpha = when {
            p < 0.06f -> p / 0.06f
            p < 0.84f -> 1f
            else -> ((1f - p) / 0.16f).coerceIn(0f, 1f)
        }
        fillPaint.shader = scrimShader
        fillPaint.alpha = (scrimAlpha * 255f).toInt()
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255

        // 1. 六角/斜线能量网格（0.50s..2.00s，轻量化斜线）
        if (tSec in 0.50f..2.00f) {
            val gp = (tSec - 0.50f) / 1.50f
            val ga = if (gp < 0.18f) gp / 0.18f else 1f - (gp - 0.18f) / 0.82f
            val gridScale = 1.10f - 0.10f * gp
            val gs = canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(gridScale, gridScale)
            val radLimit = min(w, h) * 0.44f
            gridClipPath.reset()
            gridClipPath.addCircle(0f, 0f, radLimit, Path.Direction.CW)
            canvas.clipPath(gridClipPath)
            strokePaint.strokeWidth = density
            strokePaint.color = Color.argb((ga * 46f).toInt().coerceIn(0, 255), 255, 90, 100)
            val step = 28f * density
            var d = -radLimit * 2f
            while (d <= radLimit * 2f) {
                canvas.drawLine(d - radLimit, -radLimit, d + radLimit, radLimit, strokePaint)
                canvas.drawLine(d + radLimit, -radLimit, d - radLimit, radLimit, strokePaint)
                d += step
            }
            canvas.restoreToCount(gs)
        }

        // 2. 四周红光频闪框（0.52s..1.82s）
        if (tSec in 0.52f..1.82f) {
            val tp = (tSec - 0.52f) / 1.30f
            val ta = when {
                tp < 0.08f -> tp / 0.08f
                tp < 0.20f -> 1f - 0.65f * ((tp - 0.08f) / 0.12f)
                tp < 0.30f -> 0.35f + 0.55f * ((tp - 0.20f) / 0.10f)
                tp < 0.60f -> 0.90f - 0.45f * ((tp - 0.30f) / 0.30f)
                else -> (0.45f * (1f - (tp - 0.60f) / 0.40f)).coerceAtLeast(0f)
            }
            strokePaint.strokeWidth = 3f * density
            strokePaint.color = Color.argb((ta * 235f).toInt(), 255, 80, 96)
            canvas.drawRect(1.5f * density, 1.5f * density, w - 1.5f * density, h - 1.5f * density, strokePaint)
            strokePaint.strokeWidth = 18f * density
            strokePaint.color = Color.argb((ta * 64f).toInt(), 239, 68, 68)
            canvas.drawRect(0f, 0f, w, h, strokePaint)
        }

        // 3. 中心径向闪光（0.55s..1.65s）
        if (tSec in 0.55f..1.65f) {
            val fp = (tSec - 0.55f) / 1.10f
            val fa = when {
                fp < 0.08f -> fp / 0.08f
                fp < 0.30f -> 1f - 0.55f * ((fp - 0.08f) / 0.22f)
                else -> 0.45f * (1f - (fp - 0.30f) / 0.70f)
            }.coerceIn(0f, 1f)
            fillPaint.shader = flashShader
            fillPaint.alpha = (fa * 255f).toInt()
            canvas.drawRect(0f, 0f, w, h, fillPaint)
            fillPaint.shader = null
            fillPaint.alpha = 255
        }

        // 4. 双层冲击波圆环（0.55s / 0.71s）
        drawShockRing(canvas, cx, cy, tSec - 0.55f, 0.90f)
        drawShockRing(canvas, cx, cy, tSec - 0.71f, 0.90f)

        // 5. 6 条左右对穿速度线（0.55s 起）
        for (line in speedLines) {
            val lt = (tSec - (0.55f + line.delaySec)) / 0.55f
            if (lt !in 0f..1f) continue
            val la = if (lt < 0.20f) lt / 0.20f else 1f - (lt - 0.20f) / 0.80f
            val lw = w * 0.42f
            val ly = h * line.yRatio
            val lx = if (!line.rev) {
                -lw + (w + lw * 1.3f) * lt
            } else {
                w - (w + lw * 1.3f) * lt
            }
            val grad = if (!line.rev) {
                LinearGradient(
                    lx, ly, lx + lw, ly,
                    intArrayOf(
                        Color.argb(0, 255, 150, 150),
                        Color.argb((la * 235f).toInt(), 255, 175, 182),
                        Color.argb(0, 255, 225, 230)
                    ),
                    floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP
                )
            } else {
                LinearGradient(
                    lx + lw, ly, lx, ly,
                    intArrayOf(
                        Color.argb(0, 255, 150, 150),
                        Color.argb((la * 235f).toInt(), 255, 175, 182),
                        Color.argb(0, 255, 225, 230)
                    ),
                    floatArrayOf(0f, 0.72f, 1f), Shader.TileMode.CLAMP
                )
            }
            fillPaint.shader = grad
            fillPaint.alpha = 255
            canvas.drawRect(lx, ly - 0.85f * density, lx + lw, ly + 0.85f * density, fillPaint)
            fillPaint.shader = null
        }

        // 6. 14 颗放射红白粒子（0.55s 起）
        val pScale = (min(w, h) / (380f * density)).coerceIn(0.75f, 1.35f)
        for (pt in redParticles) {
            val lt = (tSec - (0.55f + pt.delaySec)) / 1.15f
            if (lt !in 0f..1f) continue
            val ease = 1f - (1f - lt) * (1f - lt) * (1f - lt)
            val pa = if (lt < 0.12f) lt / 0.12f else 1f - (lt - 0.12f) / 0.88f
            val px = cx + pt.dxDp * density * pScale * ease
            val py = cy + pt.dyDp * density * pScale * ease
            val pr = (3.4f * (1.15f - 0.85f * lt)).coerceAtLeast(0.8f) * density
            fillPaint.color = Color.argb((pa * 215f).toInt(), 255, 84, 112)
            canvas.drawCircle(px, py, pr * 1.6f, fillPaint)
            fillPaint.color = Color.argb((pa * 245f).toInt(), 255, 225, 230)
            canvas.drawCircle(px, py, pr * 0.72f, fillPaint)
        }

        // 7. 阶段① 系统读数 + 12 格斜切输出表（0..2.2s）
        if (p < 0.94f) {
            val sysAlpha = if (p < 0.80f) 1f else ((0.94f - p) / 0.14f).coerceIn(0f, 1f)
            val topY = cy - 92f * density
            monoPaint.textSize = 10.5f * spScale
            monoPaint.isFakeBoldText = true

            // l1
            val l1a = if (tSec < 0.18f) (if (tSec > 0.08f) 1f else 0.4f) else 1f
            monoPaint.color = Color.argb((sysAlpha * l1a * 245f).toInt(), 252, 165, 165)
            canvas.drawText("▶ LIMITER RELEASE", cx, topY, monoPaint)

            // l2: 输出标签 + 12 格斜切红条 + 300%
            if (tSec >= 0.12f) {
                val rowY = topY + 18f * density
                val barW = 5.5f * density
                val barGap = 2.5f * density
                val skew = 2.8f * density
                val totalBarsW = 12 * barW + 11 * barGap
                val startBarX = cx - totalBarsW * 0.5f + 12f * density
                monoPaint.textAlign = Paint.Align.RIGHT
                monoPaint.color = Color.argb((sysAlpha * 240f).toInt(), 254, 202, 202)
                canvas.drawText("OUTPUT", startBarX - 10f * density, rowY, monoPaint)

                for (i in 0 until 12) {
                    val segStart = 0.16f + i * 0.035f
                    val segLit = ((tSec - segStart) / 0.08f).coerceIn(0f, 1f)
                    val segAlpha = (0.12f + 0.88f * segLit) * sysAlpha
                    val bx = startBarX + i * (barW + barGap)
                    val bt = rowY - 9f * density
                    val bb = rowY + 0.5f * density
                    fillPaint.color = Color.argb((segAlpha * 255f).toInt(), 255, 84, 112)
                    barPath.reset()
                    barPath.moveTo(bx + skew, bt)
                    barPath.lineTo(bx + skew + barW, bt)
                    barPath.lineTo(bx + barW, bb)
                    barPath.lineTo(bx, bb)
                    barPath.close()
                    canvas.drawPath(barPath, fillPaint)
                }

                // 300% 闪烁
                val pctA = if (tSec < 0.58f) {
                    0.28f
                } else {
                    val pp = ((tSec - 0.58f) / 0.50f).coerceIn(0f, 1f)
                    if (pp < 0.25f || (pp in 0.50f..0.75f)) 1f else 0.35f
                }
                monoPaint.textAlign = Paint.Align.LEFT
                monoPaint.color = Color.argb((sysAlpha * pctA * 255f).toInt(), 255, 255, 255)
                canvas.drawText("300%", startBarX + totalBarsW + 9f * density, rowY, monoPaint)
                monoPaint.textAlign = Paint.Align.CENTER
            }

            // l3
            if (tSec >= 0.56f) {
                monoPaint.color = Color.argb((sysAlpha * 245f).toInt(), 255, 255, 255)
                canvas.drawText("PERFORMANCE ··· ENGAGED", cx, topY + 34f * density, monoPaint)
            }
        }

        // 8. 阶段③ 主标题横幅砸入 + 红白双切片残像 + 「信号切断」收尾
        if (p in 0.24f..0.97f) {
            var titleAlpha = 1f
            var titleScaleX = 1f
            var titleScaleY = 1f
            var titleShiftX = 0f
            var titleSkew = 0f
            when {
                p < 0.29f -> {
                    val k = (p - 0.24f) / 0.05f
                    titleAlpha = k
                    titleScaleX = 1.50f - 0.53f * k
                    titleScaleY = titleScaleX
                }
                p < 0.33f -> {
                    val k = (p - 0.29f) / 0.04f
                    titleScaleX = 0.97f + 0.04f * k
                    titleScaleY = titleScaleX
                }
                p < 0.36f -> {
                    val k = (p - 0.33f) / 0.03f
                    titleScaleX = 1.01f - 0.01f * k
                    titleScaleY = titleScaleX
                }
                p < 0.84f -> {
                    // 高频微抖（0.64s..1.44s）
                    if (tSec in 0.64f..1.44f) {
                        val sp = (tSec - 0.64f) / 0.80f
                        val mag = (1f - sp) * 2.2f * density
                        titleShiftX = if (((sp * 16f).toInt() and 1) == 0) -mag else mag
                    }
                }
                else -> {
                    // 信号切断式撕裂闪烁收尾（84%..96.5%）
                    when {
                        p < 0.865f -> { titleShiftX = 7f * density; titleSkew = -0.14f }
                        p < 0.885f -> { titleShiftX = -9f * density; titleAlpha = 0.92f }
                        p < 0.895f -> { titleAlpha = 0.20f }
                        p < 0.915f -> { titleShiftX = 4f * density; titleScaleY = 0.88f }
                        p < 0.930f -> { titleShiftX = -4f * density }
                        p < 0.942f -> { titleAlpha = 0f }
                        p < 0.960f -> { titleAlpha = 0.88f; titleShiftX = 12f * density; titleScaleY = 0.55f }
                        else -> { titleAlpha = 0f }
                    }
                }
            }

            if (titleAlpha > 0.01f) {
                val ts = canvas.save()
                canvas.translate(cx + titleShiftX, cy)
                canvas.scale(titleScaleX, titleScaleY)
                if (titleSkew != 0f) canvas.skew(titleSkew, 0f)

                val bandHalfH = 42f * density
                // 横幅暗底 + 上下细红渐隐分割线
                fillPaint.shader = bannerShader
                fillPaint.alpha = (titleAlpha * 245f).toInt()
                canvas.drawRect(-cx - 24f * density, -bandHalfH, cx + 24f * density, bandHalfH, fillPaint)
                fillPaint.shader = null
                val lineGrad = LinearGradient(
                    -w * 0.45f, 0f, w * 0.45f, 0f,
                    intArrayOf(
                        Color.argb(0, 255, 90, 100),
                        Color.argb((titleAlpha * 225f).toInt(), 255, 90, 100),
                        Color.argb((titleAlpha * 225f).toInt(), 255, 90, 100),
                        Color.argb(0, 255, 90, 100)
                    ),
                    floatArrayOf(0f, 0.22f, 0.78f, 1f),
                    Shader.TileMode.CLAMP
                )
                fillPaint.shader = lineGrad
                fillPaint.alpha = 255
                canvas.drawRect(-w * 0.45f, -bandHalfH, w * 0.45f, -bandHalfH + 1.3f * density, fillPaint)
                canvas.drawRect(-w * 0.45f, bandHalfH - 1.3f * density, w * 0.45f, bandHalfH, fillPaint)
                fillPaint.shader = null

                val heroSize = (if (w < 380f * density) 32f else 40f) * spScale
                val heroText = "OVERDRIVE"
                textPaint.typeface = titleTypeface
                textPaint.textSize = heroSize
                textPaint.letterSpacing = 0.12f
                val heroY = -2f * density

                // 外层红晕底字（低开销双叠影代替 BlurMaskFilter）
                textPaint.color = Color.argb((titleAlpha * 115f).toInt(), 239, 68, 68)
                canvas.drawText(heroText, 0f, heroY + 2f * density, textPaint)
                // 主体白字
                textPaint.color = Color.argb((titleAlpha * 255f).toInt(), 255, 255, 255)
                canvas.drawText(heroText, 0f, heroY, textPaint)

                // 红白双切片残像（与主字同一时钟，绝不卡死）
                val sliceOffA = computeSliceOffsetA(p)
                val sliceOffB = computeSliceOffsetB(p)
                if (sliceOffA.alpha > 0.01f) {
                    val sa = canvas.save()
                    canvas.clipRect(-w * 0.5f, heroY - heroSize * 0.76f, w * 0.5f, heroY - heroSize * 0.34f)
                    textPaint.color = Color.argb((sliceOffA.alpha * 255f).toInt(), 255, 84, 112)
                    canvas.drawText(heroText, sliceOffA.dx * density, heroY, textPaint)
                    canvas.restoreToCount(sa)
                }
                if (sliceOffB.alpha > 0.01f) {
                    val sb = canvas.save()
                    canvas.clipRect(-w * 0.5f, heroY - heroSize * 0.32f, w * 0.5f, heroY + heroSize * 0.04f)
                    textPaint.color = Color.argb((sliceOffB.alpha * 255f).toInt(), 255, 255, 255)
                    canvas.drawText(heroText, sliceOffB.dx * density, heroY, textPaint)
                    canvas.restoreToCount(sb)
                }

                // 副标题
                val subAlpha = when {
                    p < 0.30f -> 0f
                    p < 0.38f -> (p - 0.30f) / 0.08f
                    p < 0.88f -> 1f
                    else -> ((1f - p) / 0.12f).coerceIn(0f, 1f)
                }
                textPaint.letterSpacing = 0.28f
                textPaint.textSize = 10.5f * spScale
                textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                textPaint.color = Color.argb((subAlpha * 245f).toInt(), 255, 228, 230)
                canvas.drawText("MAX OUTPUT · 300%", 0f, 22f * density, textPaint)
                textPaint.letterSpacing = 0f

                canvas.restoreToCount(ts)
            }
        }

        // 9. 四角 HUD 角标外侧锁定回位（0.70s..1.25s）
        if (tSec >= 0.70f && p < 0.94f) {
            val lp = ((tSec - 0.70f) / 0.55f).coerceIn(0f, 1f)
            val lockScale = when {
                lp < 0.70f -> 1.60f - 0.68f * (lp / 0.70f)
                else -> 0.92f + 0.08f * ((lp - 0.70f) / 0.30f)
            }
            val lockAlpha = if (p > 0.84f) (0.94f - p) / 0.10f else min(1f, lp / 0.45f)
            val hs = canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(lockScale, lockScale)
            strokePaint.strokeWidth = 2.2f * density
            strokePaint.color = Color.argb((lockAlpha.coerceIn(0f, 1f) * 235f).toInt(), 248, 113, 113)
            val hw = w * 0.44f
            val hh = h * 0.42f
            val bl = 20f * density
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
    }

    private fun drawShockRing(canvas: Canvas, cx: Float, cy: Float, elapsedSec: Float, durSec: Float) {
        if (elapsedSec !in 0f..durSec) return
        val k = elapsedSec / durSec
        val eased = 1f - (1f - k) * (1f - k) * (1f - k)
        val radius = 60f * density * (0.15f + 6.35f * eased)
        val alpha = ((1f - k) * 230f).toInt().coerceIn(0, 255)
        strokePaint.strokeWidth = 2.2f * density
        strokePaint.color = Color.argb(alpha, 255, 150, 155)
        canvas.drawCircle(cx, cy, radius, strokePaint)
        strokePaint.strokeWidth = 6f * density
        strokePaint.color = Color.argb((alpha * 0.30f).toInt(), 255, 70, 100)
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }

    private data class SliceState(val alpha: Float, val dx: Float)

    private fun computeSliceOffsetA(p: Float): SliceState = when {
        p < 0.258f -> SliceState(0f, 0f)
        p < 0.311f -> SliceState(0.88f, -10f)
        p < 0.363f -> SliceState(0.82f, 8f)
        p < 0.416f -> SliceState(0.75f, -6f)
        p < 0.468f -> SliceState(0.60f, 4f)
        p < 0.560f -> SliceState(0.32f, -3f)
        p < 0.842f -> SliceState(0f, 0f)
        p < 0.877f -> SliceState(0.95f, -16f)
        p < 0.912f -> SliceState(0.92f, 14f)
        p < 0.948f -> SliceState(0.75f, -22f)
        p < 0.968f -> SliceState(0.85f, 9f)
        else -> SliceState(0f, 0f)
    }

    private fun computeSliceOffsetB(p: Float): SliceState = when {
        p < 0.275f -> SliceState(0f, 0f)
        p < 0.328f -> SliceState(0.80f, 8f)
        p < 0.380f -> SliceState(0.72f, -7f)
        p < 0.433f -> SliceState(0.62f, 5f)
        p < 0.485f -> SliceState(0.45f, -4f)
        p < 0.580f -> SliceState(0.24f, 2f)
        p < 0.842f -> SliceState(0f, 0f)
        p < 0.877f -> SliceState(0.85f, 14f)
        p < 0.912f -> SliceState(0.85f, -18f)
        p < 0.948f -> SliceState(0.90f, 10f)
        p < 0.968f -> SliceState(0.60f, -12f)
        else -> SliceState(0f, 0f)
    }

    private fun drawGreenEcoBurst(canvas: Canvas, w: Float, h: Float, p: Float) {
        val cx = w * 0.5f
        val cy = h * 0.48f
        val envelope = when {
            p < 0.22f -> DecelerateInterpolator(1.6f).getInterpolation(p / 0.22f)
            p < 0.70f -> 1f
            else -> (1f - (p - 0.70f) / 0.30f).coerceIn(0f, 1f)
        }

        // 1. 柔和翠绿薄雾底幕（不刺眼、不闪烁）
        fillPaint.shader = scrimShader
        fillPaint.alpha = (envelope * 225f).toInt()
        canvas.drawRect(0f, 0f, w, h, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255

        // 2. 中心柔光晕呼吸
        fillPaint.shader = ecoAuraShader
        fillPaint.alpha = (envelope * 220f).toInt()
        canvas.drawCircle(cx, cy, min(w, h) * 0.56f, fillPaint)
        fillPaint.shader = null
        fillPaint.alpha = 255

        // 3. 双层缓慢水波涟漪
        drawEcoRipple(canvas, cx, cy, p / 0.82f, min(w, h) * 0.46f)
        drawEcoRipple(canvas, cx, cy, (p - 0.16f) / 0.82f, min(w, h) * 0.54f)

        // 4. 8 颗缓慢上浮的露珠光点
        for (d in ecoDrops) {
            val lt = (p - d.delay) / 0.84f
            if (lt !in 0f..1f) continue
            val da = sin(lt * PI).toFloat().coerceIn(0f, 1f)
            val dx = w * d.xRatio + sin(lt * 2.0 * PI).toFloat() * 10f * density
            val dy = h * d.yStartRatio - d.riseDp * density * lt
            val rr = d.rDp * density
            fillPaint.color = Color.argb((da * 135f).toInt(), 110, 231, 183)
            canvas.drawCircle(dx, dy, rr * 1.9f, fillPaint)
            fillPaint.color = Color.argb((da * 215f).toInt(), 209, 250, 229)
            canvas.drawCircle(dx, dy, rr * 0.72f, fillPaint)
        }

        // 5. 四角纤细柔和护角
        strokePaint.strokeWidth = 1.6f * density
        strokePaint.color = Color.argb(
            (envelope * (if (isLightMode) 165f else 190f)).toInt(),
            if (isLightMode) 5 else 110,
            if (isLightMode) 150 else 231,
            if (isLightMode) 105 else 183
        )
        val inset = 22f * density
        val bl = 16f * density
        canvas.drawLine(inset, inset, inset + bl, inset, strokePaint)
        canvas.drawLine(inset, inset, inset, inset + bl, strokePaint)
        canvas.drawLine(w - inset, inset, w - inset - bl, inset, strokePaint)
        canvas.drawLine(w - inset, inset, w - inset, inset + bl, strokePaint)
        canvas.drawLine(inset, h - inset, inset + bl, h - inset, strokePaint)
        canvas.drawLine(inset, h - inset, inset, h - inset - bl, strokePaint)
        canvas.drawLine(w - inset, h - inset, w - inset - bl, h - inset, strokePaint)
        canvas.drawLine(w - inset, h - inset, w - inset, h - inset - bl, strokePaint)

        // 6. 极简留白中心标题与水平展开细线
        val textA = when {
            p < 0.14f -> 0f
            p < 0.34f -> (p - 0.14f) / 0.20f
            p < 0.72f -> 1f
            else -> ((1f - p) / 0.28f).coerceIn(0f, 1f)
        }
        if (textA > 0.01f) {
            val lineHalf = (64f * density) * envelope
            strokePaint.strokeWidth = 1.2f * density
            strokePaint.color = Color.argb(
                (textA * 185f).toInt(),
                if (isLightMode) 5 else 110,
                if (isLightMode) 150 else 231,
                if (isLightMode) 105 else 183
            )
            canvas.drawLine(cx - lineHalf, cy + 4f * density, cx + lineHalf, cy + 4f * density, strokePaint)

            textPaint.typeface = ecoTitleTypeface
            textPaint.textSize = 26f * spScale
            textPaint.letterSpacing = 0.26f
            textPaint.color = if (isLightMode) {
                Color.argb((textA * 245f).toInt(), 6, 95, 70)
            } else {
                Color.argb((textA * 250f).toInt(), 220, 252, 231)
            }
            canvas.drawText("ECO MODE", cx, cy - 8f * density, textPaint)

            textPaint.textSize = 10.5f * spScale
            textPaint.letterSpacing = 0.30f
            textPaint.color = if (isLightMode) {
                Color.argb((textA * 220f).toInt(), 4, 120, 87)
            } else {
                Color.argb((textA * 225f).toInt(), 167, 243, 208)
            }
            canvas.drawText("QUIET · SAVING", cx, cy + 23f * density, textPaint)
            textPaint.letterSpacing = 0f
        }
    }

    private fun drawEcoRipple(canvas: Canvas, cx: Float, cy: Float, rawProgress: Float, maxRadius: Float) {
        if (rawProgress !in 0f..1f) return
        val eased = 1f - (1f - rawProgress) * (1f - rawProgress)
        val radius = 24f * density + (maxRadius - 24f * density) * eased
        val alpha = (sin(rawProgress * PI).toFloat() * (if (isLightMode) 140f else 170f)).toInt().coerceIn(0, 255)
        strokePaint.strokeWidth = 1.6f * density
        strokePaint.color = if (isLightMode) {
            Color.argb(alpha, 5, 150, 105)
        } else {
            Color.argb(alpha, 110, 231, 183)
        }
        canvas.drawCircle(cx, cy, radius, strokePaint)
    }
}
