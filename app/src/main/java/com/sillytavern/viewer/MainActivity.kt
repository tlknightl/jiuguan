package com.sillytavern.viewer

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.net.http.SslError
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.provider.MediaStore
import android.provider.Settings
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.style.RelativeSizeSpan
import android.util.Base64
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.HttpAuthHandler
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    companion object {
        private const val PREFS_NAME = "silly_tavern_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_KEEP_BG_ALIVE = "keep_bg_alive"
        private const val KEY_BACK_IN_PAGE_NAV = "back_in_page_nav"
        private const val KEY_OPEN_EXTERNAL_BROWSER = "open_external_browser"

        // 设置面板呼出方式（三者可多选，但至少保留一项）
        private const val KEY_SHOW_FLOATING_BTN = "show_floating_btn"
        private const val KEY_TRIGGER_SHAKE = "trigger_shake"
        private const val KEY_TRIGGER_TRIPLE_TAP = "trigger_triple_tap"

        // 极简可拖动电量百分比浮标持久化键与字号范围
        private const val KEY_SHOW_BATTERY = "show_battery_indicator"
        private const val KEY_BATTERY_SIZE_SP = "battery_size_sp"
        private const val KEY_BATTERY_POS_X_RATIO = "battery_pos_x_ratio"
        private const val KEY_BATTERY_POS_Y_RATIO = "battery_pos_y_ratio"
        private const val BATTERY_MIN_SIZE_SP = 8
        private const val BATTERY_MAX_SIZE_SP = 22
        private const val BATTERY_DEFAULT_SIZE_SP = 10

        // 极简可拖动时间浮标持久化键与字号范围
        private const val KEY_SHOW_TIME = "show_time_indicator"
        private const val KEY_TIME_12H_FORMAT = "time_12h_format"
        private const val KEY_TIME_SIZE_SP = "time_size_sp"
        private const val KEY_TIME_POS_X_RATIO = "time_pos_x_ratio"
        private const val KEY_TIME_POS_Y_RATIO = "time_pos_y_ratio"
        private const val TIME_MIN_SIZE_SP = 8
        private const val TIME_MAX_SIZE_SP = 22
        private const val TIME_DEFAULT_SIZE_SP = 10

        // 多账户密码管理与免解锁自动填入持久化键
        private const val KEY_SAVED_ACCOUNTS_JSON = "saved_accounts_json"
        private const val KEY_DEFAULT_ACCOUNT_USER = "default_account_user"
        private const val KEY_AUTO_FILL_ON_LOAD = "auto_fill_on_load"
        private const val KEY_AUTO_LOGIN_HTTP_AUTH = "auto_login_http_auth"

        private const val DEFAULT_URL_TEMPLATE = "http://192.168.1.100:8000"
        private const val EXIT_CONFIRM_INTERVAL_MS = 2000L

        // 摇一摇阈值与防抖间隔
        private const val SHAKE_THRESHOLD_G = 2.65f
        private const val SHAKE_DEBOUNCE_MS = 1200L
    }

    private lateinit var prefs: SharedPreferences
    private lateinit var rootContainer: FrameLayout
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnQuickSettings: TextView
    private lateinit var tvBatteryIndicator: TextView
    private lateinit var tvTimeIndicator: TextView

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isActivityResumed = false

    // 侧滑/三键返回抑制顶部状态栏弹出相关状态
    private var lastTopEdgeTouchTime = 0L
    private val rehideSystemBarsRunnable = Runnable { hideSystemBars() }

    // 屏幕三连击呼出设置状态
    private var touchSlopPx = 24
    private var tapDownX = 0f
    private var tapDownY = 0f
    private var tapDownTime = 0L
    private var tapMoved = false
    private var tripleTapCount = 0
    private var lastTapUpTime = 0L
    private var lastTapUpX = 0f
    private var lastTapUpY = 0f

    // 电量变化监听与浮标布局尺寸记录
    private var isBatteryReceiverRegistered = false
    private var lastOverlayRootWidth = 0
    private var lastOverlayRootHeight = 0
    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateBatteryFromIntent(intent)
        }
    }

    // 时间每分钟变化监听
    private var isTimeReceiverRegistered = false
    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateFloatingTimeText()
        }
    }

    // 站外网页浮层（第二层 WebView）：跳转站外链接时用它打开，酒馆主页面完全不会被顶掉、返回时也不会刷新
    private lateinit var overlayContainer: FrameLayout
    private lateinit var overlayWebView: WebView
    private lateinit var btnCloseOverlay: TextView

    // 文件选择器回调（用于导入 PNG 角色卡、JSON 世界书/预设/正则/聊天记录等）
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    // 防误触返回时间戳
    private var lastBackPressTime: Long = 0L

    // 摇一摇传感器
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeTime: Long = 0L
    private var settingsDialog: AlertDialog? = null

    // 最近一次触发 <a download="xxx"> 的文件名缓存（辅助 blob: URL 还原真实文件名）
    @Volatile
    private var lastClickedDownloadFilename: String? = null

    // 云酒馆 HTTP 基础认证（basicAuthMode）凭据缓存，键为「主机|realm」
    private val authCache = mutableMapOf<String, Pair<String, String>>()

    // 记录同一 host|realm 上次自动尝试登录的时间戳，用于检测密码错误避免无限死循环
    private val lastHttpAuthAutoAttempt = mutableMapOf<String, Long>()

    /**
     * 多账户数据模型（保存在本地 SharedPreferences JSON 数组中）
     */
    data class SavedAccount(
        val username: String,
        val password: String
    )

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = filePathCallback ?: return@registerForActivityResult
        filePathCallback = null

        if (result.resultCode != Activity.RESULT_OK || result.data == null) {
            callback.onReceiveValue(null)
            return@registerForActivityResult
        }

        val data = result.data
        val uris = mutableListOf<Uri>()

        // 支持多选文件（例如批量导入多张 PNG 角色卡或多个 JSON 预设）
        val clipData = data?.clipData
        if (clipData != null && clipData.itemCount > 0) {
            for (i in 0 until clipData.itemCount) {
                clipData.getItemAt(i)?.uri?.let { uris.add(it) }
            }
        } else {
            data?.data?.let { uris.add(it) }
        }

        if (uris.isNotEmpty()) {
            callback.onReceiveValue(uris.toTypedArray())
        } else {
            val fallback = WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
            callback.onReceiveValue(fallback)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 开启沉浸式边到边布局
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        touchSlopPx = ViewConfiguration.get(this).scaledTouchSlop
        rootContainer = findViewById(R.id.rootContainer)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        btnQuickSettings = findViewById(R.id.btnQuickSettings)
        tvBatteryIndicator = findViewById(R.id.tvBatteryIndicator)
        tvTimeIndicator = findViewById(R.id.tvTimeIndicator)
        overlayContainer = findViewById(R.id.overlayContainer)
        overlayWebView = findViewById(R.id.overlayWebView)
        btnCloseOverlay = findViewById(R.id.btnCloseOverlay)

        // 兜底校验：至少保留一种设置呼出方式（小齿轮 / 摇一摇 / 三连击）
        ensureAtLeastOneTriggerEnabled()

        // 站外网页浮层：关闭按钮 + 独立 WebView
        btnCloseOverlay.setOnClickListener { closeOverlayPage() }
        setupOverlayWebView()

        // 1. 隐藏顶部状态栏与底部导航栏，并确保软键盘弹出时自动顶起 WebView 底部输入框（不遮挡酒馆发送栏）
        setupImmersiveFullscreenAndKeyboardResize()

        // 2. 应用“保持屏幕常亮”防息屏设置（默认开启）
        val keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        applyKeepScreenOn(keepScreenOn)

        // 2.5 应用“强制后台运行”防切屏/息屏被系统杀后台设置（默认开启）
        val keepBgAlive = prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)
        applyKeepBackgroundAlive(keepBgAlive, askBatteryOptimization = false)

        // 3. 应用右上角半透明快捷按钮显示状态
        val showFloatingBtn = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
        applyFloatingButtonVisibility(showFloatingBtn)
        btnQuickSettings.setOnClickListener {
            showSettingsDialog(isFirstLaunch = false)
        }
        btnQuickSettings.setOnLongClickListener {
            Toast.makeText(this, "正在刷新酒馆页面…", Toast.LENGTH_SHORT).show()
            webView.reload()
            true
        }

        // 3.5 初始化极简纯数字可拖动电量百分比显示 & 时间显示
        setupBatteryIndicator()
        setupTimeIndicator()
        setupFloatingIndicatorsBoundsWatcher()

        // 4. 初始化摇一摇传感器（是否启用由设置中的“摇一摇手机呼出设置”开关控制）
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // 5. 配置 WebView（放行局域网 HTTP、DOMStorage、文件导入 onShowFileChooser、文件导出 DownloadListener & Blob 桥接）
        setupWebView()

        // 6. 拦截系统返回键与全面屏左右侧滑手势：2 秒内连续触发两次才退出
        setupBackPressInterceptor()

        // 7. 检查本地持久化保存的酒馆地址：首次打开弹出输入框，已保存则直接加载
        //    若历史地址是 127.0.0.1 / localhost 这类回环地址（手机上永远连不通电脑），则重新弹出设置框引导修改
        val savedUrl = prefs.getString(KEY_SERVER_URL, null)?.trim().orEmpty()
        if (savedUrl.isEmpty() || isLoopbackHost(normalizeServerUrl(savedUrl))) {
            showSettingsDialog(isFirstLaunch = true)
        } else {
            loadTavernUrl(savedUrl)
        }
    }

    /**
     * 沉浸式全屏 + 软键盘自动顶起页面（adjustResize 兼容实现）
     * 同时抑制侧滑返回 / 三键导航等非顶部下拉操作引起的系统顶部状态栏弹出联动。
     */
    private fun setupImmersiveFullscreenAndKeyboardResize() {
        hideSystemBars()

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, windowInsets ->
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val isImeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime())

            // 当软键盘弹出时，给根容器底部设置与键盘高度一致的 padding，使 WebView 视口高度自动收缩（触发 CSS vh / flex 重新布局）
            val bottomPadding = if (isImeVisible) imeInsets.bottom else 0
            if (view.paddingBottom != bottomPadding) {
                view.setPadding(0, 0, 0, bottomPadding)
            }

            // 若顶部状态栏/底部导航栏在非顶部下拉场景下意外弹出（例如侧滑返回或点击三键导航），立即压回隐藏
            val statusVisible = windowInsets.isVisible(WindowInsetsCompat.Type.statusBars())
            val navVisible = windowInsets.isVisible(WindowInsetsCompat.Type.navigationBars())
            if ((statusVisible || navVisible) && hasWindowFocus()) {
                val sinceTopTouch = SystemClock.elapsedRealtime() - lastTopEdgeTouchTime
                if (sinceTopTouch > 1000L) {
                    mainHandler.removeCallbacks(rehideSystemBarsRunnable)
                    mainHandler.post(rehideSystemBarsRunnable)
                }
            }
            WindowInsetsCompat.CONSUMED
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    /**
     * 触发侧滑返回或三键返回后，立即并分阶段重新压回顶部状态栏与底部导航栏，
     * 最大程度切断“侧滑/三键返回 -> 顺带弹起顶部时间电量栏”的联动。
     */
    private fun suppressSystemBarsAfterBack() {
        mainHandler.removeCallbacks(rehideSystemBarsRunnable)
        hideSystemBars()
        mainHandler.postDelayed(rehideSystemBarsRunnable, 60L)
        mainHandler.postDelayed(rehideSystemBarsRunnable, 180L)
        mainHandler.postDelayed(rehideSystemBarsRunnable, 380L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    /**
     * 全局触摸分发：
     * 1. 记录是否从屏幕最顶部下滑（用于区分主动拉通知栏 vs 侧滑/三键误弹顶栏）；
     * 2. 当开启“三连击屏幕呼出设置”时，在不干扰 WebView 正常点击与滚动的前提下识别快速三连击。
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN && ev.rawY <= dp(36)) {
            lastTopEdgeTouchTime = SystemClock.elapsedRealtime()
        }

        if (prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false) && settingsDialog?.isShowing != true) {
            handleTripleTapObservation(ev)
        }

        return super.dispatchTouchEvent(ev)
    }

    private fun isPointInsideVisibleView(view: View, rawX: Float, rawY: Float): Boolean {
        if (view.visibility != View.VISIBLE) return false
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val x = rawX.toInt()
        val y = rawY.toInt()
        return x >= loc[0] && x <= loc[0] + view.width &&
            y >= loc[1] && y <= loc[1] + view.height
    }

    private fun handleTripleTapObservation(ev: MotionEvent) {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (ev.pointerCount > 1 ||
                    isPointInsideVisibleView(btnQuickSettings, ev.rawX, ev.rawY) ||
                    isPointInsideVisibleView(tvBatteryIndicator, ev.rawX, ev.rawY) ||
                    isPointInsideVisibleView(tvTimeIndicator, ev.rawX, ev.rawY) ||
                    isPointInsideVisibleView(btnCloseOverlay, ev.rawX, ev.rawY)
                ) {
                    tapMoved = true
                    tripleTapCount = 0
                    return
                }
                tapDownX = ev.rawX
                tapDownY = ev.rawY
                tapDownTime = SystemClock.elapsedRealtime()
                tapMoved = false
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                tapMoved = true
                tripleTapCount = 0
            }

            MotionEvent.ACTION_MOVE -> {
                if (!tapMoved) {
                    val dist = hypot((ev.rawX - tapDownX).toDouble(), (ev.rawY - tapDownY).toDouble())
                    if (dist > touchSlopPx) {
                        tapMoved = true
                        tripleTapCount = 0
                    }
                }
            }

            MotionEvent.ACTION_UP -> {
                val now = SystemClock.elapsedRealtime()
                if (!tapMoved && (now - tapDownTime) <= 260L) {
                    val distFromLast = hypot(
                        (ev.rawX - lastTapUpX).toDouble(),
                        (ev.rawY - lastTapUpY).toDouble()
                    )
                    if (tripleTapCount > 0 && (now - lastTapUpTime) <= 420L && distFromLast <= dp(44)) {
                        tripleTapCount++
                    } else {
                        tripleTapCount = 1
                    }
                    lastTapUpTime = now
                    lastTapUpX = ev.rawX
                    lastTapUpY = ev.rawY

                    if (tripleTapCount >= 3) {
                        tripleTapCount = 0
                        mainHandler.post { showSettingsDialog(isFirstLaunch = false) }
                    }
                } else {
                    tripleTapCount = 0
                }
            }

            MotionEvent.ACTION_CANCEL -> {
                tapMoved = true
                tripleTapCount = 0
            }
        }
    }

    private fun ensureAtLeastOneTriggerEnabled() {
        val hasGear = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
        val hasShake = prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
        val hasTripleTap = prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)
        if (!hasGear && !hasShake && !hasTripleTap) {
            prefs.edit().putBoolean(KEY_SHOW_FLOATING_BTN, true).apply()
        }
    }

    private fun updateShakeSensorRegistration() {
        val enableShake = isActivityResumed && prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
        if (enableShake) {
            accelerometer?.let {
                sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            }
        } else {
            sensorManager?.unregisterListener(this)
        }
    }

    /**
     * 防息屏开关（FLAG_KEEP_SCREEN_ON）
     */
    private fun applyKeepScreenOn(enabled: Boolean) {
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        webView.keepScreenOn = enabled
    }

    /**
     * 强制后台运行开关（启动前台常驻服务 + CPU 唤醒锁 + 申请忽略系统电池优化白名单）
     * 防止用户在等待酒馆 AI 生成长回复时切换到微信/其他软件或锁屏后，被系统冻结或杀后台导致生成断连。
     */
    @SuppressLint("BatteryLife")
    private fun applyKeepBackgroundAlive(enabled: Boolean, askBatteryOptimization: Boolean) {
        if (enabled) {
            KeepAliveService.start(this)
            if (askBatteryOptimization && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")
                        )
                        startActivity(intent)
                    }
                } catch (_: Exception) {
                }
            }
        } else {
            KeepAliveService.stop(this)
        }
    }

    private fun applyFloatingButtonVisibility(visible: Boolean) {
        btnQuickSettings.visibility = if (visible) View.VISIBLE else View.GONE
    }

    /**
     * 初始化极简可拖动电量百分比浮标（纯百分比数字、无图案，支持开关、实时调字号、自由拖动并记忆位置）
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupBatteryIndicator() {
        val showBattery = prefs.getBoolean(KEY_SHOW_BATTERY, true)
        val sizeSp = prefs.getInt(KEY_BATTERY_SIZE_SP, BATTERY_DEFAULT_SIZE_SP)
            .coerceIn(BATTERY_MIN_SIZE_SP, BATTERY_MAX_SIZE_SP)

        applyBatteryTextSize(sizeSp)
        applyBatteryVisibility(showBattery)

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f

        tvBatteryIndicator.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = view.x
                    startY = view.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val maxX = (rootContainer.width - view.width).coerceAtLeast(0).toFloat()
                    val maxY = (rootContainer.height - view.height).coerceAtLeast(0).toFloat()
                    val newX = (startX + (event.rawX - downRawX)).coerceIn(0f, maxX)
                    val newY = (startY + (event.rawY - downRawY)).coerceIn(0f, maxY)
                    view.x = newX
                    view.y = newY
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val maxX = (rootContainer.width - view.width).coerceAtLeast(0).toFloat()
                    val maxY = (rootContainer.height - view.height).coerceAtLeast(0).toFloat()
                    val xRatio = if (maxX > 0f) (view.x / maxX).coerceIn(0f, 1f) else 0f
                    val yRatio = if (maxY > 0f) (view.y / maxY).coerceIn(0f, 1f) else 0f
                    prefs.edit()
                        .putFloat(KEY_BATTERY_POS_X_RATIO, xRatio)
                        .putFloat(KEY_BATTERY_POS_Y_RATIO, yRatio)
                        .apply()
                    true
                }

                else -> false
            }
        }
    }

    /**
     * 初始化极简可拖动时间浮标（无图案，支持 12小时制小am/pm 与 24小时制切换、调节字号、自由拖动并记忆位置）
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupTimeIndicator() {
        val showTime = prefs.getBoolean(KEY_SHOW_TIME, true)
        val sizeSp = prefs.getInt(KEY_TIME_SIZE_SP, TIME_DEFAULT_SIZE_SP)
            .coerceIn(TIME_MIN_SIZE_SP, TIME_MAX_SIZE_SP)

        applyTimeTextSize(sizeSp)
        updateFloatingTimeText()
        applyTimeVisibility(showTime)

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f

        tvTimeIndicator.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = view.x
                    startY = view.y
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val maxX = (rootContainer.width - view.width).coerceAtLeast(0).toFloat()
                    val maxY = (rootContainer.height - view.height).coerceAtLeast(0).toFloat()
                    val newX = (startX + (event.rawX - downRawX)).coerceIn(0f, maxX)
                    val newY = (startY + (event.rawY - downRawY)).coerceIn(0f, maxY)
                    view.x = newX
                    view.y = newY
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val maxX = (rootContainer.width - view.width).coerceAtLeast(0).toFloat()
                    val maxY = (rootContainer.height - view.height).coerceAtLeast(0).toFloat()
                    val xRatio = if (maxX > 0f) (view.x / maxX).coerceIn(0f, 1f) else 0f
                    val yRatio = if (maxY > 0f) (view.y / maxY).coerceIn(0f, 1f) else 0f
                    prefs.edit()
                        .putFloat(KEY_TIME_POS_X_RATIO, xRatio)
                        .putFloat(KEY_TIME_POS_Y_RATIO, yRatio)
                        .apply()
                    true
                }

                else -> false
            }
        }
    }

    /**
     * 在根容器首次完成布局或横竖屏切换导致宽高变化时，统一还原电量与时间两个浮标的位置并限制在屏幕内
     */
    private fun setupFloatingIndicatorsBoundsWatcher() {
        rootContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val w = rootContainer.width
            val h = rootContainer.height
            if (w > 0 && h > 0 && (w != lastOverlayRootWidth || h != lastOverlayRootHeight)) {
                lastOverlayRootWidth = w
                lastOverlayRootHeight = h
                tvBatteryIndicator.post { applySavedBatteryPosition() }
                tvTimeIndicator.post { applySavedTimePosition() }
            }
        }
    }

    private fun applyTimeVisibility(visible: Boolean) {
        tvTimeIndicator.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) {
            updateFloatingTimeText()
            registerTimeReceiver()
            tvTimeIndicator.post { applySavedTimePosition() }
        } else {
            unregisterTimeReceiver()
        }
    }

    private fun applyTimeTextSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(TIME_MIN_SIZE_SP, TIME_MAX_SIZE_SP)
        tvTimeIndicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, clamped.toFloat())
        tvTimeIndicator.post { clampTimeIndicatorIntoBounds() }
    }

    private fun applySavedTimePosition() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return

        val maxX = (rootW - tvTimeIndicator.width).coerceAtLeast(0).toFloat()
        val maxY = (rootH - tvTimeIndicator.height).coerceAtLeast(0).toFloat()

        if (prefs.contains(KEY_TIME_POS_X_RATIO) && prefs.contains(KEY_TIME_POS_Y_RATIO)) {
            val xRatio = prefs.getFloat(KEY_TIME_POS_X_RATIO, 0f).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat(KEY_TIME_POS_Y_RATIO, 0f).coerceIn(0f, 1f)
            tvTimeIndicator.x = (xRatio * maxX).coerceIn(0f, maxX)
            tvTimeIndicator.y = (yRatio * maxY).coerceIn(0f, maxY)
        } else {
            // 默认放在左上角电量百分比右侧，互不遮挡
            tvTimeIndicator.x = dp(48).toFloat().coerceIn(0f, maxX)
            tvTimeIndicator.y = dp(14).toFloat().coerceIn(0f, maxY)
        }
    }

    private fun clampTimeIndicatorIntoBounds() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return
        val maxX = (rootW - tvTimeIndicator.width).coerceAtLeast(0).toFloat()
        val maxY = (rootH - tvTimeIndicator.height).coerceAtLeast(0).toFloat()
        tvTimeIndicator.x = tvTimeIndicator.x.coerceIn(0f, maxX)
        tvTimeIndicator.y = tvTimeIndicator.y.coerceIn(0f, maxY)
    }

    private fun registerTimeReceiver() {
        if (isTimeReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            ContextCompat.registerReceiver(
                this,
                timeReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isTimeReceiverRegistered = true
            updateFloatingTimeText()
        } catch (_: Exception) {
        }
    }

    private fun unregisterTimeReceiver() {
        if (!isTimeReceiverRegistered) return
        try {
            unregisterReceiver(timeReceiver)
        } catch (_: Exception) {
        }
        isTimeReceiverRegistered = false
    }

    /**
     * 格式化时钟文本：
     * - 12小时制：带缩小一号的小写 am / pm（如 9:05pm 或 9:05:32pm）
     * - 24小时制：纯数字（如 21:05 或 21:05:32）
     */
    private fun formatClockText(includeSeconds: Boolean, is12Hour: Boolean): CharSequence {
        val cal = Calendar.getInstance()
        return if (is12Hour) {
            val pattern = if (includeSeconds) "h:mm:ss" else "h:mm"
            val timePart = SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
            val suffix = if (cal.get(Calendar.AM_PM) == Calendar.AM) "am" else "pm"
            val full = timePart + suffix
            SpannableString(full).apply {
                setSpan(
                    RelativeSizeSpan(0.62f),
                    timePart.length,
                    full.length,
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                )
            }
        } else {
            val pattern = if (includeSeconds) "HH:mm:ss" else "HH:mm"
            SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
        }
    }

    private fun formatClockDate(): String {
        return SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date())
    }

    private fun updateFloatingTimeText() {
        val is12h = prefs.getBoolean(KEY_TIME_12H_FORMAT, false)
        tvTimeIndicator.text = formatClockText(includeSeconds = false, is12Hour = is12h)
        tvTimeIndicator.post { clampTimeIndicatorIntoBounds() }
    }

    private fun applyBatteryVisibility(visible: Boolean) {
        tvBatteryIndicator.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) {
            registerBatteryReceiver()
            tvBatteryIndicator.post { applySavedBatteryPosition() }
        } else {
            unregisterBatteryReceiver()
        }
    }

    private fun applyBatteryTextSize(sizeSp: Int) {
        val clamped = sizeSp.coerceIn(BATTERY_MIN_SIZE_SP, BATTERY_MAX_SIZE_SP)
        tvBatteryIndicator.setTextSize(TypedValue.COMPLEX_UNIT_SP, clamped.toFloat())
        tvBatteryIndicator.post { clampBatteryIndicatorIntoBounds() }
    }

    private fun applySavedBatteryPosition() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return

        val maxX = (rootW - tvBatteryIndicator.width).coerceAtLeast(0).toFloat()
        val maxY = (rootH - tvBatteryIndicator.height).coerceAtLeast(0).toFloat()

        if (prefs.contains(KEY_BATTERY_POS_X_RATIO) && prefs.contains(KEY_BATTERY_POS_Y_RATIO)) {
            val xRatio = prefs.getFloat(KEY_BATTERY_POS_X_RATIO, 0f).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat(KEY_BATTERY_POS_Y_RATIO, 0f).coerceIn(0f, 1f)
            tvBatteryIndicator.x = (xRatio * maxX).coerceIn(0f, maxX)
            tvBatteryIndicator.y = (yRatio * maxY).coerceIn(0f, maxY)
        } else {
            // 默认放在左上角不显眼位置（避开右上角小齿轮）
            tvBatteryIndicator.x = dp(10).toFloat().coerceIn(0f, maxX)
            tvBatteryIndicator.y = dp(14).toFloat().coerceIn(0f, maxY)
        }
    }

    private fun clampBatteryIndicatorIntoBounds() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return
        val maxX = (rootW - tvBatteryIndicator.width).coerceAtLeast(0).toFloat()
        val maxY = (rootH - tvBatteryIndicator.height).coerceAtLeast(0).toFloat()
        tvBatteryIndicator.x = tvBatteryIndicator.x.coerceIn(0f, maxX)
        tvBatteryIndicator.y = tvBatteryIndicator.y.coerceIn(0f, maxY)
    }

    private fun registerBatteryReceiver() {
        if (isBatteryReceiverRegistered) return
        try {
            val stickyIntent = ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isBatteryReceiverRegistered = true
            updateBatteryFromIntent(stickyIntent)
        } catch (_: Exception) {
        }
    }

    private fun unregisterBatteryReceiver() {
        if (!isBatteryReceiverRegistered) return
        try {
            unregisterReceiver(batteryReceiver)
        } catch (_: Exception) {
        }
        isBatteryReceiverRegistered = false
    }

    private fun updateBatteryFromIntent(intent: Intent?) {
        if (intent == null) return
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level < 0 || scale <= 0) return

        val pct = (level * 100) / scale
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        tvBatteryIndicator.text = "$pct%"
        // 纯文字无图案：电量 <= 20% 且未充电时柔和变红提醒，其余状态保持半透明白字
        val color = if (pct <= 20 && !isCharging) {
            0xE6FF6B6B.toInt()
        } else {
            0xB8FFFFFF.toInt()
        }
        tvBatteryIndicator.setTextColor(color)
    }

    /**
     * 拦截系统返回键和全面屏侧滑返回手势：
     * 0. 触发返回时立即抑制顶部状态栏/导航栏联动弹起；
     * 1. 若站外网页浮层正在显示：浮层内部可后退就后退，不能后退就关闭浮层回到酒馆（酒馆主页面不会被刷新）；
     * 2. 若开启了“侧滑/返回键联动页面内返回”：优先关闭酒馆网页内的弹窗/预览/抽屉菜单等内部视图；
     * 3. 否则若酒馆 WebView 自身还能后退（酒馆内部子页面），单次按下直接退回上一页；
     * 4. 若已回到酒馆顶层主界面，则需在 2 秒内连续触发两次返回才退出 App，防止打字或滑动时误触直接退出酒馆。
     */
    private fun setupBackPressInterceptor() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                suppressSystemBarsAfterBack()

                if (isOverlayShowing()) {
                    if (overlayWebView.canGoBack()) {
                        overlayWebView.goBack()
                    } else {
                        closeOverlayPage()
                    }
                    return
                }

                if (prefs.getBoolean(KEY_BACK_IN_PAGE_NAV, true)) {
                    tryInPageBack { handled ->
                        if (!handled) {
                            handleStandardBackFallback()
                        }
                    }
                } else {
                    handleStandardBackFallback()
                }
            }
        })
    }

    private fun handleStandardBackFallback() {
        if (webView.canGoBack()) {
            webView.goBack()
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastBackPressTime < EXIT_CONFIRM_INTERVAL_MS) {
            finish()
        } else {
            lastBackPressTime = now
            Toast.makeText(
                this@MainActivity,
                getString(R.string.back_exit_toast),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * 尝试在 SillyTavern 页面内部执行一次“返回”交互（优先关闭弹窗/图片预览/抽屉/下拉菜单等），
     * 返回 true 表示页面内已消耗此次返回，无需触发退出提示。
     */
    private fun tryInPageBack(onResult: (Boolean) -> Unit) {
        val js = """
            (function() {
                function isVisible(el) {
                    if (!el) return false;
                    var style = window.getComputedStyle(el);
                    if (style.display === 'none' || style.visibility === 'hidden' || style.opacity === '0') {
                        return false;
                    }
                    var rect = el.getBoundingClientRect();
                    return rect.width > 0 && rect.height > 0;
                }

                // 1. 优先关闭现代 SillyTavern 的原生 <dialog open> 弹窗（按栈顶倒序）
                var openDialogs = document.querySelectorAll('dialog[open]');
                if (openDialogs.length > 0) {
                    var topDialog = openDialogs[openDialogs.length - 1];
                    if (isVisible(topDialog)) {
                        var closeBtn = topDialog.querySelector('.popup-button-cancel, .popup-button-close, .popup_close, [data-result="0"]');
                        if (closeBtn && isVisible(closeBtn)) {
                            closeBtn.click();
                        } else {
                            try { topDialog.close(); } catch (e) {}
                        }
                        return 'handled';
                    }
                }

                // 2. 关闭旧版弹窗、头像大图预览或图片灯箱
                var overlaySelectors = [
                    '.fancybox-container .fancybox-button--close',
                    '.mfp-wrap .mfp-close',
                    '.zoomed_avatar_container .dragClose',
                    '.zoomed_avatar_container',
                    '#dialogue_popup_cancel',
                    '#shadow_select_chat_popup .popup_close',
                    '#shadow_popup .popup_close',
                    '#world_popup .popup_close',
                    '#character_popup .popup_close'
                ];
                for (var i = 0; i < overlaySelectors.length; i++) {
                    var el = document.querySelector(overlaySelectors[i]);
                    if (isVisible(el)) {
                        el.click();
                        return 'handled';
                    }
                }

                // 3. 若右侧角色面板内正处于角色编辑子视图，先退回角色列表
                var backInRightPanel = document.querySelector('#rm_button_back, #character_back_button');
                if (isVisible(backInRightPanel)) {
                    backInRightPanel.click();
                    return 'handled';
                }

                // 4. 关闭已展开的 SillyTavern 抽屉（设置、扩展、API、角色列表等）
                var openDrawers = document.querySelectorAll('.drawer-content.openDrawer, #right-nav-panel.openDrawer, #left-nav-panel.openDrawer');
                for (var j = openDrawers.length - 1; j >= 0; j--) {
                    var drawer = openDrawers[j];
                    if (!isVisible(drawer)) continue;
                    var parentDrawer = drawer.closest('.drawer');
                    var toggle = parentDrawer ? parentDrawer.querySelector('.drawer-toggle, .drawer-icon.openIcon') : null;
                    if (!toggle && drawer.id === 'right-nav-panel') {
                        toggle = document.getElementById('rightNavDrawerIcon');
                    }
                    if (!toggle && drawer.id === 'left-nav-panel') {
                        toggle = document.getElementById('leftNavDrawerIcon');
                    }
                    if (toggle) {
                        toggle.click();
                        return 'handled';
                    }
                }

                // 5. 关闭展开的底部选项菜单或扩展快捷菜单
                var menus = [
                    { box: '#options', trigger: '#options_button' },
                    { box: '#extensionsMenu', trigger: '#extensionsMenuButton' }
                ];
                for (var m = 0; m < menus.length; m++) {
                    var box = document.querySelector(menus[m].box);
                    if (isVisible(box)) {
                        var trig = document.querySelector(menus[m].trigger);
                        if (trig) {
                            trig.click();
                        } else {
                            box.style.display = 'none';
                        }
                        return 'handled';
                    }
                }

                return 'none';
            })();
        """.trimIndent()

        try {
            webView.evaluateJavascript(js) { raw ->
                val handled = raw != null && raw.contains("handled")
                onResult(handled)
            }
        } catch (_: Exception) {
            onResult(false)
        }
    }

    private fun isOverlayShowing(): Boolean =
        overlayContainer.visibility == View.VISIBLE

    /**
     * 在浮层里打开站外网页（例如扩展管理的 GitHub 页面），
     * 关键在于【不触碰酒馆这个 WebView】，所以关掉浮层回来时酒馆页面还是原样、不会刷新。
     */
    private fun showOverlayPage(url: String) {
        overlayContainer.visibility = View.VISIBLE
        overlayContainer.bringToFront()
        overlayWebView.loadUrl(url)
    }

    private fun closeOverlayPage() {
        if (!isOverlayShowing()) return
        overlayContainer.visibility = View.GONE
        try {
            overlayWebView.stopLoading()
            overlayWebView.loadUrl("about:blank")
            overlayWebView.clearHistory()
        } catch (_: Exception) {
        }
        hideSystemBars()
    }

    /**
     * 浮层 WebView 的独立配置：只负责浏览站外网页，绝不影响酒馆主页面
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupOverlayWebView() {
        overlayWebView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
        }

        overlayWebView.setBackgroundColor(0xFF0E0D12.toInt())

        overlayWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
                if (scheme == "http" || scheme == "https") {
                    return false // 站外网页继续在浮层里浏览
                }
                openInSystemBrowser(uri)
                return true
            }
        }

        overlayWebView.webChromeClient = object : WebChromeClient() {
            // 浮层里的 target="_blank" / window.open 也直接在浮层内打开，不弹新窗口
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(this@MainActivity)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        tempView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        request?.url?.let { overlayWebView.loadUrl(it.toString()) }
                        tempView?.destroy()
                        return true
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }
    }

    /**
     * 判断某个链接是否属于当前配置的酒馆服务器（同域名/IP + 同端口）
     */
    private fun isSameHostAsTavern(targetUri: Uri): Boolean {
        val savedUrl = prefs.getString(KEY_SERVER_URL, null)?.trim().orEmpty()
        if (savedUrl.isEmpty()) return true
        val tavernUri = try {
            Uri.parse(normalizeServerUrl(savedUrl))
        } catch (_: Exception) {
            return true
        }
        val tavernHost = tavernUri.host?.lowercase(Locale.ROOT).orEmpty()
        val targetHost = targetUri.host?.lowercase(Locale.ROOT).orEmpty()
        if (tavernHost.isEmpty() || targetHost.isEmpty()) return true
        if (tavernHost != targetHost) return false

        val tavernPort = if (tavernUri.port != -1) tavernUri.port else defaultPortForScheme(tavernUri.scheme)
        val targetPort = if (targetUri.port != -1) targetUri.port else defaultPortForScheme(targetUri.scheme)
        return tavernPort == targetPort
    }

    private fun defaultPortForScheme(scheme: String?): Int {
        return when (scheme?.lowercase(Locale.ROOT)) {
            "https" -> 443
            "http" -> 80
            else -> -1
        }
    }

    private fun openInSystemBrowser(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (e: Exception) {
            Toast.makeText(this, "未找到可用的外部浏览器", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * 配置 WebView 核心参数、文件选择器与下载器
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        cookieManager.setAcceptThirdPartyCookies(webView, true)

        // 禁用 Android 系统自带的 Autofill 自动填充框架（彻底阻止点击密码框时系统弹窗索要“设备解锁码/锁屏密码”）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(true)
            mediaPlaybackRequiresUserGesture = false
            @Suppress("DEPRECATION")
            savePassword = false
            @Suppress("DEPRECATION")
            saveFormData = false

            // 放行 HTTP/HTTPS 混合内容（例如局域网 HTTP 酒馆引用外部资源或本地图床）
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW

            // 视口与缩放适配
            useWideViewPort = true
            loadWithOverviewMode = true
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false
            textZoom = 100

            cacheMode = WebSettings.LOAD_DEFAULT
        }

        // 注入 JS 桥接：完美支持 SillyTavern 前端通过 Blob URL / Data URL 导出 JSON 角色卡、世界书、聊天记录和 PNG 角色卡
        webView.addJavascriptInterface(BlobDownloadBridge(), "STAndroidDownloader")
        // 注入多账户免解锁自动填入与保存桥接
        webView.addJavascriptInterface(AccountManagerBridge(), "STAccountBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                // 只拦截「主页面」跳转；酒馆内部 iframe / 子框架继续在内层正常加载
                if (request?.isForMainFrame != true) return false

                val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
                if (scheme == "http" || scheme == "https") {
                    // 酒馆自身地址：正常在本 WebView 里加载
                    if (isSameHostAsTavern(uri)) return false

                    // 站外链接（如扩展管理里的 GitHub 页面）：绝不加载进酒馆这个 WebView，
                    // 否则返回时酒馆会被重新加载（表现为“返回后主页刷新”）
                    val openExternal = prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)
                    if (openExternal) {
                        openInSystemBrowser(uri)
                    } else {
                        showOverlayPage(uri.toString())
                    }
                    return true
                } else {
                    openInSystemBrowser(uri)
                    return true
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                CookieManager.getInstance().flush()
                injectDownloadHelperScript()
                injectPasswordHelperScript()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                // 当主框架连接失败（例如电脑端酒馆尚未启动或局域网 IP 变动）时，友好提示并支持一键修改地址
                if (request?.isForMainFrame == true) {
                    val failingUrl = request.url?.toString().orEmpty()
                    val desc = error?.description?.toString() ?: "无法连接到酒馆服务器"
                    renderOfflineErrorPage(failingUrl, desc)
                }
            }

            /**
             * 云酒馆 / 开了 basicAuthMode 的酒馆会返回 401 要求 HTTP 基础认证。
             * 支持多账户选择、记住账号密码与自动登录（若刚自动尝试过仍返回 401 说明密码变动，自动降级为弹窗）。
             */
            override fun onReceivedHttpAuthRequest(
                view: WebView?,
                handler: HttpAuthHandler,
                host: String,
                realm: String
            ) {
                val key = "$host|$realm"
                val now = SystemClock.elapsedRealtime()
                val lastAttempt = lastHttpAuthAutoAttempt[key] ?: 0L
                val recentlyFailed = (now - lastAttempt) < 3500L

                if (!recentlyFailed) {
                    val cached = authCache[key]
                    if (cached != null) {
                        lastHttpAuthAutoAttempt[key] = now
                        handler.proceed(cached.first, cached.second)
                        return
                    }
                    // 检查是否开启了默认账户自动登录
                    val autoLogin = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
                    val defaultAccount = getDefaultSavedAccount()
                    if (autoLogin && defaultAccount != null) {
                        lastHttpAuthAutoAttempt[key] = now
                        authCache[key] = defaultAccount.username to defaultAccount.password
                        webView.setHttpAuthUsernamePassword(
                            host,
                            realm,
                            defaultAccount.username,
                            defaultAccount.password
                        )
                        handler.proceed(defaultAccount.username, defaultAccount.password)
                        return
                    }
                } else {
                    authCache.remove(key)
                }

                showHttpAuthDialog(handler, host, realm) { user, pass ->
                    lastHttpAuthAutoAttempt[key] = SystemClock.elapsedRealtime()
                    authCache[key] = user to pass
                    webView.setHttpAuthUsernamePassword(host, realm, user, pass)
                }
            }

            /**
             * 自建云酒馆常用自签证书，证书无效时 WebView 会直接白屏。
             * 这里明确告知风险，由用户自己决定是否继续访问。
             */
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler,
                error: SslError?
            ) {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("证书不受信任")
                    .setMessage(
                        "该地址的 HTTPS 证书无效或已过期，常见于自建服务器未配置正式证书。\n\n" +
                            "继续访问会降低连接安全性（可能被中间人窃听）。确定要继续吗？"
                    )
                    .setCancelable(false)
                    .setPositiveButton("继续访问") { _, _ -> handler.proceed() }
                    .setNegativeButton("取消") { _, _ -> handler.cancel() }
                    .show()
            }
        }

        // 完整实现 onShowFileChooser 及 target="_blank" / window.open 新窗口跳转拦截
        webView.webChromeClient = object : WebChromeClient() {
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?
            ): Boolean {
                // 处理扩展管理里 target="_blank" 或 window.open 触发的链接（如 GitHub 扩展主页）
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(this@MainActivity)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        tempView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val targetUri = request?.url
                        if (targetUri != null) {
                            val scheme = targetUri.scheme?.lowercase(Locale.ROOT).orEmpty()
                            val openExternal = prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)
                            when {
                                scheme != "http" && scheme != "https" -> openInSystemBrowser(targetUri)
                                isSameHostAsTavern(targetUri) -> webView.loadUrl(targetUri.toString())
                                openExternal -> openInSystemBrowser(targetUri)
                                else -> showOverlayPage(targetUri.toString())
                            }
                        }
                        tempView?.destroy()
                        return true
                    }
                }
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }

            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress in 1..99) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                // 若上一次回调未释放，先置空防卡死
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback

                val acceptTypes = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() }
                    .orEmpty()
                val allowMultiple =
                    fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE

                val intent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, allowMultiple)

                    // 将网页 <input type="file" accept=".png,.json,image/png,application/json"> 转换为 Android 标准 MIME 类型
                    val resolvedMimeTypes = resolveAcceptMimeTypes(acceptTypes)
                    if (resolvedMimeTypes.size == 1) {
                        type = resolvedMimeTypes.first()
                    } else if (resolvedMimeTypes.size > 1) {
                        putExtra(Intent.EXTRA_MIME_TYPES, resolvedMimeTypes.toTypedArray())
                    }
                }

                return try {
                    fileChooserLauncher.launch(
                        Intent.createChooser(intent, "选择要导入酒馆的角色卡 / 预设 / 世界书")
                    )
                    true
                } catch (e: Exception) {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = null
                    Toast.makeText(
                        this@MainActivity,
                        "无法打开系统文件选择器: ${e.localizedMessage}",
                        Toast.LENGTH_SHORT
                    ).show()
                    false
                }
            }
        }

        // 完整实现 DownloadListener：支持常规 HTTP 下载、Blob URL 下载以及 Data URL 下载
        webView.setDownloadListener(
            DownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                handleWebViewDownload(url, userAgent, contentDisposition, mimetype)
            }
        )
    }

    /**
     * 将网页的 accept 属性（可能包含 `.png`, `.json`, `.jsonl`, `.charx` 等扩展名或 MIME 类型）解析为 Android 支持的 MIME 列表。
     * 注意：部分国产手机系统的文件管理器对 `application/json` 过滤较严，因此若包含 json/jsonl/charx/txt 等格式，保留通配符以确保所有文件可选。
     */
    private fun resolveAcceptMimeTypes(rawTypes: List<String>): List<String> {
        if (rawTypes.isEmpty()) return emptyList()
        val items = rawTypes
            .flatMap { it.split(",") }
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }

        if (items.isEmpty()) return emptyList()

        // 如果包含 json、jsonl、txt、charx、yaml 等后缀，直接返回 `*/*` 让用户能无障碍选择任何扩展名的预设/世界书/聊天记录
        val hasCustomOrJsonExt = items.any {
            it.contains("json") || it.contains("txt") || it.contains("charx") ||
                it.contains("yaml") || it.contains("yml") || it == "*/*"
        }
        if (hasCustomOrJsonExt) {
            return emptyList() // keep intent.type = "*/*"
        }

        val mimeSet = linkedSetOf<String>()
        for (item in items) {
            if (item.contains("/")) {
                mimeSet.add(item)
            } else if (item.startsWith(".")) {
                val ext = item.removePrefix(".")
                val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                if (!guessed.isNullOrBlank()) {
                    mimeSet.add(guessed)
                }
            }
        }
        return mimeSet.toList()
    }

    /**
     * 在页面加载完成后注入辅助脚本：
     * 1. 监听带有 `download` 属性的 `<a>` 标签点击，记录原始文件名（如 `角色名.png` 或 `世界书.json`）。
     * 2. 当遇到 Android WebView 原生 DownloadManager 无法处理的 `blob:` 协议链接时，在前端将其读取为 Base64 并回传给原生保存到系统 Downloads 目录。
     */
    private fun injectDownloadHelperScript() {
        val js = """
            (function() {
                if (window.__stAndroidDownloadHooked) return;
                window.__stAndroidDownloadHooked = true;

                document.addEventListener('click', function(e) {
                    var el = e.target;
                    while (el && el.tagName !== 'A') {
                        el = el.parentElement;
                    }
                    if (!el) return;
                    var dlName = el.getAttribute('download');
                    var href = el.href || '';
                    if (dlName && window.STAndroidDownloader) {
                        window.STAndroidDownloader.recordSuggestedFileName(dlName);
                    }
                    if (href.indexOf('blob:') === 0 && window.STAndroidDownloader) {
                        e.preventDefault();
                        window.STAndroidDownloader.downloadBlobUrl(href, dlName || '');
                    }
                }, true);

                window.__stFetchBlobToAndroid = function(blobUrl, suggestedName, mimeType) {
                    fetch(blobUrl)
                        .then(function(res) { return res.blob(); })
                        .then(function(blob) {
                            var reader = new FileReader();
                            reader.onloadend = function() {
                                var base64data = reader.result;
                                var finalMime = blob.type || mimeType || 'application/octet-stream';
                                window.STAndroidDownloader.saveBase64Data(base64data, suggestedName || '', finalMime);
                            };
                            reader.readAsDataURL(blob);
                        })
                        .catch(function(err) {
                            window.STAndroidDownloader.onBlobError(String(err));
                        });
                };
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    /**
     * 统一处理 WebView 下载请求（支持 `http://`、`https://`、`blob:`、`data:` 四种导出方式）
     */
    private fun handleWebViewDownload(
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?
    ) {
        if (url.isNullOrBlank()) return

        val suggestedName = lastClickedDownloadFilename?.takeIf { it.isNotBlank() }
            ?: URLUtil.guessFileName(url, contentDisposition, mimeType)

        when {
            url.startsWith("blob:", ignoreCase = true) -> {
                fetchBlobFromWebView(url, suggestedName, mimeType.orEmpty())
            }

            url.startsWith("data:", ignoreCase = true) -> {
                saveDataUrlToDownloads(url, suggestedName, mimeType)
            }

            url.startsWith("http://", ignoreCase = true) ||
                url.startsWith("https://", ignoreCase = true) -> {
                enqueueSystemHttpDownload(url, userAgent, contentDisposition, mimeType, suggestedName)
            }

            else -> {
                Toast.makeText(this, "不支持的下载协议: $url", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun fetchBlobFromWebView(blobUrl: String, fileName: String, mimeType: String) {
        val safeUrl = org.json.JSONObject.quote(blobUrl)
        val safeName = org.json.JSONObject.quote(fileName)
        val safeMime = org.json.JSONObject.quote(mimeType)
        webView.post {
            webView.evaluateJavascript(
                "window.__stFetchBlobToAndroid && window.__stFetchBlobToAndroid($safeUrl, $safeName, $safeMime);",
                null
            )
        }
    }

    /**
     * 使用系统 DownloadManager 下载 HTTP/HTTPS 文件（自动附带酒馆 Cookie 与 User-Agent）
     */
    private fun enqueueSystemHttpDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        suggestedName: String
    ) {
        try {
            val fileName = sanitizeFileName(
                suggestedName.ifBlank {
                    URLUtil.guessFileName(url, contentDisposition, mimeType)
                },
                mimeType
            )

            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(fileName)
                setDescription("正在从 SillyTavern 导出文件…")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(true)

                if (!mimeType.isNullOrBlank()) {
                    setMimeType(mimeType)
                }
                if (!userAgent.isNullOrBlank()) {
                    addRequestHeader("User-Agent", userAgent)
                }
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrBlank()) {
                    addRequestHeader("Cookie", cookie)
                }

                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }

            val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            dm.enqueue(request)
            lastClickedDownloadFilename = null
            Toast.makeText(
                this,
                "已开始导出到系统「下载 (Downloads)」目录: $fileName",
                Toast.LENGTH_LONG
            ).show()
        } catch (e: Exception) {
            // 如果系统 DownloadManager 因特定原因失败，回退为前端 fetch 转 Base64 保存
            fetchBlobFromWebView(url, suggestedName, mimeType.orEmpty())
        }
    }

    /**
     * 将 DataURL (`data:image/png;base64,...` 或 `data:application/json;charset=utf-8,...`) 直接写入手机系统「下载 (Downloads)」目录
     */
    private fun saveDataUrlToDownloads(
        dataUrl: String,
        suggestedName: String?,
        fallbackMimeType: String?
    ) {
        Thread {
            try {
                val commaIndex = dataUrl.indexOf(',')
                if (commaIndex == -1) {
                    throw IllegalArgumentException("无效的 Data URL 格式")
                }

                val header = dataUrl.substring(5, commaIndex) // 去掉 "data:"
                val payload = dataUrl.substring(commaIndex + 1)
                val headerParts = header.split(";")
                val detectedMime = headerParts.firstOrNull()?.takeIf { it.contains("/") }
                    ?: fallbackMimeType?.takeIf { it.isNotBlank() }
                    ?: "application/octet-stream"
                val isBase64 = headerParts.any { it.equals("base64", ignoreCase = true) }

                val bytes: ByteArray = if (isBase64) {
                    Base64.decode(payload, Base64.DEFAULT)
                } else {
                    Uri.decode(payload).toByteArray(Charsets.UTF_8)
                }

                val finalFileName = sanitizeFileName(
                    suggestedName?.takeIf { it.isNotBlank() }
                        ?: lastClickedDownloadFilename?.takeIf { it.isNotBlank() }
                        ?: buildTimestampFileName(detectedMime),
                    detectedMime
                )
                lastClickedDownloadFilename = null

                writeBytesToPublicDownloads(finalFileName, detectedMime, bytes)

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "已导出到手机下载目录: Download/$finalFileName",
                        Toast.LENGTH_LONG
                    ).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "导出文件失败: ${e.localizedMessage}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }.start()
    }

    /**
     * 兼容 Android 7 ~ Android 14+ 将字节流写入系统公共 Downloads 目录
     */
    private fun writeBytesToPublicDownloads(fileName: String, mimeType: String, bytes: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("无法在系统下载目录创建文件")

            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
                out.flush()
            } ?: throw IllegalStateException("无法打开下载输出流")

            contentValues.clear()
            contentValues.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, contentValues, null, null)
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            if (!downloadsDir.exists()) {
                downloadsDir.mkdirs()
            }
            val outFile = File(downloadsDir, fileName)
            FileOutputStream(outFile).use { out ->
                out.write(bytes)
                out.flush()
            }
        }
    }

    private fun buildTimestampFileName(mimeType: String): String {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val ext = resolveExtensionFromMime(mimeType)
        return "SillyTavern_$timestamp.$ext"
    }

    private fun resolveExtensionFromMime(mimeType: String?): String {
        val normalized = mimeType?.lowercase(Locale.ROOT)?.substringBefore(";")?.trim().orEmpty()
        return when (normalized) {
            "application/json", "text/json" -> "json"
            "application/x-ndjson", "application/jsonl" -> "jsonl"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/jpeg" -> "jpg"
            "text/plain" -> "txt"
            else -> MimeTypeMap.getSingleton().getExtensionFromMimeType(normalized) ?: "dat"
        }
    }

    private fun sanitizeFileName(rawName: String, mimeType: String?): String {
        var cleaned = rawName.trim()
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        if (cleaned.isBlank() || cleaned.equals("download.bin", ignoreCase = true)) {
            cleaned = buildTimestampFileName(mimeType.orEmpty())
        }
        if (!cleaned.contains(".")) {
            val ext = resolveExtensionFromMime(mimeType)
            cleaned = "$cleaned.$ext"
        }
        return cleaned
    }

    /**
     * 供 WebView 内部调用的 Blob / DataURL 导出桥接类
     */
    inner class BlobDownloadBridge {
        @JavascriptInterface
        fun recordSuggestedFileName(name: String?) {
            if (!name.isNullOrBlank()) {
                lastClickedDownloadFilename = name.trim()
            }
        }

        @JavascriptInterface
        fun downloadBlobUrl(blobUrl: String?, suggestedName: String?) {
            if (blobUrl.isNullOrBlank()) return
            if (!suggestedName.isNullOrBlank()) {
                lastClickedDownloadFilename = suggestedName.trim()
            }
            fetchBlobFromWebView(blobUrl, suggestedName.orEmpty(), "")
        }

        @JavascriptInterface
        fun saveBase64Data(dataUrl: String?, suggestedName: String?, mimeType: String?) {
            if (dataUrl.isNullOrBlank()) return
            saveDataUrlToDownloads(dataUrl, suggestedName, mimeType)
        }

        @JavascriptInterface
        fun onBlobError(errorMsg: String?) {
            runOnUiThread {
                Toast.makeText(
                    this@MainActivity,
                    "导出数据时出错: ${errorMsg ?: "未知错误"}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    /**
     * 规范化并加载酒馆地址（若未写 http:// 或 https://，默认自动补全 http://）
     */
    private fun normalizeServerUrl(input: String): String {
        var url = input.trim()
        if (url.isEmpty()) return ""
        if (!url.startsWith("http://", ignoreCase = true) &&
            !url.startsWith("https://", ignoreCase = true)
        ) {
            url = "http://$url"
        }
        return url
    }

    /**
     * 供 WebView 内部调用的多账户密码免解锁自动填入与保存桥接类
     */
    inner class AccountManagerBridge {
        @JavascriptInterface
        fun getAccountsJson(): String {
            return buildAccountStateJsonString()
        }

        @JavascriptInterface
        fun saveAccountFromWeb(username: String?, password: String?) {
            val u = username?.trim().orEmpty()
            val p = password.orEmpty()
            if (p.isEmpty()) return
            val finalUser = u.ifEmpty { "默认用户" }
            upsertSavedAccount(finalUser, p, setAsDefault = true)
            runOnUiThread {
                Toast.makeText(
                    this@MainActivity,
                    "已保存账户：$finalUser",
                    Toast.LENGTH_SHORT
                ).show()
                refreshWebPasswordHelper()
            }
        }

        @JavascriptInterface
        fun selectDefaultAccountFromWeb(username: String?) {
            val u = username?.trim().orEmpty()
            if (u.isEmpty()) return
            prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, u).apply()
        }

        @JavascriptInterface
        fun setAutoFillFromWeb(enabled: Boolean) {
            prefs.edit().putBoolean(KEY_AUTO_FILL_ON_LOAD, enabled).apply()
        }

        @JavascriptInterface
        fun openAccountManagerFromWeb() {
            runOnUiThread {
                showAccountManagerDialog(onChanged = {
                    refreshWebPasswordHelper()
                })
            }
        }
    }

    /**
     * 读取本地持久化保存的所有账户列表
     */
    private fun loadSavedAccounts(): MutableList<SavedAccount> {
        val raw = prefs.getString(KEY_SAVED_ACCOUNTS_JSON, null).orEmpty()
        if (raw.isBlank()) return mutableListOf()
        val list = mutableListOf<SavedAccount>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val u = obj.optString("u").trim()
                val p = obj.optString("p")
                if (u.isNotEmpty() || p.isNotEmpty()) {
                    list.add(SavedAccount(u.ifEmpty { "默认用户" }, p))
                }
            }
        } catch (_: Exception) {
        }
        return list
    }

    private fun saveAccountsList(accounts: List<SavedAccount>) {
        val arr = JSONArray()
        for (acc in accounts) {
            val obj = JSONObject()
            obj.put("u", acc.username)
            obj.put("p", acc.password)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_ACCOUNTS_JSON, arr.toString()).apply()
    }

    private fun getDefaultSavedAccount(): SavedAccount? {
        val accounts = loadSavedAccounts()
        if (accounts.isEmpty()) return null
        val defUser = prefs.getString(KEY_DEFAULT_ACCOUNT_USER, null)?.trim().orEmpty()
        if (defUser.isNotEmpty()) {
            accounts.firstOrNull { it.username.equals(defUser, ignoreCase = true) }?.let {
                return it
            }
        }
        return accounts.first()
    }

    /**
     * 新增或更新账户（按用户名去重更新，并可设为默认自动填充账户）
     */
    private fun upsertSavedAccount(username: String, password: String, setAsDefault: Boolean) {
        val cleanUser = username.trim().ifEmpty { "默认用户" }
        val accounts = loadSavedAccounts()
        val idx = accounts.indexOfFirst { it.username.equals(cleanUser, ignoreCase = true) }
        if (idx >= 0) {
            accounts[idx] = SavedAccount(cleanUser, password)
        } else {
            accounts.add(0, SavedAccount(cleanUser, password))
        }
        saveAccountsList(accounts)
        if (setAsDefault || prefs.getString(KEY_DEFAULT_ACCOUNT_USER, null).isNullOrBlank()) {
            prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, cleanUser).apply()
        }
        authCache.clear()
    }

    private fun deleteSavedAccount(username: String) {
        val accounts = loadSavedAccounts()
        accounts.removeAll { it.username.equals(username, ignoreCase = true) }
        saveAccountsList(accounts)
        val currentDef = prefs.getString(KEY_DEFAULT_ACCOUNT_USER, null).orEmpty()
        if (currentDef.equals(username, ignoreCase = true)) {
            val nextDef = accounts.firstOrNull()?.username.orEmpty()
            prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, nextDef).apply()
        }
        authCache.clear()
    }

    private fun buildAccountStateJsonString(): String {
        val accounts = loadSavedAccounts()
        val defAcc = getDefaultSavedAccount()
        val autoFill = prefs.getBoolean(KEY_AUTO_FILL_ON_LOAD, true)
        val root = JSONObject()
        val arr = JSONArray()
        for (acc in accounts) {
            val o = JSONObject()
            o.put("u", acc.username)
            o.put("p", acc.password)
            arr.put(o)
        }
        root.put("accounts", arr)
        root.put("defaultUser", defAcc?.username.orEmpty())
        root.put("autoFill", autoFill)
        return root.toString()
    }

    private fun refreshWebPasswordHelper() {
        val stateJson = JSONObject.quote(buildAccountStateJsonString())
        webView.post {
            webView.evaluateJavascript(
                "window.__stUpdateAccountsState && window.__stUpdateAccountsState($stateJson);",
                null
            )
        }
    }

    /**
     * 在网页中注入多账户免解锁自动填入助手：
     * 1. 自动关闭密码框的手机系统密码保险箱触发（防止弹出“输入设备解锁码/锁屏密码”）；
     * 2. 当检测到页面存在密码输入框（如酒馆登录页）时，在密码框下方生成内嵌的「账户选择下拉框 + 记住账号密码勾选框 + 自动填入开关」；
     * 3. 打开登录页面时若已开启自动填入，直接把默认账户的账号和密码填进网页输入框，并触发 input/change 事件；
     * 4. 当用户勾选“记住账号和密码”并提交登录时，自动将输入的账号密码保存到 App 多账户列表中。
     */
    private fun injectPasswordHelperScript() {
        val initialStateJson = JSONObject.quote(buildAccountStateJsonString())
        val js = """
            (function() {
                window.__stAccountState = JSON.parse($initialStateJson);

                function setNativeInputValue(el, val) {
                    if (!el) return;
                    try {
                        var setter = Object.getOwnPropertyDescriptor(window.HTMLInputElement.prototype, 'value').set;
                        if (setter) {
                            setter.call(el, val);
                        } else {
                            el.value = val;
                        }
                    } catch (e) {
                        el.value = val;
                    }
                    el.dispatchEvent(new Event('input', { bubbles: true }));
                    el.dispatchEvent(new Event('change', { bubbles: true }));
                }

                function findUsernameInputForPassword(pwdInput) {
                    var container = pwdInput.closest('form') || pwdInput.parentElement?.parentElement?.parentElement || document.body;
                    var inputs = Array.from(container.querySelectorAll('input, select'));
                    var pwdIndex = inputs.indexOf(pwdInput);
                    var candidate = null;
                    for (var i = 0; i < inputs.length; i++) {
                        var inp = inputs[i];
                        if (inp === pwdInput) break;
                        var type = (inp.type || 'text').toLowerCase();
                        if ((type === 'text' || type === 'email' || type === 'tel' || inp.tagName === 'SELECT') &&
                            inp.offsetParent !== null && !inp.disabled && !inp.readOnly) {
                            candidate = inp;
                        }
                    }
                    return candidate;
                }

                function fillAccountToInputs(pwdInput, acc) {
                    if (!pwdInput || !acc) return;
                    var userInput = findUsernameInputForPassword(pwdInput);
                    if (userInput && acc.u && acc.u !== '默认用户') {
                        setNativeInputValue(userInput, acc.u);
                    }
                    setNativeInputValue(pwdInput, acc.p || '');
                }

                // 第一层隔离：检测是否已经进入 SillyTavern 主界面。
                // 一旦进入酒馆主界面，页面内的所有密码框均属于设置/扩展插件（如“嵌入API预载体”等），绝不再扫描、挂载或抓取。
                function isInMainTavernApp() {
                    return !!(
                        document.getElementById('sheld') ||
                        document.getElementById('send_form') ||
                        document.getElementById('top-settings-holder') ||
                        document.getElementById('extensions_settings') ||
                        document.getElementById('extensions_settings2') ||
                        document.getElementById('right-nav-panel') ||
                        document.getElementById('left-nav-panel') ||
                        document.getElementById('user-settings-block') ||
                        document.getElementById('chat')
                    );
                }

                // 第二层隔离：排除扩展插件/API密钥/注册/创建/修改密码等非登录用途的密码框
                function isExcludedNonLoginPasswordInput(pwdInput) {
                    if (!pwdInput) return true;
                    if (isInMainTavernApp()) return true;

                    // 若输入框位于扩展、设置、抽屉或 API 区域容器内，直接排除
                    if (pwdInput.closest('#extensions_settings, #extensions_settings2, .extension_container, .drawer-content, #rm_api_block, #api_div, #user-settings-block, .popup')) {
                        return true;
                    }

                    // 收集输入框自身属性与关联 label 文本进行关键词过滤
                    var labelText = '';
                    if (pwdInput.id) {
                        try {
                            var lbl = document.querySelector('label[for="' + pwdInput.id.replace(/"/g, '') + '"]');
                            if (lbl) labelText = lbl.textContent || '';
                        } catch (e) {}
                    }
                    var parentLabel = pwdInput.closest('label');
                    if (parentLabel) {
                        labelText += ' ' + (parentLabel.textContent || '');
                    }

                    var metaText = (
                        (pwdInput.id || '') + ' ' +
                        (pwdInput.name || '') + ' ' +
                        (pwdInput.placeholder || '') + ' ' +
                        (pwdInput.getAttribute('aria-label') || '') + ' ' +
                        labelText
                    ).toLowerCase();

                    var blockedKeywords = [
                        'api', 'key', 'secret', 'token', 'bearer', 'proxy', 'endpoint', 'webhook',
                        'plugin', 'extension', 'confirm', 'repeat', 'new-password', 'new_password',
                        'register', 'signup', 'sign-up', 'create',
                        '密钥', '令牌', '接口', '代理', '插件', '扩展', '预载', '嵌入',
                        '确认密码', '重复密码', '新密码', '注册', '创建'
                    ];
                    for (var i = 0; i < blockedKeywords.length; i++) {
                        if (metaText.indexOf(blockedKeywords[i]) !== -1) {
                            return true;
                        }
                    }

                    // 若同一表单/容器内存在 2 个及以上可见密码框，通常属于“创建账号/注册/修改密码（密码+确认密码）”，不按登录框处理
                    var scope = pwdInput.closest('form') || pwdInput.parentElement?.parentElement?.parentElement || document.body;
                    var visiblePwdCount = 0;
                    var allPwds = scope.querySelectorAll('input[type="password"]');
                    for (var j = 0; j < allPwds.length; j++) {
                        if (allPwds[j].offsetParent !== null) {
                            visiblePwdCount++;
                        }
                    }
                    if (visiblePwdCount >= 2) {
                        return true;
                    }

                    return false;
                }

                // 第三层隔离：仅在点击明确属于“登录”语义的按钮时才触发自动记住账号密码
                function isLikelyLoginSubmitButton(btn) {
                    if (!btn) return false;
                    var tag = (btn.tagName || '').toUpperCase();
                    var type = (btn.type || '').toLowerCase();
                    if (type === 'submit') return true;
                    if (tag !== 'BUTTON' && !(tag === 'INPUT' && type === 'button')) return false;

                    var btnText = (
                        (btn.textContent || '') + ' ' +
                        (btn.value || '') + ' ' +
                        (btn.id || '') + ' ' +
                        (btn.name || '') + ' ' +
                        (btn.getAttribute('aria-label') || '')
                    ).toLowerCase();

                    var loginKeywords = [
                        '登录', '登入', '进入', '验证', '解锁', '确定登录',
                        'login', 'log in', 'sign in', 'signin', 'enter', 'unlock', 'auth', 'submit'
                    ];
                    for (var i = 0; i < loginKeywords.length; i++) {
                        if (btnText.indexOf(loginKeywords[i]) !== -1) {
                            return true;
                        }
                    }
                    return false;
                }

                function attachHelperToPasswordInput(pwdInput) {
                    if (!pwdInput || pwdInput.dataset.stHelperAttached === '1') return;
                    if (isExcludedNonLoginPasswordInput(pwdInput)) {
                        return;
                    }

                    pwdInput.dataset.stHelperAttached = '1';
                    pwdInput.setAttribute('autocomplete', 'new-password');
                    pwdInput.setAttribute('data-lpignore', 'true');

                    var bar = document.createElement('div');
                    bar.className = '__st_account_helper_bar';
                    bar.style.cssText = 'margin-top:8px;margin-bottom:8px;padding:10px 12px;background:rgba(28,26,36,0.92);border:1px solid rgba(212,163,89,0.45);border-radius:8px;color:#EAE6F2;font-size:13px;text-align:left;line-height:1.5;box-shadow:0 4px 12px rgba(0,0,0,0.35);';

                    // 第一行：下拉选择已存账户 + 填入按钮 + 管理按钮
                    var rowTop = document.createElement('div');
                    rowTop.style.cssText = 'display:flex;align-items:center;gap:6px;flex-wrap:wrap;';

                    var selectEl = document.createElement('select');
                    selectEl.style.cssText = 'flex:1;min-width:130px;padding:5px 8px;background:#121017;color:#F3C278;border:1px solid #453F59;border-radius:6px;font-size:13px;outline:none;';

                    var btnFill = document.createElement('button');
                    btnFill.type = 'button';
                    btnFill.textContent = '填入密码';
                    btnFill.style.cssText = 'padding:5px 10px;background:#D4A359;color:#15131B;border:none;border-radius:6px;font-weight:bold;font-size:12.5px;cursor:pointer;';

                    var btnManage = document.createElement('button');
                    btnManage.type = 'button';
                    btnManage.textContent = '管理';
                    btnManage.style.cssText = 'padding:5px 8px;background:#2C2838;color:#CFC9DC;border:1px solid #453F59;border-radius:6px;font-size:12px;cursor:pointer;';

                    rowTop.appendChild(selectEl);
                    rowTop.appendChild(btnFill);
                    rowTop.appendChild(btnManage);

                    // 第二行：记住账号和密码 + 打开网页自动填入
                    var rowBottom = document.createElement('div');
                    rowBottom.style.cssText = 'display:flex;align-items:center;justify-content:space-between;margin-top:8px;flex-wrap:wrap;gap:8px;font-size:12.5px;color:#CFC9DC;';

                    var lblRemember = document.createElement('label');
                    lblRemember.style.cssText = 'display:inline-flex;align-items:center;gap:5px;cursor:pointer;user-select:none;';
                    var cbRemember = document.createElement('input');
                    cbRemember.type = 'checkbox';
                    cbRemember.checked = true;
                    lblRemember.appendChild(cbRemember);
                    lblRemember.appendChild(document.createTextNode('登录时记住账号和密码'));

                    var lblAuto = document.createElement('label');
                    lblAuto.style.cssText = 'display:inline-flex;align-items:center;gap:5px;cursor:pointer;user-select:none;';
                    var cbAuto = document.createElement('input');
                    cbAuto.type = 'checkbox';
                    cbAuto.checked = !!(window.__stAccountState && window.__stAccountState.autoFill);
                    lblAuto.appendChild(cbAuto);
                    lblAuto.appendChild(document.createTextNode('打开时自动填入'));

                    rowBottom.appendChild(lblRemember);
                    rowBottom.appendChild(lblAuto);

                    bar.appendChild(rowTop);
                    bar.appendChild(rowBottom);

                    if (pwdInput.parentNode) {
                        pwdInput.parentNode.insertBefore(bar, pwdInput.nextSibling);
                    }

                    function renderSelectOptions() {
                        var st = window.__stAccountState || { accounts: [], defaultUser: '', autoFill: true };
                        var list = st.accounts || [];
                        selectEl.innerHTML = '';
                        cbAuto.checked = !!st.autoFill;

                        if (list.length === 0) {
                            var optEmpty = document.createElement('option');
                            optEmpty.value = '';
                            optEmpty.textContent = '暂无已存账户 (输入登录自动保存)';
                            selectEl.appendChild(optEmpty);
                            btnFill.style.display = 'none';
                        } else {
                            btnFill.style.display = 'inline-block';
                            for (var i = 0; i < list.length; i++) {
                                var item = list[i];
                                var opt = document.createElement('option');
                                opt.value = String(i);
                                opt.textContent = '账户：' + item.u;
                                if (st.defaultUser && item.u.toLowerCase() === st.defaultUser.toLowerCase()) {
                                    opt.selected = true;
                                }
                                selectEl.appendChild(opt);
                            }
                        }
                    }

                    renderSelectOptions();
                    bar.__stRenderSelect = renderSelectOptions;

                    // 初次挂载时若开启了“打开时自动填入”，立即自动把默认账户填进输入框
                    var initState = window.__stAccountState || {};
                    var initList = initState.accounts || [];
                    if (initState.autoFill && initList.length > 0 && !pwdInput.value) {
                        var idx = parseInt(selectEl.value || '0', 10);
                        var targetAcc = initList[idx] || initList[0];
                        if (targetAcc) {
                            fillAccountToInputs(pwdInput, targetAcc);
                        }
                    }

                    // 切换下拉框账户时立即自动填入对应账号密码
                    selectEl.addEventListener('change', function() {
                        var list = (window.__stAccountState && window.__stAccountState.accounts) || [];
                        var idx = parseInt(selectEl.value || '0', 10);
                        var acc = list[idx];
                        if (acc) {
                            fillAccountToInputs(pwdInput, acc);
                            if (window.STAccountBridge) {
                                window.STAccountBridge.selectDefaultAccountFromWeb(acc.u);
                            }
                        }
                    });

                    btnFill.addEventListener('click', function() {
                        var list = (window.__stAccountState && window.__stAccountState.accounts) || [];
                        var idx = parseInt(selectEl.value || '0', 10);
                        var acc = list[idx] || list[0];
                        if (acc) {
                            fillAccountToInputs(pwdInput, acc);
                        }
                    });

                    btnManage.addEventListener('click', function() {
                        if (window.STAccountBridge) {
                            window.STAccountBridge.openAccountManagerFromWeb();
                        }
                    });

                    cbAuto.addEventListener('change', function() {
                        if (window.__stAccountState) {
                            window.__stAccountState.autoFill = cbAuto.checked;
                        }
                        if (window.STAccountBridge) {
                            window.STAccountBridge.setAutoFillFromWeb(cbAuto.checked);
                        }
                    });

                    // 捕获用户提交登录动作（表单 submit、回车键、点击明确的登录按钮），自动保存账号和密码
                    function tryCaptureAndSave() {
                        if (!cbRemember.checked) return;
                        if (isInMainTavernApp()) return;
                        var pVal = pwdInput.value || '';
                        if (!pVal) return;
                        var uInput = findUsernameInputForPassword(pwdInput);
                        var uVal = (uInput && uInput.value) ? uInput.value.trim() : '默认用户';
                        if (window.STAccountBridge) {
                            window.STAccountBridge.saveAccountFromWeb(uVal, pVal);
                        }
                    }

                    var form = pwdInput.closest('form');
                    if (form) {
                        form.addEventListener('submit', tryCaptureAndSave, true);
                    }
                    pwdInput.addEventListener('keydown', function(e) {
                        if (e.key === 'Enter' || e.keyCode === 13) {
                            tryCaptureAndSave();
                        }
                    }, true);

                    var scope = form || pwdInput.parentElement?.parentElement?.parentElement || document.body;
                    scope.addEventListener('click', function(e) {
                        var t = e.target;
                        while (t && t !== scope) {
                            if (t !== btnFill && t !== btnManage && isLikelyLoginSubmitButton(t)) {
                                tryCaptureAndSave();
                                break;
                            }
                            t = t.parentElement;
                        }
                    }, true);
                }

                function scanPasswordInputs() {
                    // 已经进入酒馆主界面后彻底停止扫描，并移除任何历史残留条，避免影响扩展插件
                    if (isInMainTavernApp()) {
                        var staleBars = document.querySelectorAll('.__st_account_helper_bar');
                        for (var k = 0; k < staleBars.length; k++) {
                            if (staleBars[k].parentNode) {
                                staleBars[k].parentNode.removeChild(staleBars[k]);
                            }
                        }
                        return;
                    }
                    var pwdInputs = document.querySelectorAll('input[type="password"]');
                    for (var i = 0; i < pwdInputs.length; i++) {
                        var inp = pwdInputs[i];
                        if (inp.offsetParent !== null) {
                            attachHelperToPasswordInput(inp);
                        }
                    }
                }

                window.__stUpdateAccountsState = function(newJsonStr) {
                    try {
                        window.__stAccountState = JSON.parse(newJsonStr);
                        var bars = document.querySelectorAll('.__st_account_helper_bar');
                        for (var i = 0; i < bars.length; i++) {
                            if (bars[i].__stRenderSelect) {
                                bars[i].__stRenderSelect();
                            }
                        }
                    } catch (e) {}
                };

                scanPasswordInputs();
                if (!window.__stPasswordObserverAdded) {
                    window.__stPasswordObserverAdded = true;
                    var obs = new MutationObserver(function() {
                        scanPasswordInputs();
                    });
                    if (document.body) {
                        obs.observe(document.body, { childList: true, subtree: true });
                    }
                }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    /**
     * 弹出酒馆账号密码输入框（用于云酒馆 / 开启 basicAuthMode 的公网酒馆）
     * 支持：
     * 1. 顶部下拉框一键选择已保存的多账户并自动填入；
     * 2. 手动输入时勾选“记住此账号和密码”；
     * 3. 勾选“下次自动使用默认账户登录”；
     * 4. 直接打开账户管理器增删改账户。
     */
    private fun showHttpAuthDialog(
        handler: HttpAuthHandler,
        host: String,
        realm: String,
        onCredentials: (String, String) -> Unit
    ) {
        val accounts = loadSavedAccounts()
        val defaultAccount = getDefaultSavedAccount()

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(12), dp(22), dp(4))
        }

        val etUser = EditText(this).apply {
            hint = "用户名"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val etPass = EditText(this).apply {
            hint = "密码"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }

        // 若已有保存的账户，顶部提供“选择已存账户”下拉框，点选立刻自动填好账号密码
        if (accounts.isNotEmpty()) {
            val tvSelectLabel = TextView(this).apply {
                text = "选择已保存的账户（点选自动填密码）："
                textSize = 12.5f
                setPadding(0, 0, 0, dp(4))
            }
            val spinner = Spinner(this)
            val labels = accounts.map { "账户：${it.username}" }
            val adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
            )
            spinner.adapter = adapter

            val defaultIdx = if (defaultAccount != null) {
                accounts.indexOfFirst {
                    it.username.equals(defaultAccount.username, ignoreCase = true)
                }.coerceAtLeast(0)
            } else {
                0
            }
            spinner.setSelection(defaultIdx)
            etUser.setText(accounts[defaultIdx].username)
            etPass.setText(accounts[defaultIdx].password)

            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    val acc = accounts.getOrNull(position) ?: return
                    etUser.setText(acc.username)
                    etPass.setText(acc.password)
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }

            container.addView(tvSelectLabel)
            container.addView(spinner)
        }

        container.addView(etUser)
        container.addView(etPass)

        val cbRemember = CheckBox(this).apply {
            text = "记住此账号和密码（存到多账户列表）"
            isChecked = true
            textSize = 13f
        }
        val cbAutoLogin = CheckBox(this).apply {
            text = "下次打开直接用此账户自动登录"
            isChecked = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
            textSize = 13f
        }
        container.addView(cbRemember)
        container.addView(cbAutoLogin)

        AlertDialog.Builder(this)
            .setTitle("酒馆需要登录 ($host)")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("登录") { _, _ ->
                val user = etUser.text?.toString()?.trim().orEmpty()
                val pass = etPass.text?.toString().orEmpty()
                prefs.edit().putBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, cbAutoLogin.isChecked).apply()
                if (cbRemember.isChecked && (user.isNotEmpty() || pass.isNotEmpty())) {
                    upsertSavedAccount(user.ifEmpty { "默认用户" }, pass, setAsDefault = true)
                } else if (user.isNotEmpty()) {
                    prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, user).apply()
                }
                onCredentials(user, pass)
                handler.proceed(user, pass)
            }
            .setNeutralButton("管理账户") { _, _ ->
                showAccountManagerDialog(onChanged = {
                    showHttpAuthDialog(handler, host, realm, onCredentials)
                })
            }
            .setNegativeButton("取消") { _, _ -> handler.cancel() }
            .show()
    }

    /**
     * 小齿轮设置里的「多账户管理 / 编辑弹窗」：
     * 支持查看所有已保存账户、切换默认自动填充账户、新增账户、修改账号密码、删除账户。
     */
    private fun showAccountManagerDialog(onChanged: (() -> Unit)? = null) {
        val accounts = loadSavedAccounts()
        val defaultUser = getDefaultSavedAccount()?.username.orEmpty()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }

        val cbAutoFillWeb = CheckBox(this).apply {
            text = "打开网页登录页时自动填入默认账户密码"
            isChecked = prefs.getBoolean(KEY_AUTO_FILL_ON_LOAD, true)
            textSize = 13.5f
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean(KEY_AUTO_FILL_ON_LOAD, isChecked).apply()
                onChanged?.invoke()
            }
        }
        val cbAutoLoginHttp = CheckBox(this).apply {
            text = "遇到弹窗认证时自动使用默认账户登录"
            isChecked = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
            textSize = 13.5f
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, isChecked).apply()
            }
        }
        root.addView(cbAutoFillWeb)
        root.addView(cbAutoLoginHttp)

        val listTitle = TextView(this).apply {
            text = if (accounts.isEmpty()) {
                "\n当前还没有保存的账户。\n你可以点下方「+ 新增账户」提前填好，或在登录页面勾选「记住账号和密码」。"
            } else {
                "\n点击账户可设为「默认填入」或编辑/删除（当前共 ${accounts.size} 个）："
            }
            textSize = 13f
            setPadding(0, dp(4), 0, dp(8))
        }
        root.addView(listTitle)

        var managerDialog: AlertDialog? = null

        for (acc in accounts) {
            val isDefault = acc.username.equals(defaultUser, ignoreCase = true)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }

            val tvInfo = TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f
                )
                text = if (isDefault) "★ ${acc.username}  (默认自动填入)" else "   ${acc.username}"
                textSize = 14.5f
                setOnClickListener {
                    prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, acc.username).apply()
                    authCache.clear()
                    Toast.makeText(
                        this@MainActivity,
                        "已将「${acc.username}」设为默认自动填入账户",
                        Toast.LENGTH_SHORT
                    ).show()
                    managerDialog?.dismiss()
                    onChanged?.invoke()
                    showAccountManagerDialog(onChanged)
                }
            }

            val btnEdit = Button(this).apply {
                text = "编辑"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    managerDialog?.dismiss()
                    showAddOrEditAccountDialog(existing = acc) {
                        onChanged?.invoke()
                        showAccountManagerDialog(onChanged)
                    }
                }
            }

            val btnDel = Button(this).apply {
                text = "删除"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    deleteSavedAccount(acc.username)
                    Toast.makeText(
                        this@MainActivity,
                        "已删除账户：${acc.username}",
                        Toast.LENGTH_SHORT
                    ).show()
                    managerDialog?.dismiss()
                    onChanged?.invoke()
                    showAccountManagerDialog(onChanged)
                }
            }

            row.addView(tvInfo)
            row.addView(btnEdit)
            row.addView(btnDel)
            root.addView(row)
        }

        managerDialog = AlertDialog.Builder(this)
            .setTitle("多账户管理 (免设备解锁码自动填充)")
            .setView(root)
            .setPositiveButton("+ 新增账户") { _, _ ->
                showAddOrEditAccountDialog(existing = null) {
                    onChanged?.invoke()
                    showAccountManagerDialog(onChanged)
                }
            }
            .setNegativeButton("完成") { _, _ ->
                onChanged?.invoke()
            }
            .create()

        managerDialog.show()
    }

    /**
     * 新增或编辑单个账户弹窗
     */
    private fun showAddOrEditAccountDialog(
        existing: SavedAccount?,
        onSaved: () -> Unit
    ) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(4))
        }
        val etUser = EditText(this).apply {
            hint = "账号 / 用户名（若酒馆只有密码框可填“默认用户”）"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
            setText(existing?.username.orEmpty())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val etPass = EditText(this).apply {
            hint = "密码"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setSingleLine()
            setText(existing?.password.orEmpty())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val cbSetDefault = CheckBox(this).apply {
            text = "设为默认自动填入账户"
            isChecked = true
            textSize = 13.5f
        }
        container.addView(etUser)
        container.addView(etPass)
        container.addView(cbSetDefault)

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "新增酒馆账户" else "编辑账户：${existing.username}")
            .setView(container)
            .setPositiveButton("保存") { _, _ ->
                val newUser = etUser.text?.toString()?.trim().orEmpty().ifEmpty { "默认用户" }
                val newPass = etPass.text?.toString().orEmpty()
                if (newPass.isEmpty()) {
                    Toast.makeText(this, "密码不能为空", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (existing != null && !existing.username.equals(newUser, ignoreCase = true)) {
                    deleteSavedAccount(existing.username)
                }
                upsertSavedAccount(newUser, newPass, setAsDefault = cbSetDefault.isChecked)
                Toast.makeText(this, "已保存账户：$newUser", Toast.LENGTH_SHORT).show()
                onSaved()
            }
            .setNegativeButton("取消") { _, _ ->
                onSaved()
            }
            .show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    /**
     * 判断地址是否为「手机自己」的回环地址（127.0.0.1 / localhost / 0.0.0.0）。
     * 手机里的 127.0.0.1 指向手机本身，所以永远无法访问电脑上的酒馆，必须改成电脑的局域网 IP。
     */
    private fun isLoopbackHost(url: String): Boolean {
        if (url.isBlank()) return false
        val host = try {
            Uri.parse(url).host?.lowercase(Locale.ROOT).orEmpty()
        } catch (e: Exception) {
            ""
        }
        return host == "127.0.0.1" || host == "localhost" || host == "::1" || host == "0.0.0.0"
    }

    private fun loadTavernUrl(rawUrl: String) {
        val finalUrl = normalizeServerUrl(rawUrl)
        if (finalUrl.isEmpty()) {
            showSettingsDialog(isFirstLaunch = true)
            return
        }
        webView.loadUrl(finalUrl)
    }

    /**
     * 当无法连接到局域网酒馆服务器时展示的内置深色引导页
     */
    private fun renderOfflineErrorPage(failingUrl: String, errorDescription: String) {
        val html = """
            <!DOCTYPE html>
            <html lang="zh-CN">
            <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <title>连接酒馆失败</title>
                <style>
                    body {
                        margin: 0;
                        padding: 24px;
                        background: #131218;
                        color: #EAE6F2;
                        font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                        display: flex;
                        flex-direction: column;
                        align-items: center;
                        justify-content: center;
                        min-height: 85vh;
                        text-align: center;
                    }
                    .card {
                        max-width: 420px;
                        background: #1E1C26;
                        border: 1px solid #353144;
                        border-radius: 14px;
                        padding: 24px 20px;
                        box-shadow: 0 8px 24px rgba(0,0,0,0.45);
                    }
                    h2 {
                        margin: 0 0 10px;
                        font-size: 19px;
                        color: #F3C278;
                    }
                    p {
                        margin: 8px 0;
                        font-size: 13.5px;
                        line-height: 1.6;
                        color: #BDB7CC;
                        word-break: break-all;
                    }
                    .code {
                        display: inline-block;
                        background: #121017;
                        padding: 4px 8px;
                        border-radius: 6px;
                        color: #E8A855;
                        font-family: monospace;
                        font-size: 12.5px;
                    }
                    .tips {
                        text-align: left;
                        margin-top: 14px;
                        padding: 12px;
                        background: #16141D;
                        border-radius: 8px;
                        font-size: 12.5px;
                        color: #9E97B0;
                    }
                    .btn {
                        margin-top: 16px;
                        display: inline-block;
                        background: #D4A359;
                        color: #15131B;
                        font-weight: 600;
                        padding: 10px 20px;
                        border-radius: 8px;
                        text-decoration: none;
                        font-size: 14px;
                    }
                </style>
            </head>
            <body>
                <div class="card">
                    <h2>未连接到SillyTavern</h2>
                    <p>当前地址：<span class="code">$failingUrl</span></p>
                    <p>错误信息：$errorDescription</p>
                    <div class="tips">
                        <strong>排查建议：</strong><br/>
                        点击屏幕<strong>右上角半透明小齿轮</strong>（或<strong>摇一摇手机</strong>）修改 IP 与端口。
                    </div>
                    <a class="btn" href="$failingUrl">重新连接</a>
                </div>
            </body>
            </html>
        """.trimIndent()
        webView.loadDataWithBaseURL(failingUrl, html, "text/html", "UTF-8", failingUrl)
    }

    /**
     * 弹出酒馆地址管理与防息屏设置窗口
     * - 首次启动时必须填写或确认酒馆地址
     * - 平时可通过右上角半透明小按钮或“摇一摇手机”随时呼出
     */
    private fun showSettingsDialog(isFirstLaunch: Boolean) {
        if (settingsDialog?.isShowing == true) return

        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null)
        val tvSettingsClockTime = dialogView.findViewById<TextView>(R.id.tvSettingsClockTime)
        val tvSettingsClockDate = dialogView.findViewById<TextView>(R.id.tvSettingsClockDate)
        val etServerUrl = dialogView.findViewById<EditText>(R.id.etServerUrl)
        val tvSavedAccountsSummary = dialogView.findViewById<TextView>(R.id.tvSavedAccountsSummary)
        val btnManageAccounts = dialogView.findViewById<Button>(R.id.btnManageAccounts)
        val switchKeepScreenOn = dialogView.findViewById<SwitchCompat>(R.id.switchKeepScreenOn)
        val switchKeepBgAlive = dialogView.findViewById<SwitchCompat>(R.id.switchKeepBgAlive)
        val switchBackInPageNav = dialogView.findViewById<SwitchCompat>(R.id.switchBackInPageNav)
        val switchOpenExternalBrowser = dialogView.findViewById<SwitchCompat>(R.id.switchOpenExternalBrowser)
        val switchShowBattery = dialogView.findViewById<SwitchCompat>(R.id.switchShowBattery)
        val layoutBatterySize = dialogView.findViewById<LinearLayout>(R.id.layoutBatterySize)
        val tvBatterySizeValue = dialogView.findViewById<TextView>(R.id.tvBatterySizeValue)
        val seekBatterySize = dialogView.findViewById<SeekBar>(R.id.seekBatterySize)
        val switchShowTime = dialogView.findViewById<SwitchCompat>(R.id.switchShowTime)
        val layoutTimeSize = dialogView.findViewById<LinearLayout>(R.id.layoutTimeSize)
        val tvTimeSizeValue = dialogView.findViewById<TextView>(R.id.tvTimeSizeValue)
        val seekTimeSize = dialogView.findViewById<SeekBar>(R.id.seekTimeSize)
        val switchTime12h = dialogView.findViewById<SwitchCompat>(R.id.switchTime12h)
        val switchShowFloatingBtn = dialogView.findViewById<SwitchCompat>(R.id.switchShowFloatingBtn)
        val switchTriggerShake = dialogView.findViewById<SwitchCompat>(R.id.switchTriggerShake)
        val switchTriggerTripleTap = dialogView.findViewById<SwitchCompat>(R.id.switchTriggerTripleTap)

        fun updateAccountsSummaryText() {
            val list = loadSavedAccounts()
            val def = getDefaultSavedAccount()
            tvSavedAccountsSummary.text = if (list.isEmpty()) {
                "已保存账户：0 个"
            } else {
                "已保存账户：${list.size} 个（默认：${def?.username.orEmpty()}）"
            }
        }
        updateAccountsSummaryText()

        btnManageAccounts.setOnClickListener {
            showAccountManagerDialog(onChanged = {
                updateAccountsSummaryText()
                refreshWebPasswordHelper()
            })
        }

        val currentUrl = prefs.getString(KEY_SERVER_URL, null)
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_URL_TEMPLATE
        etServerUrl.setText(currentUrl)
        etServerUrl.setSelection(etServerUrl.text.length)

        switchKeepScreenOn.isChecked = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        switchKeepBgAlive.isChecked = prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)
        switchBackInPageNav.isChecked = prefs.getBoolean(KEY_BACK_IN_PAGE_NAV, true)
        switchOpenExternalBrowser.isChecked = prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)

        val currentShowBattery = prefs.getBoolean(KEY_SHOW_BATTERY, true)
        switchShowBattery.isChecked = currentShowBattery
        layoutBatterySize.visibility = if (currentShowBattery) View.VISIBLE else View.GONE

        val currentBatterySizeSp = prefs.getInt(KEY_BATTERY_SIZE_SP, BATTERY_DEFAULT_SIZE_SP)
            .coerceIn(BATTERY_MIN_SIZE_SP, BATTERY_MAX_SIZE_SP)
        seekBatterySize.max = BATTERY_MAX_SIZE_SP - BATTERY_MIN_SIZE_SP
        seekBatterySize.progress = currentBatterySizeSp - BATTERY_MIN_SIZE_SP
        tvBatterySizeValue.text = "字号：${currentBatterySizeSp}sp"

        val currentShowTime = prefs.getBoolean(KEY_SHOW_TIME, true)
        switchShowTime.isChecked = currentShowTime
        layoutTimeSize.visibility = if (currentShowTime) View.VISIBLE else View.GONE

        val currentTimeSizeSp = prefs.getInt(KEY_TIME_SIZE_SP, TIME_DEFAULT_SIZE_SP)
            .coerceIn(TIME_MIN_SIZE_SP, TIME_MAX_SIZE_SP)
        seekTimeSize.max = TIME_MAX_SIZE_SP - TIME_MIN_SIZE_SP
        seekTimeSize.progress = currentTimeSizeSp - TIME_MIN_SIZE_SP
        tvTimeSizeValue.text = "字号：${currentTimeSizeSp}sp"

        val currentTime12h = prefs.getBoolean(KEY_TIME_12H_FORMAT, false)
        switchTime12h.isChecked = currentTime12h

        ensureAtLeastOneTriggerEnabled()
        switchShowFloatingBtn.isChecked = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
        switchTriggerShake.isChecked = prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
        switchTriggerTripleTap.isChecked = prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)

        // 设置面板顶部实时大时钟（带秒，跟随 12/24 小时制设置）
        fun updateSettingsClock() {
            tvSettingsClockTime.text = formatClockText(
                includeSeconds = true,
                is12Hour = switchTime12h.isChecked
            )
            tvSettingsClockDate.text = formatClockDate()
        }
        val settingsClockRunnable = object : Runnable {
            override fun run() {
                updateSettingsClock()
                mainHandler.postDelayed(this, 1000L)
            }
        }
        updateSettingsClock()
        mainHandler.postDelayed(settingsClockRunnable, 1000L)

        // 实时切换保持屏幕常亮开关（拨动滑块立即生效并持久化保存，无需点“保存并连接”）
        switchKeepScreenOn.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, isChecked).apply()
            applyKeepScreenOn(isChecked)
            val msgRes = if (isChecked) R.string.screen_on_enabled else R.string.screen_on_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时切换强制后台运行开关（拨动滑块立即生效并持久化保存，无需点“保存并连接”）
        switchKeepBgAlive.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_KEEP_BG_ALIVE, isChecked).apply()
            applyKeepBackgroundAlive(isChecked, askBatteryOptimization = isChecked)
            val msgRes = if (isChecked) R.string.bg_alive_enabled else R.string.bg_alive_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时切换“侧滑/返回键联动页面内返回”开关
        switchBackInPageNav.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_BACK_IN_PAGE_NAV, isChecked).apply()
            val msgRes = if (isChecked) R.string.back_in_page_enabled else R.string.back_in_page_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时切换“在浏览器打开跳转网站”开关（拨动滑块立即生效并持久化保存）
        switchOpenExternalBrowser.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_OPEN_EXTERNAL_BROWSER, isChecked).apply()
            val msgRes = if (isChecked) R.string.external_browser_enabled else R.string.external_browser_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时切换电量百分比显示开关（拨动滑块立即生效并持久化保存）
        switchShowBattery.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_BATTERY, isChecked).apply()
            layoutBatterySize.visibility = if (isChecked) View.VISIBLE else View.GONE
            applyBatteryVisibility(isChecked)
            val msgRes = if (isChecked) R.string.battery_enabled else R.string.battery_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时调节电量百分比字号大小（拖动进度条立即生效并持久化保存）
        seekBatterySize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sizeSp = BATTERY_MIN_SIZE_SP + progress
                tvBatterySizeValue.text = "字号：${sizeSp}sp"
                if (fromUser) {
                    prefs.edit().putInt(KEY_BATTERY_SIZE_SP, sizeSp).apply()
                    applyBatteryTextSize(sizeSp)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 实时切换时间浮标显示开关
        switchShowTime.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_TIME, isChecked).apply()
            layoutTimeSize.visibility = if (isChecked) View.VISIBLE else View.GONE
            applyTimeVisibility(isChecked)
            val msgRes = if (isChecked) R.string.time_enabled else R.string.time_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 实时调节时间浮标字号大小
        seekTimeSize.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sizeSp = TIME_MIN_SIZE_SP + progress
                tvTimeSizeValue.text = "字号：${sizeSp}sp"
                if (fromUser) {
                    prefs.edit().putInt(KEY_TIME_SIZE_SP, sizeSp).apply()
                    applyTimeTextSize(sizeSp)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 实时切换 12/24 小时制（同时刷新顶部大时钟与屏幕时间浮标）
        switchTime12h.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_TIME_12H_FORMAT, isChecked).apply()
            updateSettingsClock()
            updateFloatingTimeText()
        }

        // 设置呼出方式（小齿轮 / 摇一摇 / 三连击）：可多选，但至少保留一项
        var revertingTriggerSwitch = false
        fun rejectIfNoneLeft(switchView: SwitchCompat, isChecked: Boolean): Boolean {
            if (isChecked) return false
            val anyOtherChecked =
                (switchView !== switchShowFloatingBtn && switchShowFloatingBtn.isChecked) ||
                    (switchView !== switchTriggerShake && switchTriggerShake.isChecked) ||
                    (switchView !== switchTriggerTripleTap && switchTriggerTripleTap.isChecked)
            if (!anyOtherChecked) {
                revertingTriggerSwitch = true
                switchView.isChecked = true
                revertingTriggerSwitch = false
                Toast.makeText(
                    this,
                    getString(R.string.trigger_min_one_toast),
                    Toast.LENGTH_SHORT
                ).show()
                return true
            }
            return false
        }

        switchShowFloatingBtn.setOnCheckedChangeListener { _, isChecked ->
            if (revertingTriggerSwitch) return@setOnCheckedChangeListener
            if (rejectIfNoneLeft(switchShowFloatingBtn, isChecked)) return@setOnCheckedChangeListener
            prefs.edit().putBoolean(KEY_SHOW_FLOATING_BTN, isChecked).apply()
            applyFloatingButtonVisibility(isChecked)
        }

        switchTriggerShake.setOnCheckedChangeListener { _, isChecked ->
            if (revertingTriggerSwitch) return@setOnCheckedChangeListener
            if (rejectIfNoneLeft(switchTriggerShake, isChecked)) return@setOnCheckedChangeListener
            prefs.edit().putBoolean(KEY_TRIGGER_SHAKE, isChecked).apply()
            updateShakeSensorRegistration()
            val msgRes = if (isChecked) R.string.shake_enabled else R.string.shake_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        switchTriggerTripleTap.setOnCheckedChangeListener { _, isChecked ->
            if (revertingTriggerSwitch) return@setOnCheckedChangeListener
            if (rejectIfNoneLeft(switchTriggerTripleTap, isChecked)) return@setOnCheckedChangeListener
            prefs.edit().putBoolean(KEY_TRIGGER_TRIPLE_TAP, isChecked).apply()
            val msgRes = if (isChecked) R.string.triple_tap_enabled else R.string.triple_tap_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(R.string.settings_title)
            .setView(dialogView)
            .setCancelable(!isFirstLaunch)
            .setPositiveButton(R.string.btn_save_and_load, null)

        if (!isFirstLaunch) {
            builder.setNeutralButton(R.string.btn_reload) { _, _ ->
                webView.reload()
            }
            builder.setNegativeButton(R.string.btn_cancel, null)
        }

        val dialog = builder.create()
        dialog.setOnShowListener {
            val positiveBtn = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            positiveBtn.setOnClickListener {
                val rawInput = etServerUrl.text?.toString()?.trim().orEmpty()
                val normalized = normalizeServerUrl(rawInput)
                if (normalized.isEmpty()) {
                    Toast.makeText(
                        this,
                        getString(R.string.url_empty_toast),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnClickListener
                }

                // 127.0.0.1 / localhost 在手机里指向手机自己，连不到电脑上的酒馆，直接拦截并给出正确写法
                if (isLoopbackHost(normalized)) {
                    Toast.makeText(
                        this,
                        "127.0.0.1 和 localhost 指的是手机自己，连不到电脑上的酒馆。\n请填写电脑的局域网 IP，例如 http://192.168.1.100:8000",
                        Toast.LENGTH_LONG
                    ).show()
                    return@setOnClickListener
                }

                val chosenBatterySizeSp = BATTERY_MIN_SIZE_SP + seekBatterySize.progress
                val chosenTimeSizeSp = TIME_MIN_SIZE_SP + seekTimeSize.progress
                prefs.edit()
                    .putString(KEY_SERVER_URL, normalized)
                    .putBoolean(KEY_KEEP_SCREEN_ON, switchKeepScreenOn.isChecked)
                    .putBoolean(KEY_KEEP_BG_ALIVE, switchKeepBgAlive.isChecked)
                    .putBoolean(KEY_BACK_IN_PAGE_NAV, switchBackInPageNav.isChecked)
                    .putBoolean(KEY_OPEN_EXTERNAL_BROWSER, switchOpenExternalBrowser.isChecked)
                    .putBoolean(KEY_SHOW_FLOATING_BTN, switchShowFloatingBtn.isChecked)
                    .putBoolean(KEY_TRIGGER_SHAKE, switchTriggerShake.isChecked)
                    .putBoolean(KEY_TRIGGER_TRIPLE_TAP, switchTriggerTripleTap.isChecked)
                    .putBoolean(KEY_SHOW_BATTERY, switchShowBattery.isChecked)
                    .putInt(KEY_BATTERY_SIZE_SP, chosenBatterySizeSp)
                    .putBoolean(KEY_SHOW_TIME, switchShowTime.isChecked)
                    .putInt(KEY_TIME_SIZE_SP, chosenTimeSizeSp)
                    .putBoolean(KEY_TIME_12H_FORMAT, switchTime12h.isChecked)
                    .apply()

                applyKeepScreenOn(switchKeepScreenOn.isChecked)
                applyKeepBackgroundAlive(
                    switchKeepBgAlive.isChecked,
                    askBatteryOptimization = switchKeepBgAlive.isChecked
                )
                applyFloatingButtonVisibility(switchShowFloatingBtn.isChecked)
                updateShakeSensorRegistration()
                applyBatteryTextSize(chosenBatterySizeSp)
                applyBatteryVisibility(switchShowBattery.isChecked)
                applyTimeTextSize(chosenTimeSizeSp)
                updateFloatingTimeText()
                applyTimeVisibility(switchShowTime.isChecked)
                dialog.dismiss()
                loadTavernUrl(normalized)
            }
        }
        dialog.setOnDismissListener {
            mainHandler.removeCallbacks(settingsClockRunnable)
            hideSystemBars()
        }

        settingsDialog = dialog
        dialog.show()
    }

    /**
     * 摇一摇手机触发设置弹窗（仅在开启“摇一摇手机呼出设置”开关时生效）
     */
    override fun onSensorChanged(event: SensorEvent?) {
        if (!prefs.getBoolean(KEY_TRIGGER_SHAKE, true)) return
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]

        val gX = x / SensorManager.GRAVITY_EARTH
        val gY = y / SensorManager.GRAVITY_EARTH
        val gZ = z / SensorManager.GRAVITY_EARTH
        val gForce = sqrt(gX * gX + gY * gY + gZ * gZ)

        if (gForce > SHAKE_THRESHOLD_G) {
            val now = SystemClock.elapsedRealtime()
            if (now - lastShakeTime > SHAKE_DEBOUNCE_MS) {
                lastShakeTime = now
                showSettingsDialog(isFirstLaunch = false)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // 无需处理
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        hideSystemBars()
        updateShakeSensorRegistration()
        if (prefs.getBoolean(KEY_SHOW_BATTERY, true)) {
            registerBatteryReceiver()
        }
        if (prefs.getBoolean(KEY_SHOW_TIME, true)) {
            updateFloatingTimeText()
            registerTimeReceiver()
        }
    }

    override fun onPause() {
        isActivityResumed = false
        unregisterBatteryReceiver()
        unregisterTimeReceiver()
        sensorManager?.unregisterListener(this)
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        unregisterBatteryReceiver()
        unregisterTimeReceiver()
        KeepAliveService.stop(this)
        settingsDialog?.dismiss()

        (overlayWebView.parent as? ViewGroup)?.removeView(overlayWebView)
        overlayWebView.stopLoading()
        overlayWebView.destroy()

        (webView.parent as? ViewGroup)?.removeView(webView)
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}
