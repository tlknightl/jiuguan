package com.sillytavern.viewer

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.Dialog
import android.app.DownloadManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.animation.ValueAnimator
import android.content.BroadcastReceiver
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.RingtoneManager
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
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.provider.Settings
import android.text.InputType
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.RelativeSizeSpan
import android.util.Base64
import android.util.Rational
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.HttpAuthHandler
import android.webkit.JavascriptInterface
import android.webkit.MimeTypeMap
import android.webkit.RenderProcessGoneDetail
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
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDialog
import androidx.appcompat.view.ContextThemeWrapper
import androidx.appcompat.widget.AppCompatSpinner
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.lang.ref.WeakReference
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Collections
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

class MainActivity : AppCompatActivity(), SensorEventListener {

    companion object {
        private const val PREFS_NAME = "silly_tavern_prefs"
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_KEEP_BG_ALIVE = "keep_bg_alive"
        private const val KEY_BG_REPLY_NOTIFY = "bg_reply_notify"
        private const val KEY_BG_REPLY_NOTIFY_MODE = "bg_reply_notify_mode"
        private const val KEY_BG_REPLY_VIBRATE = "bg_reply_vibrate"
        private const val KEY_ASKED_NOTIF_PERM = "asked_notif_perm"
        private const val KEY_AVOID_CUTOUT = "avoid_cutout"
        private const val KEY_BACK_IN_PAGE_NAV = "back_in_page_nav"
        private const val KEY_OPEN_EXTERNAL_BROWSER = "open_external_browser"
        private const val KEY_PERFORMANCE_MODE = "performance_mode"
        private const val KEY_POWER_SAVER_MODE = "power_saver_mode"
        private const val KEY_PIP_KEEP_ALIVE = "pip_keep_alive"
        private const val KEY_PIP_AUTO_BY_PERF = "pip_auto_by_perf"
        private const val KEY_PIP_USER_OPT_OUT = "pip_user_opt_out"

        // 可调节护眼模式（零开销纯色滤镜，不修改系统屏幕亮度）
        private const val KEY_EYE_CARE_ENABLED = "eye_care_enabled"
        private const val KEY_EYE_CARE_TONE = "eye_care_tone"
        private const val KEY_EYE_CARE_INTENSITY = "eye_care_intensity"
        private const val KEY_EYE_CARE_CUSTOM_COLOR = "eye_care_custom_color"
        private const val KEY_EASTER_SEQ_INDEX = "easter_seq_index"
        private const val KEY_MODE_FX_ENABLED = "mode_fx_enabled"
        private const val KEY_REDUCE_MOTION = "reduce_motion_static_fx"
        private const val EYE_CARE_DEFAULT_INTENSITY = 32
        private const val EYE_CARE_OVERLAY_TAG = "st_eye_care_overlay"

        // 设置面板深浅色主题模式（0=跟随系统，1=浅色，2=深色）与外观风格
        private const val KEY_THEME_MODE = "ui_theme_mode"
        private const val KEY_CONSOLE_STYLE = "console_style"
        private const val KEY_CUSTOM_COLORS_JSON = "custom_console_colors_json"
        private const val KEY_IMPORTED_THEME_JSON = "imported_console_theme_json"
        private const val KEY_USER_FONT_NAME = "user_custom_font_name"
        private const val KEY_USER_FONT_STYLE = "user_custom_font_style"
        private const val KEY_USER_FONT_GLOBAL = "user_custom_font_global"
        private const val THEME_FOLLOW_SYSTEM = 0
        private const val THEME_LIGHT = 1
        private const val THEME_DARK = 2

        // 切后台 AI 回复完成提醒通知方式与独立通道（Android 8+ 渠道一旦创建即锁定声音/震动，因此按组合分通道确保开关即时生效）
        private const val NOTIFY_MODE_BANNER_SOUND = 0
        private const val NOTIFY_MODE_BANNER_SILENT = 1
        private const val NOTIFY_MODE_STATUS_BAR = 2
        private const val NOTIFY_MODE_VIBRATE_ONLY = 3
        private const val CHANNEL_REPLY_SOUND_VIB = "st_ai_reply_v2_sound_vib"
        private const val CHANNEL_REPLY_SOUND_NOVIB = "st_ai_reply_v2_sound_novib"
        private const val CHANNEL_REPLY_BANNER_VIB = "st_ai_reply_v2_banner_vib"
        private const val CHANNEL_REPLY_BANNER_NOVIB = "st_ai_reply_v2_banner_novib"
        private const val CHANNEL_REPLY_STATUS = "st_ai_reply_v2_status"
        private const val REPLY_NOTIFICATION_ID = 1002
        private val REPLY_VIBRATE_PATTERN = longArrayOf(0L, 180L, 100L, 180L)

        // 设置面板呼出方式（五者可多选，但至少保留一项）+ 小齿轮可拖动位置记忆
        private const val KEY_SHOW_FLOATING_BTN = "show_floating_btn"
        private const val KEY_GEAR_POS_X_RATIO = "gear_pos_x_ratio"
        private const val KEY_GEAR_POS_Y_RATIO = "gear_pos_y_ratio"
        private const val KEY_TRIGGER_SHAKE = "trigger_shake"
        private const val KEY_SHAKE_SENSITIVITY = "shake_sensitivity"
        private const val KEY_TRIGGER_TRIPLE_TAP = "trigger_triple_tap"
        private const val KEY_TRIGGER_VOLUME_COMBO = "trigger_volume_combo"
        private const val KEY_TRIGGER_VOLUME_DOUBLE_TAP = "trigger_volume_double_tap"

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

        // 内置 GitHub 官方仓库与版本更新检测（不走第三方镜像）
        private const val GITHUB_REPO_URL = "https://github.com/tlknightl/jiuguan"
        private const val GITHUB_RELEASES_LATEST_URL = "https://github.com/tlknightl/jiuguan/releases/latest"
        // latest 接口不受列表缓存影响，但会忽略 prerelease（预发行）版本
        private const val GITHUB_API_LATEST_RELEASE = "https://api.github.com/repos/tlknightl/jiuguan/releases/latest"
        // 列表接口能拿到 beta 等预发行版本，但 GitHub 侧存在几分钟列表缓存延迟；两路合并取最高版本最稳妥
        private const val GITHUB_API_RELEASES_LIST = "https://api.github.com/repos/tlknightl/jiuguan/releases?per_page=30"
        private const val KEY_AUTO_CHECK_UPDATE = "auto_check_update"
        private const val KEY_IGNORED_UPDATE_VERSION = "ignored_update_version"
        private const val KEY_PENDING_INSTALL_APK_PATH = "pending_install_apk_path"
        private const val KEY_PENDING_INSTALL_APK_TIME = "pending_install_apk_time"

        private const val DEFAULT_URL_TEMPLATE = "http://192.168.1.100:8000"
        private const val EXIT_CONFIRM_INTERVAL_MS = 2000L

        // 摇一摇灵敏度档位（默认中）与音量上下键同按判定窗口
        private const val SHAKE_SENS_LOW = 0
        private const val SHAKE_SENS_MEDIUM = 1
        private const val SHAKE_SENS_HIGH = 2
        private const val SHAKE_THRESHOLD_LOW_G = 2.55f
        private const val SHAKE_THRESHOLD_MEDIUM_G = 2.05f
        private const val SHAKE_THRESHOLD_HIGH_G = 1.75f
        private const val SHAKE_DEBOUNCE_MS = 1200L
        private const val VOLUME_COMBO_HOLD_MAX_MS = 2500L
        private const val VOLUME_COMBO_TAP_GRACE_MS = 240L
        private const val VOLUME_COMBO_FOCUS_GUARD_MS = 1500L
        private const val VOLUME_DOUBLE_TAP_WINDOW_MS = 380L
        private const val VOLUME_DOUBLE_TAP_MIN_MS = 40L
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
    private var isActivityDestroying = false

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

    // 站外网页浮层（按需懒加载第二层 WebView）：跳转站外链接时才创建，关闭后彻底销毁释放内存
    private lateinit var overlayContainer: FrameLayout
    private lateinit var overlayWebContainer: FrameLayout
    private var overlayWebView: WebView? = null
    private lateinit var btnCloseOverlay: TextView
    private var overlayShouldClearHistoryOnBlank = false

    // 密码/API Key 聚焦辅助栏（绕过厂商安全键盘禁止粘贴限制）
    private lateinit var pasteAssistBar: LinearLayout
    private lateinit var btnPasteToFocused: TextView
    private lateinit var btnToggleNormalIme: TextView
    private val hidePasteBarRunnable = Runnable {
        if (!isFinishing && !isDestroyed) {
            pasteAssistBar.visibility = View.GONE
        }
    }

    // 画中画（PiP）小窗后台保活覆盖层与状态恢复记录
    private lateinit var pipStatusOverlay: FrameLayout
    private lateinit var dotPipState: View
    private lateinit var tvPipTitle: TextView
    private lateinit var tvPipStatus: TextView
    private var savedOverlayVisibleBeforePip = false
    private var savedProgressVisibleBeforePip = false
    private var suppressPipUntilMs = 0L

    // 文件选择器回调（用于导入 PNG 角色卡、JSON 世界书/预设/正则/聊天记录等）
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    // 防误触返回时间戳
    private var lastBackPressTime: Long = 0L

    // 摇一摇传感器
    private var sensorManager: SensorManager? = null
    private var accelerometer: Sensor? = null
    private var lastShakeTime: Long = 0L
    private var settingsDialog: Dialog? = null

    // 弹窗生命周期追踪（防止 Activity 销毁泄漏或重复堆叠）
    private var activeHttpAuthDialog: AlertDialog? = null
    private var activeAccountManagerDialog: AlertDialog? = null
    private var activeAddEditAccountDialog: AlertDialog? = null
    private var activeBookmarkManagerDialog: AlertDialog? = null
    private var activeAddEditBookmarkDialog: AlertDialog? = null
    private var activeSubConsoleDialog: AlertDialog? = null
    private var refreshConsoleUiCallback: (() -> Unit)? = null
    private var activeUpdateAvailableDialog: AlertDialog? = null
    private var activeUpdateErrorDialog: AlertDialog? = null
    private var activeSslDialog: AlertDialog? = null

    // 版本更新检测与安装状态
    @Volatile
    private var isCheckingUpdate = false
    private var pendingInstallApkFile: File? = null
    private var updateProgressDialog: AlertDialog? = null

    // 后台 AI 回复提醒防抖与原生后台保活巡检状态
    private var lastReplyNotificationTime = 0L
    @Volatile
    private var isGeneratingInWeb = false
    @Volatile
    private var mainWebViewDestroyed = false
    private var bgWatchdogRunnable: Runnable? = null
    private var bgWatchdogStartMs = 0L

    // 高频热路径内存缓存开关（避免每次触摸/传感器帧读 SharedPreferences）
    private var isTripleTapEnabledCached = false
    private var isShakeEnabledCached = true
    private var isVolumeComboEnabledCached = false
    private var isVolumeDoubleTapEnabledCached = false
    private var shakeThresholdSqCached = SHAKE_THRESHOLD_MEDIUM_G * SHAKE_THRESHOLD_MEDIUM_G
    private var isPerfModeEnabledCached = false
    private var isPowerSaverEnabledCached = false
    private var isPipKeepAliveEnabledCached = false
    private var isEyeCareEnabledCached = false
    private var isModeFxEnabledCached = true
    private var isReduceMotionCached = false
    private var eyeCareToneCached = ModeFxConstants.EYE_TONE_AMBER
    private var eyeCareIntensityCached = EYE_CARE_DEFAULT_INTENSITY
    private var eyeCareCustomColorOverride: Int? = null
    private var easterRotateRunnable: Runnable? = null

    // 原生模式特效与多窗口护眼滤镜跟踪（均完全点击穿透，不占 WebView 主线程）
    private val eyeCareOverlays = mutableListOf<WeakReference<View>>()
    private var activeConsoleAmbientFx: ConsoleAmbientFxView? = null
    private var activeConsoleGauge: ConsoleGaugeView? = null
    private var activeModeBurstView: ModeBurstOverlayView? = null
    private var gearPulseAnimator: ValueAnimator? = null

    // 音量键呼出/关闭菜单状态（同按 + 连点两下音量上/下键）
    private var isVolUpDown = false
    private var isVolDownDown = false
    private var volUpDownEventTime = 0L
    private var volDownDownEventTime = 0L
    private var lastVolKeyEventUptimeMs = 0L
    private var volComboTriggered = false
    private var lastSingleVolKeyCode = 0
    private var lastSingleVolKeyTime = 0L
    private var volDoubleTapSwallowCode = 0

    // 记录上次系统夜间模式掩码，供 configChanges 拦截 uiMode 时同步刷新主题资源
    private var lastUiNightModeMask: Int = Configuration.UI_MODE_NIGHT_UNDEFINED

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted && needsPostNotificationPermission()) {
            Toast.makeText(
                this,
                "未授予通知权限，当前通知方式将无法弹出提醒（可在系统设置开启，或改用“仅震动提示”）",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private var pendingStorageDownloadAction: (() -> Unit)? = null
    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingStorageDownloadAction
        pendingStorageDownloadAction = null
        if (granted) {
            action?.invoke()
        } else {
            Toast.makeText(
                this,
                "未授予存储写入权限，无法保存到系统下载目录",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    /**
     * GitHub Latest Release 元数据模型
     */
    data class GitHubReleaseInfo(
        val tagName: String,
        val releaseName: String,
        val body: String,
        val htmlUrl: String,
        val apkDownloadUrl: String?,
        val apkFileName: String?,
        val apkSizeBytes: Long
    )

    // 最近一次触发 <a download="xxx"> 的文件名缓存（辅助 blob: URL 还原真实文件名，带超时过期避免串用）
    @Volatile
    private var lastClickedDownloadFilename: String? = null
    @Volatile
    private var lastClickedDownloadFilenameAt: Long = 0L

    // 本次会话随机生成的桥接令牌（防止同页面第三方脚本或跨站 iframe 冒用账户桥接）
    private val accountBridgeToken: String = UUID.randomUUID().toString()

    // 云酒馆 HTTP 基础认证（basicAuthMode）凭据缓存与验证状态
    private val authCache = ConcurrentHashMap<String, Pair<String, String>>()
    private val authAutoTriedKeys = Collections.synchronizedSet(mutableSetOf<String>())
    private val awaitingAuthVerification = ConcurrentHashMap<String, Triple<String, String, Boolean>>()

    private data class PendingHttpAuth(
        val handler: HttpAuthHandler,
        val host: String,
        val realm: String
    )
    private val pendingHttpAuthQueue = mutableListOf<PendingHttpAuth>()

    // 已由用户确认继续访问的自签证书主机集合（用于引导下载回退走 WebView 通道）
    private val acceptedSelfSignedHosts = Collections.synchronizedSet(mutableSetOf<String>())
    private data class PendingSslRequest(
        val handler: SslErrorHandler,
        val host: String
    )
    private val pendingSslQueue = mutableListOf<PendingSslRequest>()
    @Volatile
    private var renderingOfflineErrorPage = false

    /**
     * 多账户数据模型（保存在本地 SharedPreferences JSON 数组中）
     */
    data class SavedAccount(
        val username: String,
        val password: String
    )

    private var pendingThemeRebuildCallback: (() -> Unit)? = null
    private var pendingImportReplaceSlotId: String? = null
    private var pendingExportSlotId: String? = null

    private val themeJsonImportLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val rebuild = pendingThemeRebuildCallback
        val replaceSlotId = pendingImportReplaceSlotId
        pendingThemeRebuildCallback = null
        pendingImportReplaceSlotId = null
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        try {
            var tooLarge = false
            val rawBytes = contentResolver.openInputStream(uri)?.use { stream ->
                val maxBytes = 4 * 1024 * 1024
                val buffer = ByteArray(maxBytes + 1)
                var total = 0
                while (total <= maxBytes) {
                    val n = stream.read(buffer, total, buffer.size - total)
                    if (n <= 0) break
                    total += n
                }
                if (total > maxBytes) {
                    tooLarge = true
                    null
                } else {
                    buffer.copyOf(total)
                }
            }
            if (tooLarge) {
                Toast.makeText(this, "文件过大（上限 4MB）", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            if (rawBytes == null) {
                Toast.makeText(this, "无法读取文件", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            val text = String(rawBytes, Charsets.UTF_8)
            val parsed = ConsoleThemePalette.parseImportedThemeJson(text)
            if (parsed == null) {
                Toast.makeText(this, "JSON 格式无效", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            if (replaceSlotId != null) {
                val updated = ConsoleThemeStore.replaceSlotWithJson(this, prefs, replaceSlotId, text, parsed)
                if (updated == null) {
                    Toast.makeText(this, "替换失败", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
                ConsoleThemeStore.setActiveSlot(prefs, updated.id)
                applyPresetStatesIfConfigured(ConsoleThemeStore.buildPaletteForSlot(this, updated, isEffectiveDarkMode()))
                Toast.makeText(this, "已替换：${updated.name}", Toast.LENGTH_SHORT).show()
            } else {
                val slots = ConsoleThemeStore.loadSlots(this, prefs)
                val created = ConsoleThemeStore.createSlotFromJson(this, text, parsed)
                if (created == null) {
                    Toast.makeText(this, "保存失败", Toast.LENGTH_SHORT).show()
                    return@registerForActivityResult
                }
                slots.add(created)
                ConsoleThemeStore.saveSlots(prefs, slots)
                ConsoleThemeStore.setActiveSlot(prefs, created.id)
                applyPresetStatesIfConfigured(ConsoleThemeStore.buildPaletteForSlot(this, created, isEffectiveDarkMode()))
                Toast.makeText(this, "已导入：${created.name}", Toast.LENGTH_SHORT).show()
            }
            rebuild?.invoke()
        } catch (_: Exception) {
            Toast.makeText(this, "导入失败", Toast.LENGTH_SHORT).show()
        }
    }

    private val userFontImportLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val rebuild = pendingThemeRebuildCallback
        pendingThemeRebuildCallback = null
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        try {
            val maxFontBytes = 16 * 1024 * 1024
            var tooLarge = false
            val targetFile = ConsoleThemePalette.userFontFile(this)
            val tmpFile = File(targetFile.parentFile, "user_custom_font.tmp")
            contentResolver.openInputStream(uri)?.use { input ->
                tmpFile.outputStream().use { out ->
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        total += n
                        if (total > maxFontBytes) {
                            tooLarge = true
                            break
                        }
                        out.write(buf, 0, n)
                    }
                    out.flush()
                }
            } ?: run {
                Toast.makeText(this, "无法读取字体文件", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            if (tooLarge) {
                tmpFile.delete()
                Toast.makeText(this, "字体文件过大（上限 16MB）", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            val testTf = try { Typeface.createFromFile(tmpFile) } catch (_: Throwable) { null }
            if (testTf == null || tmpFile.length() < 1024L) {
                tmpFile.delete()
                Toast.makeText(this, "不是有效的 TTF/OTF 字体文件", Toast.LENGTH_SHORT).show()
                return@registerForActivityResult
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tmpFile.renameTo(targetFile)) {
                tmpFile.copyTo(targetFile, overwrite = true)
                tmpFile.delete()
            }
            ConsoleThemePalette.clearUserFontCache()
            var displayName = "自定义字体"
            try {
                contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) {
                        val col = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (col >= 0) displayName = c.getString(col)?.take(32) ?: displayName
                    }
                }
            } catch (_: Exception) {
            }
            prefs.edit()
                .putString(KEY_USER_FONT_NAME, displayName)
                .putString(KEY_USER_FONT_STYLE, "custom")
                .putBoolean(KEY_USER_FONT_GLOBAL, true)
                .apply()
            Toast.makeText(this, "已应用字体：$displayName", Toast.LENGTH_SHORT).show()
            rebuild?.invoke()
        } catch (_: Exception) {
            Toast.makeText(this, "字体导入失败", Toast.LENGTH_SHORT).show()
        }
    }

    private val themeJsonExportLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val targetSlotId = pendingExportSlotId
        pendingExportSlotId = null
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val uri = result.data?.data ?: return@registerForActivityResult
        try {
            val slots = ConsoleThemeStore.loadSlots(this, prefs)
            val targetSlot = if (targetSlotId != null) {
                slots.firstOrNull { it.id == targetSlotId } ?: ConsoleThemeStore.resolveActiveSlot(prefs, slots)
            } else {
                ConsoleThemeStore.resolveActiveSlot(prefs, slots)
            }
            val rawSlotJson = ConsoleThemeStore.readSlotJson(this, targetSlot)
            val json = if (rawSlotJson != null && targetSlotId != null) {
                rawSlotJson
            } else {
                val palette = getCurrentConsolePalette()
                ConsoleThemePalette.exportThemeToJson(palette, targetSlot.name)
            }
            contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
                out.flush()
            }
            Toast.makeText(this, "已导出 JSON", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(this, "导出失败", Toast.LENGTH_SHORT).show()
        }
    }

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

        lastUiNightModeMask = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK

        // 开启沉浸式边到边布局
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContentView(R.layout.activity_main)

        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isTripleTapEnabledCached = prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)
        isShakeEnabledCached = prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
        isVolumeComboEnabledCached = prefs.getBoolean(KEY_TRIGGER_VOLUME_COMBO, false)
        isVolumeDoubleTapEnabledCached = prefs.getBoolean(KEY_TRIGGER_VOLUME_DOUBLE_TAP, false)
        val initShakeG = resolveShakeThresholdG(getShakeSensitivityLevel())
        shakeThresholdSqCached = initShakeG * initShakeG
        isPerfModeEnabledCached = prefs.getBoolean(KEY_PERFORMANCE_MODE, false)
        isPowerSaverEnabledCached = prefs.getBoolean(KEY_POWER_SAVER_MODE, false)
        if (isPerfModeEnabledCached && isPowerSaverEnabledCached) {
            isPerfModeEnabledCached = false
            prefs.edit().putBoolean(KEY_PERFORMANCE_MODE, false).apply()
        }
        KeepAliveService.setPowerSaver(isPowerSaverEnabledCached)
        isPipKeepAliveEnabledCached = canUsePip() && prefs.getBoolean(KEY_PIP_KEEP_ALIVE, false)
        isEyeCareEnabledCached = prefs.getBoolean(KEY_EYE_CARE_ENABLED, false)
        isModeFxEnabledCached = prefs.getBoolean(KEY_MODE_FX_ENABLED, true)
        isReduceMotionCached = prefs.getBoolean(KEY_REDUCE_MOTION, false)
        eyeCareToneCached = prefs.getInt(KEY_EYE_CARE_TONE, ModeFxConstants.EYE_TONE_AMBER)
        eyeCareIntensityCached = prefs.getInt(KEY_EYE_CARE_INTENSITY, EYE_CARE_DEFAULT_INTENSITY).coerceIn(0, 100)
        eyeCareCustomColorOverride = if (prefs.contains(KEY_EYE_CARE_CUSTOM_COLOR)) {
            prefs.getInt(KEY_EYE_CARE_CUSTOM_COLOR, 0)
        } else null
        attachEyeCareOverlay(window)
        touchSlopPx = ViewConfiguration.get(this).scaledTouchSlop
        rootContainer = findViewById(R.id.rootContainer)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        btnQuickSettings = findViewById(R.id.btnQuickSettings)
        tvBatteryIndicator = findViewById(R.id.tvBatteryIndicator)
        tvTimeIndicator = findViewById(R.id.tvTimeIndicator)
        overlayContainer = findViewById(R.id.overlayContainer)
        overlayWebContainer = findViewById(R.id.overlayWebContainer)
        btnCloseOverlay = findViewById(R.id.btnCloseOverlay)
        pasteAssistBar = findViewById(R.id.pasteAssistBar)
        btnPasteToFocused = findViewById(R.id.btnPasteToFocused)
        btnToggleNormalIme = findViewById(R.id.btnToggleNormalIme)
        setupPasteAssistBar()
        pipStatusOverlay = findViewById(R.id.pipStatusOverlay)
        dotPipState = findViewById(R.id.dotPipState)
        tvPipTitle = findViewById(R.id.tvPipTitle)
        tvPipStatus = findViewById(R.id.tvPipStatus)

        // 兜底校验：至少保留一种设置呼出方式（小齿轮 / 摇一摇 / 三连击）
        ensureAtLeastOneTriggerEnabled()

        // 站外网页浮层关闭按钮（第二层 WebView 延迟到首次打开外链时再创建）
        btnCloseOverlay.setOnClickListener { closeOverlayPage() }

        // 1. 隐藏顶部状态栏与底部导航栏，并确保软键盘弹出时自动顶起 WebView 底部输入框（不遮挡酒馆发送栏）
        setupImmersiveFullscreenAndKeyboardResize()

        // 2. 应用“保持屏幕常亮”防息屏设置（默认开启）
        val keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
        applyKeepScreenOn(keepScreenOn)

        // 2.5 应用“强制后台运行”防切屏/息屏被系统杀后台设置（默认开启）
        val keepBgAlive = prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)
        applyKeepBackgroundAlive(keepBgAlive, askBatteryOptimization = false)

        // 2.6 初始化“后台生成完成提醒”通知通道，并在首次需要时申请 Android 13+ 通知权限
        ensureReplyNotificationChannels()
        val savedUrl = prefs.getString(KEY_SERVER_URL, null)?.trim().orEmpty()
        if (savedUrl.isNotEmpty() && needsPostNotificationPermission() &&
            !prefs.getBoolean(KEY_ASKED_NOTIF_PERM, false)
        ) {
            prefs.edit().putBoolean(KEY_ASKED_NOTIF_PERM, true).apply()
            requestNotificationPermissionIfNeeded()
        }

        // 恢复因授权“允许安装未知应用”导致系统重启进程前缓存的待装 APK 路径
        val savedPendingApkPath = prefs.getString(KEY_PENDING_INSTALL_APK_PATH, null)
        val savedPendingApkTime = prefs.getLong(KEY_PENDING_INSTALL_APK_TIME, 0L)
        if (!savedPendingApkPath.isNullOrBlank() &&
            (System.currentTimeMillis() - savedPendingApkTime) in 0L..900_000L
        ) {
            val f = File(savedPendingApkPath)
            if (f.exists() && f.length() > 0L) {
                pendingInstallApkFile = f
            } else {
                clearPendingInstallApkRecord()
            }
        } else if (!savedPendingApkPath.isNullOrBlank()) {
            clearPendingInstallApkRecord()
        }

        // 3. 初始化可自由拖动的小齿轮快捷按钮（默认右上角安全区，支持短按打开设置、长按刷新、拖动挪位）
        setupFloatingGearButton()

        // 3.5 初始化极简纯数字可拖动电量百分比显示 & 时间显示
        setupBatteryIndicator()
        setupTimeIndicator()
        setupFloatingIndicatorsBoundsWatcher()

        // 4. 初始化摇一摇传感器（是否启用由设置中的“摇一摇手机呼出设置”开关控制）
        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        // 5. 配置 WebView（放行局域网 HTTP、DOMStorage、文件导入 onShowFileChooser、文件导出 DownloadListener & Blob 桥接）
        setupWebView()
        applyPowerModeState(injectWeb = false)
        updatePictureInPictureParams()
        if (isPipKeepAliveEnabledCached) {
            KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
        }

        // 6. 拦截系统返回键与全面屏左右侧滑手势：2 秒内连续触发两次才退出
        setupBackPressInterceptor()

        // 7. 加载本地保存的酒馆地址/书签
        val initialBookmarks = TavernBookmarkStore.loadBookmarks(prefs)
        val activeBookmark = TavernBookmarkStore.getActiveBookmark(prefs, initialBookmarks)
        val effectiveInitialUrl = savedUrl.ifEmpty { activeBookmark?.url.orEmpty() }
        if (effectiveInitialUrl.isEmpty()) {
            showSettingsDialog(isFirstLaunch = true)
        } else {
            if (savedUrl.isEmpty()) {
                prefs.edit().putString(KEY_SERVER_URL, effectiveInitialUrl).apply()
            }
            loadTavernUrl(effectiveInitialUrl)
        }

        // 8. 启动后自动检查 GitHub 是否有新版本发布（可通过设置中的“启动时自动检查更新”开关控制）
        if (prefs.getBoolean(KEY_AUTO_CHECK_UPDATE, true)) {
            mainHandler.postDelayed({
                if (!isFinishing && !isDestroyed) {
                    checkForUpdates(isManual = false)
                }
            }, 2500L)
        }
    }

    /**
     * 沉浸式全屏 + 软键盘自动顶起页面（adjustResize 兼容实现） + 顶部挖孔/刘海安全区避让
     * - 仅隐藏顶部状态栏（statusBars），不将底部导航栏放进沉浸隐藏模式，切断侧滑/三键弹顶栏联动；
     * - 开启“避让顶部挖孔/刘海区”时自动读取 displayCutout 安全边距，解决右上角挖孔/双挖孔/大 R 角机型顶部遮挡问题。
     */
    private fun setupImmersiveFullscreenAndKeyboardResize() {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }

        hideSystemBars()

        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, windowInsets ->
            val imeInsets = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val isImeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime())
            val tappableInsets = windowInsets.getInsets(WindowInsetsCompat.Type.tappableElement())
            val cutoutInsets = windowInsets.getInsets(WindowInsetsCompat.Type.displayCutout())
            val avoidCutout = prefs.getBoolean(KEY_AVOID_CUTOUT, true)

            val topPadding = if (avoidCutout) cutoutInsets.top else 0
            val bottomPadding = maxOf(
                if (isImeVisible) imeInsets.bottom else 0,
                tappableInsets.bottom,
                if (avoidCutout) cutoutInsets.bottom else 0
            )
            val leftPadding = maxOf(tappableInsets.left, if (avoidCutout) cutoutInsets.left else 0)
            val rightPadding = maxOf(tappableInsets.right, if (avoidCutout) cutoutInsets.right else 0)

            val prevTop = view.paddingTop
            val prevLeft = view.paddingLeft
            val prevRight = view.paddingRight
            if (prevLeft != leftPadding ||
                prevTop != topPadding ||
                prevRight != rightPadding ||
                view.paddingBottom != bottomPadding
            ) {
                view.setPadding(leftPadding, topPadding, rightPadding, bottomPadding)
                view.post {
                    if (isImeVisible && prevTop == topPadding && prevLeft == leftPadding && prevRight == rightPadding) {
                        // 仅因软键盘弹出导致底部收缩时，不按比例重置浮标，避免浮标乱跳
                        clampGearIndicatorIntoBounds()
                        clampBatteryIndicatorIntoBounds()
                        clampTimeIndicatorIntoBounds()
                    } else {
                        applySavedGearPosition()
                        applySavedBatteryPosition()
                        applySavedTimePosition()
                    }
                }
            }

            // 仅当顶部状态栏在非顶部下拉场景下意外弹出时重新压回隐藏
            val statusVisible = windowInsets.isVisible(WindowInsetsCompat.Type.statusBars())
            if (statusVisible && hasWindowFocus()) {
                val sinceTopTouch = SystemClock.elapsedRealtime() - lastTopEdgeTouchTime
                if (sinceTopTouch > 1000L) {
                    mainHandler.removeCallbacks(rehideSystemBarsRunnable)
                    mainHandler.post(rehideSystemBarsRunnable)
                }
            }
            WindowInsetsCompat.CONSUMED
        }
    }

    /**
     * 深浅色主题模式管理：
     * 直接基于 Activity 本身包装显式 Dark/Light 弹窗主题，保留 Activity 的 WindowToken（彻底避免 BadTokenException 闪退），
     * 同时不污染 Activity 的 uiMode 配置、不重建 Activity、绝不刷新酒馆 WebView。
     */
    private fun isEffectiveDarkMode(): Boolean {
        return when (prefs.getInt(KEY_THEME_MODE, THEME_FOLLOW_SYSTEM)) {
            THEME_DARK -> true
            THEME_LIGHT -> false
            else -> {
                val sysNight = applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                sysNight == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }

    private fun getDialogThemeResId(): Int {
        return if (isEffectiveDarkMode()) {
            R.style.Theme_SillyTavernViewer_Dialog_Dark
        } else {
            R.style.Theme_SillyTavernViewer_Dialog_Light
        }
    }

    private fun getThemedDialogContext(): Context {
        return ContextThemeWrapper(this, getDialogThemeResId())
    }

    private fun getBottomSheetThemeResId(): Int {
        return if (isEffectiveDarkMode()) {
            R.style.Theme_SillyTavernViewer_BottomSheet_Dark
        } else {
            R.style.Theme_SillyTavernViewer_BottomSheet_Light
        }
    }

    private fun getBottomSheetContext(): Context {
        return ContextThemeWrapper(this, getBottomSheetThemeResId())
    }

    private fun getActiveThemeSlot(): ConsoleThemeSlot {
        val slots = ConsoleThemeStore.loadSlots(this, prefs)
        return ConsoleThemeStore.resolveActiveSlot(prefs, slots)
    }

    private fun getCustomColorsJson(): JSONObject? {
        val raw = prefs.getString(KEY_CUSTOM_COLORS_JSON, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            if (obj.length() > 0) obj else null
        } catch (_: Exception) {
            null
        }
    }

    private fun getCurrentConsolePalette(): ConsoleThemePalette {
        val activeSlot = getActiveThemeSlot()
        var palette = ConsoleThemeStore.buildPaletteForSlot(this, activeSlot, isEffectiveDarkMode())
        val customColors = getCustomColorsJson()
        if (customColors != null) {
            palette = ConsoleThemePalette.applyColorOverrides(palette, customColors)
        }
        val userFontStyle = prefs.getString(KEY_USER_FONT_STYLE, "").orEmpty()
        val userFontGlobal = prefs.getBoolean(KEY_USER_FONT_GLOBAL, true)
        val userTf = ConsoleThemePalette.loadUserFontTypeface(this)
        val effectiveCustomTf = palette.customFontTypeface ?: userTf
        val shouldOverrideStyle = userFontStyle.isNotEmpty() && (userFontGlobal || palette.layoutConfig?.fontFamily == null)
        if (shouldOverrideStyle) {
            val baseLayout = palette.layoutConfig ?: ConsoleLayoutConfig()
            palette = palette.copy(
                layoutConfig = baseLayout.copy(fontFamily = userFontStyle),
                customFontTypeface = if (userFontStyle == "custom") (userTf ?: palette.customFontTypeface) else effectiveCustomTf
            )
        } else if (palette.customFontTypeface == null && userTf != null && palette.layoutConfig?.fontFamily == "custom") {
            palette = palette.copy(customFontTypeface = userTf)
        }
        return palette
    }

    private fun applyPresetStatesIfConfigured(palette: ConsoleThemePalette) {
        val ps = palette.layoutConfig?.presetStates ?: return
        if (!ps.applyOnSelect) return
        val ed = prefs.edit()
        ps.keepScreenOn?.let {
            ed.putBoolean(KEY_KEEP_SCREEN_ON, it)
            applyKeepScreenOn(it)
        }
        ps.keepBgAlive?.let {
            ed.putBoolean(KEY_KEEP_BG_ALIVE, it)
            applyKeepBackgroundAlive(it, askBatteryOptimization = false)
        }
        ps.bgReplyNotify?.let {
            ed.putBoolean(KEY_BG_REPLY_NOTIFY, it)
            if (it) ensureReplyNotificationChannels() else cancelBackgroundReplyNotification()
        }
        ps.backInPageNav?.let { ed.putBoolean(KEY_BACK_IN_PAGE_NAV, it) }
        var powerChanged = false
        ps.perfMode?.let {
            isPerfModeEnabledCached = it
            ed.putBoolean(KEY_PERFORMANCE_MODE, it)
            if (it) {
                isPowerSaverEnabledCached = false
                ed.putBoolean(KEY_POWER_SAVER_MODE, false)
            }
            powerChanged = true
        }
        ps.powerSaver?.let {
            isPowerSaverEnabledCached = it
            ed.putBoolean(KEY_POWER_SAVER_MODE, it)
            if (it) {
                isPerfModeEnabledCached = false
                ed.putBoolean(KEY_PERFORMANCE_MODE, false)
            }
            KeepAliveService.setPowerSaver(it)
            powerChanged = true
        }
        ps.pipKeepAlive?.let {
            val pipVal = canUsePip() && it
            isPipKeepAliveEnabledCached = pipVal
            ed.putBoolean(KEY_PIP_KEEP_ALIVE, pipVal)
            ed.putBoolean(KEY_PIP_USER_OPT_OUT, !pipVal)
            ed.putBoolean(KEY_PIP_AUTO_BY_PERF, false)
            if (pipVal) KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
            updatePictureInPictureParams()
        }
        ps.eyeCare?.let {
            isEyeCareEnabledCached = it
            ed.putBoolean(KEY_EYE_CARE_ENABLED, it)
        }
        ps.eyeTone?.let {
            eyeCareToneCached = it.coerceIn(0, 4)
            ed.putInt(KEY_EYE_CARE_TONE, eyeCareToneCached)
        }
        ps.eyeIntensity?.let {
            eyeCareIntensityCached = it.coerceIn(0, 100)
            ed.putInt(KEY_EYE_CARE_INTENSITY, eyeCareIntensityCached)
        }
        ps.modeFx?.let {
            isModeFxEnabledCached = it
            ed.putBoolean(KEY_MODE_FX_ENABLED, it)
        }
        ps.reduceMotion?.let {
            isReduceMotionCached = it
            ed.putBoolean(KEY_REDUCE_MOTION, it)
        }
        ed.apply()
        if (powerChanged) applyPowerModeState(injectWeb = true)
        updateAllEyeCareOverlays()
        updateGearModeVisual()
    }

    private fun applyConsoleTypography(root: View, palette: ConsoleThemePalette, vararg skipIds: Int) {
        val targetFamily = palette.fontFamilyTypeface()
        fun walk(v: View) {
            if (v.id != View.NO_ID && skipIds.contains(v.id)) return
            if (v is TextView) {
                val existingStyle = v.typeface?.style ?: Typeface.NORMAL
                v.typeface = Typeface.create(targetFamily, existingStyle)
            } else if (v is ViewGroup) {
                for (i in 0 until v.childCount) {
                    walk(v.getChildAt(i))
                }
            }
        }
        walk(root)
    }

    private fun newThemedAlertDialogBuilder(): AlertDialog.Builder {
        return AlertDialog.Builder(this, getDialogThemeResId())
    }

    /**
     * 统一整理 AlertDialog 底部按钮，防止窄屏/大字号手机上按钮文字折成两行或上下错位
     */
    private fun styleDialogButtonsToPreventMisalignment(dialog: AlertDialog) {
        attachEyeCareOverlay(dialog.window)
        val ids = intArrayOf(
            AlertDialog.BUTTON_POSITIVE,
            AlertDialog.BUTTON_NEGATIVE,
            AlertDialog.BUTTON_NEUTRAL
        )
        for (id in ids) {
            val btn = dialog.getButton(id) ?: continue
            btn.maxLines = 1
            btn.isSingleLine = true
            btn.ellipsize = TextUtils.TruncateAt.END
            btn.setPadding(dp(10), btn.paddingTop, dp(10), btn.paddingBottom)
            (btn.parent as? LinearLayout)?.let { bar ->
                bar.isBaselineAligned = false
            }
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        // 关键：只隐藏 statusBars（顶部状态栏），不要 hide(navigationBars())！
        // 这样侧滑返回和三键导航操作完全不会再唤醒顶部系统状态栏。
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    /**
     * 触发侧滑返回或三键返回后，兜底重新确保顶部状态栏处于隐藏状态。
     */
    private fun suppressSystemBarsAfterBack() {
        mainHandler.removeCallbacks(rehideSystemBarsRunnable)
        hideSystemBars()
        mainHandler.postDelayed(rehideSystemBarsRunnable, 120L)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && !isInPipModeNow()) {
            hideSystemBars()
        } else if (!hasFocus && settingsDialog?.isShowing != true && activeSubConsoleDialog?.isShowing != true) {
            val recentlyPressedVol = lastVolKeyEventUptimeMs > 0L &&
                (SystemClock.uptimeMillis() - lastVolKeyEventUptimeMs) <= VOLUME_COMBO_FOCUS_GUARD_MS
            if (!recentlyPressedVol) {
                resetVolumeComboState()
            }
        }
    }

    private fun resetVolumeComboState() {
        isVolUpDown = false
        isVolDownDown = false
        volUpDownEventTime = 0L
        volDownDownEventTime = 0L
        volComboTriggered = false
        lastSingleVolKeyCode = 0
        lastSingleVolKeyTime = 0L
        volDoubleTapSwallowCode = 0
    }

    private fun toggleSettingsDialogByVolumeCombo() {
        if (isFinishing || isDestroyed) return
        val dlg = settingsDialog
        if (dlg?.isShowing == true) {
            activeSubConsoleDialog?.dismiss()
            dlg.dismiss()
        } else {
            showSettingsDialog(isFirstLaunch = false)
        }
    }

    private fun handleVolumeComboKeyEvent(event: KeyEvent): Boolean {
        if ((!isVolumeComboEnabledCached && !isVolumeDoubleTapEnabledCached) || isInPipModeNow()) {
            return false
        }
        val keyCode = event.keyCode
        if (keyCode != KeyEvent.KEYCODE_VOLUME_UP && keyCode != KeyEvent.KEYCODE_VOLUME_DOWN) {
            return false
        }
        val isUp = keyCode == KeyEvent.KEYCODE_VOLUME_UP
        val eventMs = if (event.eventTime > 0L) event.eventTime else SystemClock.uptimeMillis()
        lastVolKeyEventUptimeMs = eventMs
        return when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                // 清理超过 2.5s 未收到 ACTION_UP 的陈旧按键状态，防止系统吞键后卡死
                if (isVolUpDown && (eventMs - volUpDownEventTime > VOLUME_COMBO_HOLD_MAX_MS)) {
                    isVolUpDown = false
                }
                if (isVolDownDown && (eventMs - volDownDownEventTime > VOLUME_COMBO_HOLD_MAX_MS)) {
                    isVolDownDown = false
                }
                if (!isVolUpDown && !isVolDownDown && volComboTriggered) {
                    volComboTriggered = false
                }
                if (lastSingleVolKeyTime > 0L && (eventMs - lastSingleVolKeyTime > VOLUME_COMBO_HOLD_MAX_MS)) {
                    lastSingleVolKeyCode = 0
                    lastSingleVolKeyTime = 0L
                    volDoubleTapSwallowCode = 0
                }
                if (event.repeatCount > 0) {
                    return volComboTriggered || volDoubleTapSwallowCode == keyCode
                }
                if (isVolumeComboEnabledCached) {
                    if (isUp) {
                        isVolUpDown = true
                        volUpDownEventTime = eventMs
                    } else {
                        isVolDownDown = true
                        volDownDownEventTime = eventMs
                    }
                    if (volComboTriggered) {
                        return true
                    }
                    val bothHeld = isVolUpDown && isVolDownDown
                    val microStagger = volUpDownEventTime > 0L && volDownDownEventTime > 0L &&
                        abs(volUpDownEventTime - volDownDownEventTime) <= VOLUME_COMBO_TAP_GRACE_MS
                    if (bothHeld || microStagger) {
                        volComboTriggered = true
                        volUpDownEventTime = 0L
                        volDownDownEventTime = 0L
                        lastSingleVolKeyCode = 0
                        lastSingleVolKeyTime = 0L
                        volDoubleTapSwallowCode = 0
                        mainHandler.post { toggleSettingsDialogByVolumeCombo() }
                        return true
                    }
                }
                if (isVolumeDoubleTapEnabledCached && !volComboTriggered) {
                    val dt = eventMs - lastSingleVolKeyTime
                    if (lastSingleVolKeyCode == keyCode && dt in VOLUME_DOUBLE_TAP_MIN_MS..VOLUME_DOUBLE_TAP_WINDOW_MS) {
                        lastSingleVolKeyCode = 0
                        lastSingleVolKeyTime = 0L
                        volUpDownEventTime = 0L
                        volDownDownEventTime = 0L
                        volDoubleTapSwallowCode = keyCode
                        mainHandler.post { toggleSettingsDialogByVolumeCombo() }
                        return true
                    }
                    lastSingleVolKeyCode = keyCode
                    lastSingleVolKeyTime = eventMs
                }
                false
            }
            KeyEvent.ACTION_UP -> {
                if (isUp) {
                    isVolUpDown = false
                } else {
                    isVolDownDown = false
                }
                val comboSwallow = volComboTriggered
                if (!isVolUpDown && !isVolDownDown) {
                    volComboTriggered = false
                }
                val doubleTapSwallow = volDoubleTapSwallowCode == keyCode
                if (doubleTapSwallow) {
                    volDoubleTapSwallowCode = 0
                }
                comboSwallow || doubleTapSwallow
            }
            else -> false
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (handleVolumeComboKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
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

        if (isTripleTapEnabledCached && settingsDialog?.isShowing != true) {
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

    private fun getShakeSensitivityLevel(): Int {
        return prefs.getInt(KEY_SHAKE_SENSITIVITY, SHAKE_SENS_MEDIUM)
            .coerceIn(SHAKE_SENS_LOW, SHAKE_SENS_HIGH)
    }

    private fun resolveShakeThresholdG(level: Int): Float = when (level) {
        SHAKE_SENS_HIGH -> SHAKE_THRESHOLD_HIGH_G
        SHAKE_SENS_LOW -> SHAKE_THRESHOLD_LOW_G
        else -> SHAKE_THRESHOLD_MEDIUM_G
    }

    private fun resolveShakeSensitivityLabel(level: Int): String = when (level) {
        SHAKE_SENS_HIGH -> "高"
        SHAKE_SENS_LOW -> "低"
        else -> "中"
    }

    private fun ensureAtLeastOneTriggerEnabled() {
        val hasGear = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
        val hasShake = prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
        val hasTripleTap = prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)
        val hasVolumeCombo = prefs.getBoolean(KEY_TRIGGER_VOLUME_COMBO, false)
        val hasVolumeDoubleTap = prefs.getBoolean(KEY_TRIGGER_VOLUME_DOUBLE_TAP, false)
        if (!hasGear && !hasShake && !hasTripleTap && !hasVolumeCombo && !hasVolumeDoubleTap) {
            prefs.edit().putBoolean(KEY_SHOW_FLOATING_BTN, true).apply()
        }
        isTripleTapEnabledCached = hasTripleTap
        isShakeEnabledCached = hasShake
        isVolumeComboEnabledCached = hasVolumeCombo
        isVolumeDoubleTapEnabledCached = hasVolumeDoubleTap
        val shakeG = resolveShakeThresholdG(getShakeSensitivityLevel())
        shakeThresholdSqCached = shakeG * shakeG
    }

    private fun updateShakeSensorRegistration() {
        val enableShake = isActivityResumed && isShakeEnabledCached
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
            KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
            if (askBatteryOptimization && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                try {
                    val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                    if (pm != null && !pm.isIgnoringBatteryOptimizations(packageName)) {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")
                        )
                        suppressNextAutoPipBriefly()
                        startActivity(intent)
                    }
                } catch (_: Exception) {
                }
            }
        } else if (!isPipKeepAliveEnabledCached) {
            KeepAliveService.stop(this)
        }
    }

    private fun applyFloatingButtonVisibility(visible: Boolean) {
        btnQuickSettings.visibility = if (visible) View.VISIBLE else View.GONE
        if (visible) {
            btnQuickSettings.post { applySavedGearPosition() }
        }
    }

    /**
     * 计算浮标在 rootContainer 安全内容区内的活动边界（避开挖孔/刘海/三键导航栏）
     */
    private fun getSafeOverlayBounds(view: View): FloatArray {
        val minX = rootContainer.paddingLeft.toFloat()
        val minY = rootContainer.paddingTop.toFloat()
        val maxX = (rootContainer.width - rootContainer.paddingRight - view.width)
            .toFloat()
            .coerceAtLeast(minX)
        val maxY = (rootContainer.height - rootContainer.paddingBottom - view.height)
            .toFloat()
            .coerceAtLeast(minY)
        return floatArrayOf(minX, maxX, minY, maxY)
    }

    /**
     * 初始化可自由拖动的小齿轮按钮：
     * - 默认停靠右上角安全区（自动避开挖孔屏摄像头与大圆角）；
     * - 短按：打开设置弹窗；
     * - 长按（未拖动）：快速刷新当前酒馆页面；
     * - 按住拖动：随意挪到屏幕任意位置并永久记忆，避免遮挡酒馆顶部自带图标。
     */
    @SuppressLint("ClickableViewAccessibility")
    private fun setupFloatingGearButton() {
        val showFloatingBtn = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
        applyFloatingButtonVisibility(showFloatingBtn)

        var downRawX = 0f
        var downRawY = 0f
        var startX = 0f
        var startY = 0f
        var isDragging = false
        var longPressTriggered = false

        val longPressRunnable = Runnable {
            if (!isDragging) {
                longPressTriggered = true
                Toast.makeText(this, "正在刷新酒馆页面…", Toast.LENGTH_SHORT).show()
                webView.reload()
            }
        }

        btnQuickSettings.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downRawX = event.rawX
                    downRawY = event.rawY
                    startX = view.x
                    startY = view.y
                    isDragging = false
                    longPressTriggered = false
                    mainHandler.removeCallbacks(longPressRunnable)
                    mainHandler.postDelayed(longPressRunnable, 520L)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!isDragging && hypot(dx.toDouble(), dy.toDouble()) > touchSlopPx) {
                        isDragging = true
                        mainHandler.removeCallbacks(longPressRunnable)
                    }
                    if (isDragging) {
                        val b = getSafeOverlayBounds(view)
                        view.x = (startX + dx).coerceIn(b[0], b[1])
                        view.y = (startY + dy).coerceIn(b[2], b[3])
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    if (isDragging) {
                        val b = getSafeOverlayBounds(view)
                        val spanX = b[1] - b[0]
                        val spanY = b[3] - b[2]
                        val xRatio = if (spanX > 0f) ((view.x - b[0]) / spanX).coerceIn(0f, 1f) else 1f
                        val yRatio = if (spanY > 0f) ((view.y - b[2]) / spanY).coerceIn(0f, 1f) else 0f
                        prefs.edit()
                            .putFloat(KEY_GEAR_POS_X_RATIO, xRatio)
                            .putFloat(KEY_GEAR_POS_Y_RATIO, yRatio)
                            .apply()
                    } else if (!longPressTriggered) {
                        showSettingsDialog(isFirstLaunch = false)
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    mainHandler.removeCallbacks(longPressRunnable)
                    true
                }

                else -> false
            }
        }
    }

    private fun applySavedGearPosition() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return

        val b = getSafeOverlayBounds(btnQuickSettings)
        val minX = b[0]
        val maxX = b[1]
        val minY = b[2]
        val maxY = b[3]

        if (prefs.contains(KEY_GEAR_POS_X_RATIO) && prefs.contains(KEY_GEAR_POS_Y_RATIO)) {
            val xRatio = prefs.getFloat(KEY_GEAR_POS_X_RATIO, 1f).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat(KEY_GEAR_POS_Y_RATIO, 0f).coerceIn(0f, 1f)
            btnQuickSettings.x = (minX + xRatio * (maxX - minX)).coerceIn(minX, maxX)
            btnQuickSettings.y = (minY + yRatio * (maxY - minY)).coerceIn(minY, maxY)
        } else {
            // 默认放在右上角安全区内（略低于顶栏，避开挖孔与圆角）
            btnQuickSettings.x = (maxX - dp(10)).coerceIn(minX, maxX)
            btnQuickSettings.y = (minY + dp(10)).coerceIn(minY, maxY)
        }
    }

    private fun clampGearIndicatorIntoBounds() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return
        val b = getSafeOverlayBounds(btnQuickSettings)
        btnQuickSettings.x = btnQuickSettings.x.coerceIn(b[0], b[1])
        btnQuickSettings.y = btnQuickSettings.y.coerceIn(b[2], b[3])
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
                    val b = getSafeOverlayBounds(view)
                    view.x = (startX + (event.rawX - downRawX)).coerceIn(b[0], b[1])
                    view.y = (startY + (event.rawY - downRawY)).coerceIn(b[2], b[3])
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val b = getSafeOverlayBounds(view)
                    val spanX = b[1] - b[0]
                    val spanY = b[3] - b[2]
                    val xRatio = if (spanX > 0f) ((view.x - b[0]) / spanX).coerceIn(0f, 1f) else 0f
                    val yRatio = if (spanY > 0f) ((view.y - b[2]) / spanY).coerceIn(0f, 1f) else 0f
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
                    val b = getSafeOverlayBounds(view)
                    view.x = (startX + (event.rawX - downRawX)).coerceIn(b[0], b[1])
                    view.y = (startY + (event.rawY - downRawY)).coerceIn(b[2], b[3])
                    true
                }

                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    val b = getSafeOverlayBounds(view)
                    val spanX = b[1] - b[0]
                    val spanY = b[3] - b[2]
                    val xRatio = if (spanX > 0f) ((view.x - b[0]) / spanX).coerceIn(0f, 1f) else 0f
                    val yRatio = if (spanY > 0f) ((view.y - b[2]) / spanY).coerceIn(0f, 1f) else 0f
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
     * 在根容器首次完成布局或横竖屏切换导致宽高变化时，统一还原小齿轮、电量与时间三个浮标的位置并限制在安全区内
     */
    private fun setupFloatingIndicatorsBoundsWatcher() {
        rootContainer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val w = rootContainer.width
            val h = rootContainer.height
            if (w > 0 && h > 0 && (w != lastOverlayRootWidth || h != lastOverlayRootHeight)) {
                lastOverlayRootWidth = w
                lastOverlayRootHeight = h
                btnQuickSettings.post { applySavedGearPosition() }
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

        val b = getSafeOverlayBounds(tvTimeIndicator)
        val minX = b[0]
        val maxX = b[1]
        val minY = b[2]
        val maxY = b[3]

        if (prefs.contains(KEY_TIME_POS_X_RATIO) && prefs.contains(KEY_TIME_POS_Y_RATIO)) {
            val xRatio = prefs.getFloat(KEY_TIME_POS_X_RATIO, 0f).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat(KEY_TIME_POS_Y_RATIO, 0f).coerceIn(0f, 1f)
            tvTimeIndicator.x = (minX + xRatio * (maxX - minX)).coerceIn(minX, maxX)
            tvTimeIndicator.y = (minY + yRatio * (maxY - minY)).coerceIn(minY, maxY)
        } else {
            // 默认放在左上角安全区电量百分比右侧，互不遮挡
            tvTimeIndicator.x = (minX + dp(48)).coerceIn(minX, maxX)
            tvTimeIndicator.y = (minY + dp(10)).coerceIn(minY, maxY)
        }
    }

    private fun clampTimeIndicatorIntoBounds() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return
        val b = getSafeOverlayBounds(tvTimeIndicator)
        tvTimeIndicator.x = tvTimeIndicator.x.coerceIn(b[0], b[1])
        tvTimeIndicator.y = tvTimeIndicator.y.coerceIn(b[2], b[3])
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

        val b = getSafeOverlayBounds(tvBatteryIndicator)
        val minX = b[0]
        val maxX = b[1]
        val minY = b[2]
        val maxY = b[3]

        if (prefs.contains(KEY_BATTERY_POS_X_RATIO) && prefs.contains(KEY_BATTERY_POS_Y_RATIO)) {
            val xRatio = prefs.getFloat(KEY_BATTERY_POS_X_RATIO, 0f).coerceIn(0f, 1f)
            val yRatio = prefs.getFloat(KEY_BATTERY_POS_Y_RATIO, 0f).coerceIn(0f, 1f)
            tvBatteryIndicator.x = (minX + xRatio * (maxX - minX)).coerceIn(minX, maxX)
            tvBatteryIndicator.y = (minY + yRatio * (maxY - minY)).coerceIn(minY, maxY)
        } else {
            // 默认放在左上角安全区不显眼位置（避开挖孔与右上角小齿轮）
            tvBatteryIndicator.x = (minX + dp(10)).coerceIn(minX, maxX)
            tvBatteryIndicator.y = (minY + dp(10)).coerceIn(minY, maxY)
        }
    }

    private fun clampBatteryIndicatorIntoBounds() {
        val rootW = rootContainer.width
        val rootH = rootContainer.height
        if (rootW <= 0 || rootH <= 0) return
        val b = getSafeOverlayBounds(tvBatteryIndicator)
        tvBatteryIndicator.x = tvBatteryIndicator.x.coerceIn(b[0], b[1])
        tvBatteryIndicator.y = tvBatteryIndicator.y.coerceIn(b[2], b[3])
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
                    val ov = overlayWebView
                    if (ov != null) {
                        val history = ov.copyBackForwardList()
                        val prevUrl = if (history.currentIndex > 0) {
                            history.getItemAtIndex(history.currentIndex - 1)?.url
                        } else {
                            null
                        }
                        if (ov.canGoBack() && prevUrl != "about:blank") {
                            ov.goBack()
                        } else {
                            closeOverlayPage()
                        }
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
        val ov = ensureOverlayWebView()
        overlayShouldClearHistoryOnBlank = false
        overlayContainer.visibility = View.VISIBLE
        overlayContainer.bringToFront()
        ov.loadUrl(url)
    }

    private fun closeOverlayPage() {
        if (!isOverlayShowing()) return
        overlayContainer.visibility = View.GONE
        overlayShouldClearHistoryOnBlank = true
        destroyOverlayWebView()
        hideSystemBars()
        ensureFirstLaunchSettingsIfNeeded()
    }

    private fun destroyOverlayWebView() {
        val ov = overlayWebView ?: return
        overlayWebView = null
        try {
            ov.stopLoading()
            ov.loadUrl("about:blank")
            (ov.parent as? ViewGroup)?.removeView(ov)
            ov.destroy()
        } catch (_: Exception) {
        }
    }

    private fun scheduleTempWebViewCleanup(tempWebView: WebView, destroyedFlag: AtomicBoolean) {
        mainHandler.postDelayed({
            if (destroyedFlag.compareAndSet(false, true)) {
                try {
                    tempWebView.stopLoading()
                    tempWebView.destroy()
                } catch (_: Exception) {
                }
            }
        }, 5000L)
    }

    /**
     * 关闭系统 Force Dark / Algorithmic Darkening，防止国产 ROM 在深色模式下对网页或原生 <select> 弹窗强行二次反色导致白底白字
     */
    private fun disableWebViewForceDark(target: WebView) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            target.isForceDarkAllowed = false
        }
        target.settings.apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                setAlgorithmicDarkeningAllowed(false)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                @Suppress("DEPRECATION")
                forceDark = WebSettings.FORCE_DARK_OFF
            }
        }
    }

    /**
     * 浮层 WebView 的按需懒加载初始化：仅在打开站外链接时创建，关闭即销毁，节省常驻内存与启动耗时
     */
    @SuppressLint("SetJavaScriptEnabled")
    private fun ensureOverlayWebView(): WebView {
        overlayWebView?.let { return it }
        val ov = WebView(this)
        ov.layoutParams = FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        overlayWebContainer.removeAllViews()
        overlayWebContainer.addView(ov)
        disableWebViewForceDark(ov)
        ov.settings.apply {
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

        ov.setBackgroundColor(0xFF0E0D12.toInt())

        ov.webViewClient = object : WebViewClient() {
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

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (url == "about:blank" && overlayShouldClearHistoryOnBlank) {
                    overlayShouldClearHistoryOnBlank = false
                    view?.clearHistory()
                }
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                destroyOverlayWebView()
                overlayContainer.visibility = View.GONE
                return true
            }
        }

        ov.webChromeClient = object : WebChromeClient() {
            // 浮层里的 target="_blank" / window.open 也直接在浮层内打开，不弹新窗口
            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: android.os.Message?
            ): Boolean {
                val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
                val tempWebView = WebView(this@MainActivity)
                val destroyed = AtomicBoolean(false)
                tempWebView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        tempView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        request?.url?.let { ov.loadUrl(it.toString()) }
                        if (destroyed.compareAndSet(false, true)) {
                            tempView?.destroy()
                        }
                        return true
                    }
                }
                scheduleTempWebViewCleanup(tempWebView, destroyed)
                transport.webView = tempWebView
                resultMsg.sendToTarget()
                return true
            }
        }

        ov.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            handleWebViewDownload(url, userAgent, contentDisposition, mimetype)
        }
        overlayWebView = ov
        return ov
    }

    /**
     * 判断某个链接是否属于当前配置的酒馆服务器（同域名/IP + 同端口，并兼容 http 80 自动跳转 https 443）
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
        if (tavernPort == targetPort) return true

        // 仅填写域名（默认补全 http:// -> 80）后若服务端自动 301/302 升级到 https://（443），仍视为同一酒馆主机
        if (tavernUri.port == -1 &&
            tavernUri.scheme.equals("http", ignoreCase = true) &&
            targetUri.scheme.equals("https", ignoreCase = true) &&
            targetPort == 443
        ) {
            return true
        }
        return false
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
            suppressNextAutoPipBriefly()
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
        webView.setBackgroundColor(0xFF0E0D12.toInt())
        webView.isScrollbarFadingEnabled = true
        disableWebViewForceDark(webView)

        // 禁用 Android 系统自带的 Autofill 自动填充框架（彻底阻止点击密码框时系统弹窗索要“设备解锁码/锁屏密码”）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            // 关键：禁止系统在切后台/息屏时降级 WebView 渲染进程优先级，防止流式生成与 JS 被挂起
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, false)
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
        // 注入切后台 AI 回复完成提醒桥接
        webView.addJavascriptInterface(ReplyNotifyBridge(), "STReplyNotifyBridge")
        // 注入密码/API Key 辅助粘贴桥接（绕过厂商安全键盘禁止粘贴）
        webView.addJavascriptInterface(PasteAssistBridge(), "STPasteBridge")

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
                if (renderingOfflineErrorPage) {
                    renderingOfflineErrorPage = false
                    return
                }
                CookieManager.getInstance().flush()
                val parsedUri = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                val scheme = parsedUri?.scheme?.lowercase(Locale.ROOT).orEmpty()
                if (scheme == "http" || scheme == "https") {
                    authAutoTriedKeys.clear()
                    commitVerifiedHttpAuthAccounts()
                    injectDownloadHelperScript()
                    if (isSameHostAsTavern(parsedUri!!)) {
                        injectPasswordHelperScript()
                        injectPasteAssistScript()
                        injectReplyNotifyScript()
                        injectPerformanceModeScript(isPerfModeEnabledCached)
                        injectPowerSaverModeScript(isPowerSaverEnabledCached)
                        if (isPerfModeEnabledCached || isPowerSaverEnabledCached) {
                            mainHandler.postDelayed({
                                if (!mainWebViewDestroyed && !isFinishing && !isDestroyed) {
                                    runCatching {
                                        webView.evaluateJavascript(
                                            "(window.__stPerfModeActive || window.__stPowerSaverActive) && window.__stOptimizePerfImages && window.__stOptimizePerfImages();",
                                            null
                                        )
                                    }
                                }
                            }, 1800L)
                        }
                    }
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                // 当主框架连接失败（例如电脑端酒馆尚未启动或局域网 IP 变动）时，友好提示并支持一键修改地址
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString() ?: "无法连接到酒馆服务器"
                    if (desc.contains("ERR_ABORTED", ignoreCase = true)) return
                    val failingUrl = request.url?.toString().orEmpty()
                    renderOfflineErrorPage(failingUrl, desc)
                }
            }

            /**
             * 云酒馆 / 开了 basicAuthMode 的酒馆会返回 401 要求 HTTP 基础认证。
             * 支持多账户选择、认证成功后再持久化、并发请求去重队列，以及慢响应下的防死循环降级。
             */
            override fun onReceivedHttpAuthRequest(
                view: WebView?,
                handler: HttpAuthHandler,
                host: String,
                realm: String
            ) {
                val key = "$host|$realm"
                if (key !in authAutoTriedKeys) {
                    val cached = authCache[key]
                    if (cached != null) {
                        authAutoTriedKeys.add(key)
                        handler.proceed(cached.first, cached.second)
                        return
                    }
                    val autoLogin = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
                    val defaultAccount = getDefaultSavedAccount()
                    if (autoLogin && defaultAccount != null) {
                        authAutoTriedKeys.add(key)
                        authCache[key] = defaultAccount.username to defaultAccount.password
                        @Suppress("DEPRECATION")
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
                    awaitingAuthVerification.remove(key)
                }

                if (isFinishing || isDestroyed) {
                    handler.cancel()
                    return
                }

                enqueueOrShowHttpAuthDialog(handler, host, realm, key in authAutoTriedKeys)
            }

            /**
             * 自建云酒馆常用自签证书，证书无效时 WebView 会直接白屏。
             * 这里明确告知风险，由用户自己决定是否继续访问，并对并发请求做弹窗去重与生命周期保护。
             */
            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler,
                error: SslError?
            ) {
                if (isFinishing || isDestroyed) {
                    handler.cancel()
                    return
                }
                val errorHost = error?.url?.let {
                    runCatching { Uri.parse(it).host?.lowercase(Locale.ROOT) }.getOrNull()
                }.orEmpty()
                if (errorHost.isNotEmpty() && errorHost in acceptedSelfSignedHosts) {
                    handler.proceed()
                    return
                }
                enqueueOrShowSslDialog(handler, errorHost)
            }

            override fun onRenderProcessGone(
                view: WebView?,
                detail: RenderProcessGoneDetail?
            ): Boolean {
                if (view === webView && !mainWebViewDestroyed) {
                    mainWebViewDestroyed = true
                    (view.parent as? ViewGroup)?.removeView(view)
                    runCatching { view.destroy() }
                    if (!isFinishing && !isDestroyed) {
                        Toast.makeText(
                            this@MainActivity,
                            "网页渲染进程已恢复，正在重新加载酒馆…",
                            Toast.LENGTH_SHORT
                        ).show()
                        mainHandler.post {
                            if (!isFinishing && !isDestroyed) {
                                recreate()
                            }
                        }
                    }
                }
                return true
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
                val destroyed = AtomicBoolean(false)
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
                        if (destroyed.compareAndSet(false, true)) {
                            tempView?.destroy()
                        }
                        return true
                    }
                }
                scheduleTempWebViewCleanup(tempWebView, destroyed)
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
                    suppressNextAutoPipBriefly()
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
     * 注意：部分国产手机系统的文件管理器对 `application/json` 过滤较严，且包含系统未注册的自定义扩展名时，必须保留全类型通配符以确保所有文件可选。
     */
    private fun resolveAcceptMimeTypes(rawTypes: List<String>): List<String> {
        if (rawTypes.isEmpty()) return emptyList()
        val items = rawTypes
            .flatMap { it.split(",") }
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }

        if (items.isEmpty()) return emptyList()

        // 如果包含 json、jsonl、txt、charx、yaml 等后缀或通配符，直接返回 `*/*`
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
                if (guessed.isNullOrBlank()) {
                    // 只要含有系统不认识的自定义扩展名（如 .byaf / .card 等），就退回 `*/*` 防止被系统文件管理器屏蔽
                    return emptyList()
                }
                mimeSet.add(guessed)
            }
        }
        return mimeSet.toList()
    }

    /**
     * 在页面加载完成后注入辅助脚本：
     * 1. 监听带有 `download` 属性的 `<a>` 点击以及 JS 动态创建后直接调用 `a.click()` 的情况，记录真实文件名。
     * 2. 对 `blob:` 链接同步在前端发起 `fetch(blobUrl)` 读取为 Base64 并回传原生保存，避免 `URL.revokeObjectURL` 抢先释放导致导出失败。
     */
    private fun injectDownloadHelperScript() {
        val js = """
            (function() {
                if (window.__stAndroidDownloadHooked) return;
                window.__stAndroidDownloadHooked = true;

                window.__stFetchBlobToAndroid = function(blobUrl, suggestedName, mimeType) {
                    try {
                        fetch(blobUrl)
                            .then(function(res) { return res.blob(); })
                            .then(function(blob) {
                                var reader = new FileReader();
                                reader.onloadend = function() {
                                    var base64data = reader.result;
                                    var finalMime = blob.type || mimeType || 'application/octet-stream';
                                    if (window.STAndroidDownloader) {
                                        window.STAndroidDownloader.saveBase64Data(base64data, suggestedName || '', finalMime);
                                    }
                                };
                                reader.readAsDataURL(blob);
                            })
                            .catch(function(err) {
                                if (window.STAndroidDownloader) {
                                    window.STAndroidDownloader.onBlobError(String(err));
                                }
                            });
                    } catch (err) {
                        if (window.STAndroidDownloader) {
                            window.STAndroidDownloader.onBlobError(String(err));
                        }
                    }
                };

                if (!window.__stAnchorClickHooked && window.HTMLAnchorElement) {
                    window.__stAnchorClickHooked = true;
                    var origAnchorClick = HTMLAnchorElement.prototype.click;
                    HTMLAnchorElement.prototype.click = function() {
                        var dlName = this.getAttribute ? this.getAttribute('download') : '';
                        var href = this.href || '';
                        if (dlName && window.STAndroidDownloader) {
                            window.STAndroidDownloader.recordSuggestedFileName(dlName);
                        }
                        if (href.indexOf('blob:') === 0 && window.STAndroidDownloader) {
                            window.__stFetchBlobToAndroid(href, dlName || '', '');
                            return;
                        }
                        return origAnchorClick.apply(this, arguments);
                    };
                }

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
                        window.__stFetchBlobToAndroid(href, dlName || '', '');
                    }
                }, true);
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun consumeFreshSuggestedFileName(): String? {
        val name = lastClickedDownloadFilename
        val at = lastClickedDownloadFilenameAt
        lastClickedDownloadFilename = null
        lastClickedDownloadFilenameAt = 0L
        if (name.isNullOrBlank()) return null
        return if ((SystemClock.elapsedRealtime() - at) <= 4000L) name else null
    }

    private fun withWriteStoragePermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            action()
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            action()
        } else {
            pendingStorageDownloadAction = action
            try {
                storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            } catch (_: Exception) {
                pendingStorageDownloadAction = null
                Toast.makeText(this, "无法申请存储写入权限", Toast.LENGTH_SHORT).show()
            }
        }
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

        val suggestedName = consumeFreshSuggestedFileName()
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

    private fun findBasicAuthHeaderForUri(uri: Uri): String? {
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        if (host.isEmpty()) return null
        val cached = authCache.entries.firstOrNull { (k, _) ->
            k.substringBefore("|").equals(host, ignoreCase = true)
        }?.value
        val creds = cached ?: if (isSameHostAsTavern(uri) &&
            prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
        ) {
            getDefaultSavedAccount()?.let { it.username to it.password }
        } else {
            null
        } ?: return null

        val token = Base64.encodeToString(
            "${creds.first}:${creds.second}".toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        return "Basic $token"
    }

    /**
     * 使用系统 DownloadManager 下载 HTTP/HTTPS 文件（附带 Cookie、User-Agent 与 BasicAuth 认证头；自签证书主机改走 WebView fetch）
     */
    private fun enqueueSystemHttpDownload(
        url: String,
        userAgent: String?,
        contentDisposition: String?,
        mimeType: String?,
        suggestedName: String
    ) {
        val targetUri = Uri.parse(url)
        val targetHost = targetUri.host?.lowercase(Locale.ROOT).orEmpty()
        val fileName = sanitizeFileName(
            suggestedName.ifBlank {
                URLUtil.guessFileName(url, contentDisposition, mimeType)
            },
            mimeType
        )

        // 自签证书 HTTPS 主机无法通过系统 DownloadManager 校验证书，直接走 WebView 内 fetch 保存
        if (targetHost.isNotEmpty() && targetHost in acceptedSelfSignedHosts) {
            fetchBlobFromWebView(url, fileName, mimeType.orEmpty())
            return
        }

        withWriteStoragePermission {
            try {
                val request = DownloadManager.Request(targetUri).apply {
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
                    val basicAuth = findBasicAuthHeaderForUri(targetUri)
                    if (!basicAuth.isNullOrBlank()) {
                        addRequestHeader("Authorization", basicAuth)
                    }

                    setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
                }

                val dm = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                dm.enqueue(request)
                Toast.makeText(
                    this,
                    "已开始导出到系统「下载 (Downloads)」目录: $fileName",
                    Toast.LENGTH_LONG
                ).show()
            } catch (_: Exception) {
                // 如果系统 DownloadManager 因特定原因失败，回退为前端 fetch 转 Base64 保存
                fetchBlobFromWebView(url, fileName, mimeType.orEmpty())
            }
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
        val resolvedHint = suggestedName?.takeIf { it.isNotBlank() } ?: consumeFreshSuggestedFileName()
        runOnUiThread {
            withWriteStoragePermission {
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
                            resolvedHint ?: buildTimestampFileName(detectedMime),
                            detectedMime
                        )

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
        }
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
        if (cleaned.isBlank() ||
            cleaned.equals("download.bin", ignoreCase = true) ||
            cleaned.equals("downloadfile.bin", ignoreCase = true)
        ) {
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
                lastClickedDownloadFilenameAt = SystemClock.elapsedRealtime()
            }
        }

        @JavascriptInterface
        fun downloadBlobUrl(blobUrl: String?, suggestedName: String?) {
            if (blobUrl.isNullOrBlank()) return
            if (!suggestedName.isNullOrBlank()) {
                lastClickedDownloadFilename = suggestedName.trim()
                lastClickedDownloadFilenameAt = SystemClock.elapsedRealtime()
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
     * 供 WebView 内部调用的多账户密码免解锁保存与切换桥接类
     * 安全加固：不向网页暴露任何读取明文密码的接口，且所有写/管理操作均校验会话私密令牌。
     */
    inner class AccountManagerBridge {
        @JavascriptInterface
        fun saveAccountFromWeb(token: String?, username: String?, password: String?) {
            if (token != accountBridgeToken) return
            val u = username?.trim().orEmpty()
            val p = password.orEmpty()
            if (p.isEmpty()) return
            val finalUser = u.ifEmpty { "默认用户" }
            runOnUiThread {
                upsertSavedAccount(finalUser, p, setAsDefault = true)
                Toast.makeText(
                    this@MainActivity,
                    "已保存账户：$finalUser",
                    Toast.LENGTH_SHORT
                ).show()
                refreshWebPasswordHelper()
            }
        }

        @JavascriptInterface
        fun selectDefaultAccountFromWeb(token: String?, username: String?) {
            if (token != accountBridgeToken) return
            val u = username?.trim().orEmpty()
            if (u.isEmpty()) return
            runOnUiThread {
                prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, u).apply()
                authCache.clear()
            }
        }

        @JavascriptInterface
        fun setAutoFillFromWeb(token: String?, enabled: Boolean) {
            if (token != accountBridgeToken) return
            prefs.edit().putBoolean(KEY_AUTO_FILL_ON_LOAD, enabled).apply()
        }

        @JavascriptInterface
        fun openAccountManagerFromWeb(token: String?) {
            if (token != accountBridgeToken) return
            runOnUiThread {
                showAccountManagerDialog(onAccountsUpdated = {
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
        TavernBookmarkStore.clearAccountBinding(prefs, username)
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
        val safeBridgeToken = JSONObject.quote(accountBridgeToken)
        val js = """
            (function() {
                if (window !== window.top) return;
                var __stBridgeToken = $safeBridgeToken;
                window.__stAccountState = JSON.parse($initialStateJson);

                function getParentBlock(el) {
                    var p = el && el.parentElement;
                    if (p && p.parentElement) p = p.parentElement;
                    if (p && p.parentElement) p = p.parentElement;
                    return p || document.body;
                }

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
                    var container = pwdInput.closest('form') || getParentBlock(pwdInput);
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
                    var scope = pwdInput.closest('form') || getParentBlock(pwdInput);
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
                    bar.style.cssText = 'margin-top:8px;margin-bottom:8px;padding:10px 12px;background:rgba(22,25,29,0.94);border:1px solid rgba(126,155,176,0.45);border-radius:8px;color:#E5E9EF;font-size:13px;text-align:left;line-height:1.5;box-shadow:0 4px 12px rgba(0,0,0,0.35);';

                    // 第一行：下拉选择已存账户 + 填入按钮 + 管理按钮
                    var rowTop = document.createElement('div');
                    rowTop.style.cssText = 'display:flex;align-items:center;gap:6px;flex-wrap:wrap;';

                    var selectEl = document.createElement('select');
                    selectEl.style.cssText = 'flex:1;min-width:130px;padding:5px 8px;background:#111315;color:#E5E9EF;border:1px solid #2A2F36;border-radius:6px;font-size:13px;outline:none;';

                    var btnFill = document.createElement('button');
                    btnFill.type = 'button';
                    btnFill.textContent = '填入密码';
                    btnFill.style.cssText = 'padding:5px 10px;background:#7E9BB0;color:#0E1114;border:none;border-radius:6px;font-weight:bold;font-size:12.5px;cursor:pointer;';

                    var btnManage = document.createElement('button');
                    btnManage.type = 'button';
                    btnManage.textContent = '管理';
                    btnManage.style.cssText = 'padding:5px 8px;background:#1D2126;color:#D8DEE6;border:1px solid #2A2F36;border-radius:6px;font-size:12px;cursor:pointer;';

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
                                window.STAccountBridge.selectDefaultAccountFromWeb(__stBridgeToken, acc.u);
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
                            window.STAccountBridge.openAccountManagerFromWeb(__stBridgeToken);
                        }
                    });

                    cbAuto.addEventListener('change', function() {
                        if (window.__stAccountState) {
                            window.__stAccountState.autoFill = cbAuto.checked;
                        }
                        if (window.STAccountBridge) {
                            window.STAccountBridge.setAutoFillFromWeb(__stBridgeToken, cbAuto.checked);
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
                            window.STAccountBridge.saveAccountFromWeb(__stBridgeToken, uVal, pVal);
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

                    var scope = form || getParentBlock(pwdInput);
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
                    // 已经进入酒馆主界面后彻底停止并销毁监听，防止聊天流式输出期间无效 DOM 扫描拖慢性能
                    if (isInMainTavernApp()) {
                        if (window.__stPasswordObs) {
                            try { window.__stPasswordObs.disconnect(); } catch (e) {}
                            window.__stPasswordObs = null;
                        }
                        if (window.__stPwdScanTimer) {
                            clearTimeout(window.__stPwdScanTimer);
                            window.__stPwdScanTimer = null;
                        }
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
                if (!window.__stPasswordObserverAdded && !isInMainTavernApp()) {
                    window.__stPasswordObserverAdded = true;
                    window.__stPasswordObs = new MutationObserver(function() {
                        if (window.__stPwdScanTimer) return;
                        window.__stPwdScanTimer = setTimeout(function() {
                            window.__stPwdScanTimer = null;
                            scanPasswordInputs();
                        }, 150);
                    });
                    if (document.body) {
                        window.__stPasswordObs.observe(document.body, { childList: true, subtree: true });
                    }
                }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun commitVerifiedHttpAuthAccounts() {
        if (awaitingAuthVerification.isEmpty()) return
        val snapshot = awaitingAuthVerification.entries.toList()
        awaitingAuthVerification.clear()
        for ((_, info) in snapshot) {
            val (user, pass, shouldRemember) = info
            if (shouldRemember && (user.isNotEmpty() || pass.isNotEmpty())) {
                upsertSavedAccount(user.ifEmpty { "默认用户" }, pass, setAsDefault = true)
            }
        }
    }

    private fun enqueueOrShowHttpAuthDialog(
        handler: HttpAuthHandler,
        host: String,
        realm: String,
        failedPreviously: Boolean
    ) {
        if (activeHttpAuthDialog?.isShowing == true ||
            activeAccountManagerDialog?.isShowing == true ||
            activeAddEditAccountDialog?.isShowing == true
        ) {
            pendingHttpAuthQueue.add(PendingHttpAuth(handler, host, realm))
            return
        }
        showHttpAuthDialog(handler, host, realm, failedPreviously)
    }

    private fun processNextPendingHttpAuth() {
        if (isFinishing || isDestroyed) {
            pendingHttpAuthQueue.forEach { it.handler.cancel() }
            pendingHttpAuthQueue.clear()
            return
        }
        while (pendingHttpAuthQueue.isNotEmpty()) {
            val next = pendingHttpAuthQueue.removeAt(0)
            val key = "${next.host}|${next.realm}"
            val cached = authCache[key]
            if (cached != null) {
                next.handler.proceed(cached.first, cached.second)
                continue
            }
            showHttpAuthDialog(next.handler, next.host, next.realm, key in authAutoTriedKeys)
            return
        }
    }

    private fun enqueueOrShowSslDialog(handler: SslErrorHandler, errorHost: String) {
        if (activeSslDialog?.isShowing == true) {
            pendingSslQueue.add(PendingSslRequest(handler, errorHost))
            return
        }
        val dialog = newThemedAlertDialogBuilder()
            .setTitle("证书不受信任")
            .setMessage(
                "该地址的 HTTPS 证书无效或已过期，常见于自建服务器未配置正式证书。\n\n" +
                    "继续访问会降低连接安全性（可能被中间人窃听）。确定要继续吗？"
            )
            .setCancelable(false)
            .setPositiveButton("继续访问") { _, _ ->
                activeSslDialog = null
                if (errorHost.isNotEmpty()) {
                    acceptedSelfSignedHosts.add(errorHost)
                }
                handler.proceed()
                val rest = pendingSslQueue.toList()
                pendingSslQueue.clear()
                for (item in rest) {
                    if (item.host == errorHost || errorHost.isEmpty()) {
                        if (item.host.isNotEmpty()) acceptedSelfSignedHosts.add(item.host)
                        item.handler.proceed()
                    } else {
                        pendingSslQueue.add(item)
                    }
                }
                if (pendingSslQueue.isNotEmpty() && !isFinishing && !isDestroyed) {
                    val next = pendingSslQueue.removeAt(0)
                    enqueueOrShowSslDialog(next.handler, next.host)
                }
            }
            .setNegativeButton("取消") { _, _ ->
                activeSslDialog = null
                handler.cancel()
                val rest = pendingSslQueue.toList()
                pendingSslQueue.clear()
                rest.forEach { it.handler.cancel() }
            }
            .create()
        dialog.setOnShowListener { styleDialogButtonsToPreventMisalignment(dialog) }
        dialog.setOnDismissListener {
            if (activeSslDialog === dialog) activeSslDialog = null
        }
        activeSslDialog = dialog
        dialog.show()
    }

    /**
     * 弹出酒馆账号密码输入框（用于云酒馆 / 开启 basicAuthMode 的公网酒馆）
     * 支持：
     * 1. 顶部下拉框一键选择已保存的多账户并自动填入；
     * 2. 登录验证通过后再写入多账户列表（避免错密码覆盖正确账户）；
     * 3. 勾选“下次自动使用默认账户登录”；
     * 4. 直接打开账户管理器增删改账户，并在关闭后干净返回同一认证框。
     */
    private fun showHttpAuthDialog(
        handler: HttpAuthHandler,
        host: String,
        realm: String,
        failedPreviously: Boolean = false
    ) {
        if (isFinishing || isDestroyed) {
            handler.cancel()
            return
        }
        val key = "$host|$realm"
        val themedCtx = getThemedDialogContext()
        val accounts = loadSavedAccounts()
        val defaultAccount = getDefaultSavedAccount()

        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(12), dp(22), dp(4))
        }

        if (failedPreviously) {
            val tvErr = TextView(themedCtx).apply {
                text = "账号或密码验证失败，请核对后重新输入"
                textSize = 12.5f
                setTextColor(0xFFFF6B6B.toInt())
                setPadding(0, 0, 0, dp(8))
            }
            container.addView(tvErr)
        }

        val etUser = EditText(themedCtx).apply {
            hint = "用户名"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val etPass = EditText(themedCtx).apply {
            hint = "密码"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setSingleLine()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }

        // 若已有保存的账户，顶部提供“选择已存账户”下拉框，点选立刻自动填好账号密码
        if (accounts.isNotEmpty()) {
            val tvSelectLabel = TextView(themedCtx).apply {
                text = "选择已保存的账户（点选自动填密码）："
                textSize = 12.5f
                setPadding(0, 0, 0, dp(4))
            }
            val spinner = AppCompatSpinner(themedCtx)
            val labels = accounts.map { "账户：${it.username}" }
            val adapter = ArrayAdapter(
                themedCtx,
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

        val cbRemember = CheckBox(themedCtx).apply {
            text = "记住此账号和密码（登录成功后保存）"
            isChecked = true
            textSize = 13f
        }
        val cbAutoLogin = CheckBox(themedCtx).apply {
            text = "下次打开直接用此账户自动登录"
            isChecked = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
            textSize = 13f
        }
        container.addView(cbRemember)
        container.addView(cbAutoLogin)

        val authDialog = newThemedAlertDialogBuilder()
            .setTitle("酒馆需要登录 ($host)")
            .setView(container)
            .setCancelable(false)
            .setPositiveButton("登录") { _, _ ->
                activeHttpAuthDialog = null
                val user = etUser.text?.toString()?.trim().orEmpty()
                val pass = etPass.text?.toString().orEmpty()
                prefs.edit().putBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, cbAutoLogin.isChecked).apply()

                authAutoTriedKeys.add(key)
                authCache[key] = user to pass
                if (cbRemember.isChecked && (user.isNotEmpty() || pass.isNotEmpty())) {
                    awaitingAuthVerification[key] = Triple(user, pass, true)
                } else {
                    awaitingAuthVerification.remove(key)
                    if (user.isNotEmpty()) {
                        prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, user).apply()
                    }
                }

                @Suppress("DEPRECATION")
                webView.setHttpAuthUsernamePassword(host, realm, user, pass)
                handler.proceed(user, pass)

                val remaining = mutableListOf<PendingHttpAuth>()
                for (item in pendingHttpAuthQueue) {
                    if ("${item.host}|${item.realm}" == key) {
                        item.handler.proceed(user, pass)
                    } else {
                        remaining.add(item)
                    }
                }
                pendingHttpAuthQueue.clear()
                pendingHttpAuthQueue.addAll(remaining)
                processNextPendingHttpAuth()
            }
            .setNeutralButton("管理账户") { _, _ ->
                activeHttpAuthDialog = null
                showAccountManagerDialog(
                    onAccountsUpdated = null,
                    onClosed = {
                        showHttpAuthDialog(handler, host, realm, failedPreviously)
                    }
                )
            }
            .setNegativeButton("取消") { _, _ ->
                activeHttpAuthDialog = null
                awaitingAuthVerification.remove(key)
                authAutoTriedKeys.remove(key)
                handler.cancel()

                val remaining = mutableListOf<PendingHttpAuth>()
                for (item in pendingHttpAuthQueue) {
                    if ("${item.host}|${item.realm}" == key) {
                        item.handler.cancel()
                    } else {
                        remaining.add(item)
                    }
                }
                pendingHttpAuthQueue.clear()
                pendingHttpAuthQueue.addAll(remaining)
                processNextPendingHttpAuth()
            }
            .create()
        authDialog.setOnShowListener { styleDialogButtonsToPreventMisalignment(authDialog) }
        authDialog.setOnDismissListener {
            if (activeHttpAuthDialog === authDialog) activeHttpAuthDialog = null
        }
        activeHttpAuthDialog = authDialog
        authDialog.show()
    }

    /**
     * 小齿轮设置里的「多账户管理 / 编辑弹窗」：
     * 支持查看所有已保存账户（可滚动）、切换默认自动填充账户、新增账户、修改账号密码、删除账户。
     * 注意区分 onAccountsUpdated（内部刷新）与 onClosed（用户关闭管理窗口），防止递归堆叠弹窗。
     */
    private fun showAccountManagerDialog(
        onAccountsUpdated: (() -> Unit)? = null,
        onClosed: (() -> Unit)? = null
    ) {
        if (isFinishing || isDestroyed) {
            onClosed?.invoke()
            return
        }
        activeAccountManagerDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val accounts = loadSavedAccounts()
        val defaultUser = getDefaultSavedAccount()?.username.orEmpty()

        val root = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }

        val cbAutoFillWeb = CheckBox(themedCtx).apply {
            text = "打开网页登录页时自动填入默认账户密码"
            isChecked = prefs.getBoolean(KEY_AUTO_FILL_ON_LOAD, true)
            textSize = 13.5f
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean(KEY_AUTO_FILL_ON_LOAD, isChecked).apply()
                onAccountsUpdated?.invoke()
            }
        }
        val cbAutoLoginHttp = CheckBox(themedCtx).apply {
            text = "遇到弹窗认证时自动使用默认账户登录"
            isChecked = prefs.getBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, true)
            textSize = 13.5f
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean(KEY_AUTO_LOGIN_HTTP_AUTH, isChecked).apply()
            }
        }
        root.addView(cbAutoFillWeb)
        root.addView(cbAutoLoginHttp)

        val listTitle = TextView(themedCtx).apply {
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
        var reopeningInternally = false

        for (acc in accounts) {
            val isDefault = acc.username.equals(defaultUser, ignoreCase = true)
            val row = LinearLayout(themedCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }

            val tvInfo = TextView(themedCtx).apply {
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
                    reopeningInternally = true
                    managerDialog?.dismiss()
                    onAccountsUpdated?.invoke()
                    showAccountManagerDialog(onAccountsUpdated, onClosed)
                }
            }

            val btnEdit = Button(themedCtx).apply {
                text = "编辑"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    reopeningInternally = true
                    managerDialog?.dismiss()
                    showAddOrEditAccountDialog(existing = acc) {
                        onAccountsUpdated?.invoke()
                        showAccountManagerDialog(onAccountsUpdated, onClosed)
                    }
                }
            }

            val btnDel = Button(themedCtx).apply {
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
                    reopeningInternally = true
                    managerDialog?.dismiss()
                    onAccountsUpdated?.invoke()
                    showAccountManagerDialog(onAccountsUpdated, onClosed)
                }
            }

            row.addView(tvInfo)
            row.addView(btnEdit)
            row.addView(btnDel)
            root.addView(row)
        }

        val scrollWrapper = ScrollView(themedCtx).apply {
            addView(root)
        }

        val createdDialog = newThemedAlertDialogBuilder()
            .setTitle("多账户管理 (免设备解锁码自动填充)")
            .setView(scrollWrapper)
            .setPositiveButton("+ 新增账户") { _, _ ->
                reopeningInternally = true
                showAddOrEditAccountDialog(existing = null) {
                    onAccountsUpdated?.invoke()
                    showAccountManagerDialog(onAccountsUpdated, onClosed)
                }
            }
            .setNegativeButton("完成") { _, _ ->
                // 由 OnDismissListener 统一收尾调用 onClosed
            }
            .create()
        managerDialog = createdDialog

        createdDialog.setOnShowListener { styleDialogButtonsToPreventMisalignment(createdDialog) }
        createdDialog.setOnDismissListener {
            if (activeAccountManagerDialog === createdDialog) {
                activeAccountManagerDialog = null
            }
            if (!reopeningInternally && !isActivityDestroying && !isFinishing && !isDestroyed) {
                onAccountsUpdated?.invoke()
                if (onClosed != null) {
                    onClosed.invoke()
                } else {
                    processNextPendingHttpAuth()
                }
            }
        }
        activeAccountManagerDialog = createdDialog
        createdDialog.show()
    }

    /**
     * 新增或编辑单个账户弹窗（密码校验失败不自动关闭弹窗；支持返回键安全回到上一级）
     */
    private fun showAddOrEditAccountDialog(
        existing: SavedAccount?,
        onSaved: () -> Unit
    ) {
        if (isFinishing || isDestroyed) return
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(4))
        }
        val etUser = EditText(themedCtx).apply {
            hint = "账号 / 用户名（若酒馆只有密码框可填“默认用户”）"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setSingleLine()
            setText(existing?.username.orEmpty())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val etPass = EditText(themedCtx).apply {
            hint = "密码"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            setSingleLine()
            setText(existing?.password.orEmpty())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO
            }
        }
        val cbSetDefault = CheckBox(themedCtx).apply {
            text = "设为默认自动填入账户"
            isChecked = true
            textSize = 13.5f
        }
        container.addView(etUser)
        container.addView(etPass)
        container.addView(cbSetDefault)

        val addEditDialog = newThemedAlertDialogBuilder()
            .setTitle(if (existing == null) "新增酒馆账户" else "编辑账户：${existing.username}")
            .setView(container)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
            .create()

        addEditDialog.setOnShowListener {
            styleDialogButtonsToPreventMisalignment(addEditDialog)
            addEditDialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
                val newUser = etUser.text?.toString()?.trim().orEmpty().ifEmpty { "默认用户" }
                val newPass = etPass.text?.toString().orEmpty()
                if (newPass.isEmpty()) {
                    Toast.makeText(this, "密码不能为空", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (existing != null && !existing.username.equals(newUser, ignoreCase = true)) {
                    deleteSavedAccount(existing.username)
                }
                upsertSavedAccount(newUser, newPass, setAsDefault = cbSetDefault.isChecked)
                Toast.makeText(this, "已保存账户：$newUser", Toast.LENGTH_SHORT).show()
                addEditDialog.dismiss()
            }
        }
        addEditDialog.setOnDismissListener {
            if (activeAddEditAccountDialog === addEditDialog) {
                activeAddEditAccountDialog = null
            }
            if (!isActivityDestroying && !isFinishing && !isDestroyed) {
                onSaved()
            }
        }
        activeAddEditAccountDialog = addEditDialog
        addEditDialog.show()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun dpF(value: Int): Float =
        value * resources.displayMetrics.density

    private fun getActiveModeEffectSpec(): ModeEffectSpec? {
        if (!isModeFxEnabledCached) return null
        val pal = getCurrentConsolePalette()
        val fx = pal.effectsConfig
        return when {
            isPerfModeEnabledCached -> (fx?.perf ?: ModeEffectSpec.defaultPerf()).takeIf { it.enabled }
            isPowerSaverEnabledCached -> (fx?.eco ?: ModeEffectSpec.defaultEco()).takeIf { it.enabled }
            else -> null
        }
    }

    private fun getPerfEffectSpec(palette: ConsoleThemePalette): ModeEffectSpec =
        palette.effectsConfig?.perf ?: ModeEffectSpec.defaultPerf()

    private fun getEcoEffectSpec(palette: ConsoleThemePalette): ModeEffectSpec =
        palette.effectsConfig?.eco ?: ModeEffectSpec.defaultEco()

    /**
     * 将极轻量的纯色护眼滤镜层挂到目标 Window 的 decorView 顶层（完全点击穿透，无需悬浮窗权限）。
     */
    private fun attachEyeCareOverlay(targetWindow: Window?) {
        val decor = targetWindow?.decorView as? ViewGroup ?: return
        var overlay = decor.findViewWithTag<View>(EYE_CARE_OVERLAY_TAG)
        if (overlay == null) {
            overlay = View(this).apply {
                tag = EYE_CARE_OVERLAY_TAG
                isClickable = false
                isFocusable = false
                isFocusableInTouchMode = false
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            decor.addView(
                overlay,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
            eyeCareOverlays.add(WeakReference(overlay))
        } else {
            overlay.bringToFront()
        }
        val palCfg = runCatching { getCurrentConsolePalette().eyeCareConfig }.getOrNull()
        val tintColor = ModeFxConstants.computeEyeCareColor(
            isEyeCareEnabledCached,
            eyeCareToneCached,
            eyeCareIntensityCached,
            palCfg,
            eyeCareCustomColorOverride
        )
        overlay.setBackgroundColor(tintColor)
        overlay.visibility = if (tintColor == Color.TRANSPARENT) View.GONE else View.VISIBLE
    }

    private fun updateAllEyeCareOverlays() {
        val palCfg = runCatching { getCurrentConsolePalette().eyeCareConfig }.getOrNull()
        val tintColor = ModeFxConstants.computeEyeCareColor(
            isEyeCareEnabledCached,
            eyeCareToneCached,
            eyeCareIntensityCached,
            palCfg,
            eyeCareCustomColorOverride
        )
        val vis = if (tintColor == Color.TRANSPARENT) View.GONE else View.VISIBLE
        val it = eyeCareOverlays.iterator()
        while (it.hasNext()) {
            val view = it.next().get()
            if (view == null || !view.isAttachedToWindow) {
                if (view == null) it.remove()
                continue
            }
            view.setBackgroundColor(tintColor)
            view.visibility = vis
        }
        // 确保主窗口与当前控制台弹窗的护眼层始终同步
        attachEyeCareOverlay(window)
        settingsDialog?.window?.let { attachEyeCareOverlay(it) }
        activeSubConsoleDialog?.window?.let { attachEyeCareOverlay(it) }
    }

    /**
     * 在当前最顶层可见窗口（优先控制台弹窗 window，其次 Activity decorView）播放一次性切换爆发特效。
     * 始终放在护眼滤镜层之下，这样开启护眼模式时红/绿爆发光也会被柔和护眼色温包裹。
     */
    private fun playModeBurst(spec: ModeEffectSpec, ignoreMasterSwitch: Boolean = false) {
        if ((!ignoreMasterSwitch && (!isModeFxEnabledCached || isReduceMotionCached)) || !spec.enabled || spec.burstStyle == "none" || isFinishing || isDestroyed) return
        activeModeBurstView?.cancel()
        activeModeBurstView = null

        val targetDecor = (settingsDialog?.takeIf { it.isShowing }?.window?.decorView as? ViewGroup)
            ?: (window.decorView as? ViewGroup)
            ?: return
        val burst = ModeBurstOverlayView(
            context = this,
            spec = spec,
            isLightMode = !isEffectiveDarkMode()
        ) {
            activeModeBurstView = null
        }
        val lp = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val eyeView = targetDecor.findViewWithTag<View>(EYE_CARE_OVERLAY_TAG)
        if (eyeView != null) {
            val idx = targetDecor.indexOfChild(eyeView)
            if (idx >= 0) targetDecor.addView(burst, idx, lp) else targetDecor.addView(burst, lp)
        } else {
            targetDecor.addView(burst, lp)
        }
        activeModeBurstView = burst
        burst.startBurst()
    }

    private fun stopGearPulse() {
        gearPulseAnimator?.let {
            it.removeAllListeners()
            it.cancel()
        }
        gearPulseAnimator = null
    }

    private fun updateGearModeVisual() {
        if (!::btnQuickSettings.isInitialized) return
        val spec = getActiveModeEffectSpec()
        if (spec != null && spec.showGearAccent && isPerfModeEnabledCached) {
            val fillC = ModeFxConstants.withAlphaInt(ModeFxConstants.darken(spec.scrimColor, 0.72f), 112)
            btnQuickSettings.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fillC)
                setStroke(dp(1).coerceAtLeast(2), ModeFxConstants.withAlphaInt(spec.primaryColor, 205))
            }
            btnQuickSettings.setTextColor(ModeFxConstants.withAlphaInt(spec.coreColor, 245))
            if (isGeneratingInWeb && isActivityResumed && !isReduceMotionCached) {
                if (gearPulseAnimator == null) {
                    gearPulseAnimator = ValueAnimator.ofFloat(0.46f, 0.90f).apply {
                        duration = 950L
                        repeatMode = ValueAnimator.REVERSE
                        repeatCount = ValueAnimator.INFINITE
                        addUpdateListener { va ->
                            btnQuickSettings.alpha = va.animatedValue as Float
                        }
                        start()
                    }
                }
            } else {
                stopGearPulse()
                btnQuickSettings.alpha = 0.56f
            }
        } else if (spec != null && spec.showGearAccent && isPowerSaverEnabledCached) {
            stopGearPulse()
            val fillC = ModeFxConstants.withAlphaInt(ModeFxConstants.darken(spec.scrimColor, 0.72f), 96)
            btnQuickSettings.background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(fillC)
                setStroke(dp(1).coerceAtLeast(2), ModeFxConstants.withAlphaInt(spec.secondaryColor, 175))
            }
            btnQuickSettings.setTextColor(ModeFxConstants.withAlphaInt(spec.coreColor, 235))
            btnQuickSettings.alpha = 0.40f
        } else {
            stopGearPulse()
            btnQuickSettings.setBackgroundResource(R.drawable.bg_floating_gear)
            btnQuickSettings.setTextColor(Color.argb(224, 255, 255, 255))
            btnQuickSettings.alpha = 0.38f
        }
    }

    private fun loadTavernUrl(rawUrl: String) {
        val finalUrl = normalizeServerUrl(rawUrl)
        if (finalUrl.isEmpty()) {
            showSettingsDialog(isFirstLaunch = true)
            return
        }
        renderingOfflineErrorPage = false
        authAutoTriedKeys.clear()
        webView.loadUrl(finalUrl)
    }

    private fun escapeHtml(text: String): String {
        val sb = StringBuilder(text.length + 16)
        for (ch in text) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#39;")
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * 当无法连接到局域网酒馆服务器时展示的内置深色引导页
     */
    private fun renderOfflineErrorPage(failingUrl: String, errorDescription: String) {
        val safeUrl = escapeHtml(failingUrl)
        val safeDesc = escapeHtml(errorDescription)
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
                        background: #111315;
                        color: #E5E9EF;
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
                        background: #1B1E22;
                        border: 1px solid #2A2F36;
                        border-radius: 14px;
                        padding: 24px 20px;
                        box-shadow: 0 8px 24px rgba(0,0,0,0.45);
                    }
                    h2 {
                        margin: 0 0 10px;
                        font-size: 18.5px;
                        color: #E5E9EF;
                    }
                    p {
                        margin: 8px 0;
                        font-size: 13.5px;
                        line-height: 1.6;
                        color: #8D96A3;
                        word-break: break-all;
                    }
                    .code {
                        display: inline-block;
                        background: #14171A;
                        border: 1px solid #2A2F36;
                        padding: 4px 8px;
                        border-radius: 6px;
                        color: #7E9BB0;
                        font-family: monospace;
                        font-size: 12.5px;
                    }
                    .tips {
                        text-align: left;
                        margin-top: 14px;
                        padding: 12px;
                        background: #16191D;
                        border: 1px solid #252A31;
                        border-radius: 8px;
                        font-size: 12.5px;
                        color: #8D96A3;
                    }
                    .btn {
                        margin-top: 16px;
                        display: inline-block;
                        background: #7E9BB0;
                        color: #0E1114;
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
                    <p>当前地址：<span class="code">$safeUrl</span></p>
                    <p>错误信息：$safeDesc</p>
                    <div class="tips">
                        <strong>排查建议：</strong><br/>
                        点击屏幕<strong>右上角半透明小齿轮</strong>（或<strong>摇一摇手机</strong>）修改 IP 与端口。
                    </div>
                    <a class="btn" href="$safeUrl">重新连接</a>
                </div>
            </body>
            </html>
        """.trimIndent()
        renderingOfflineErrorPage = true
        webView.loadDataWithBaseURL(failingUrl, html, "text/html", "UTF-8", failingUrl)
    }

    private fun ensureFirstLaunchSettingsIfNeeded() {
        val savedUrl = prefs.getString(KEY_SERVER_URL, null)?.trim().orEmpty()
        val hasBookmark = TavernBookmarkStore.loadBookmarks(prefs).isNotEmpty()
        if (savedUrl.isEmpty() &&
            !hasBookmark &&
            !isFinishing &&
            !isDestroyed &&
            !isOverlayShowing() &&
            settingsDialog?.isShowing != true &&
            updateProgressDialog?.isShowing != true
        ) {
            showSettingsDialog(isFirstLaunch = true)
        }
    }

    private fun activateBookmarkAndLoad(bookmark: TavernBookmark, closeConsole: Boolean = true) {
        TavernBookmarkStore.setActiveBookmark(prefs, bookmark)
        if (bookmark.accountUser.isNotBlank()) {
            val hasAcc = loadSavedAccounts().any {
                it.username.equals(bookmark.accountUser, ignoreCase = true)
            }
            if (hasAcc) {
                prefs.edit().putString(KEY_DEFAULT_ACCOUNT_USER, bookmark.accountUser).apply()
                authCache.clear()
                refreshWebPasswordHelper()
            }
        }
        if (closeConsole) {
            settingsDialog?.dismiss()
        }
        Toast.makeText(
            this,
            "已切换到「${TavernBookmarkStore.displayLabel(bookmark)}」",
            Toast.LENGTH_SHORT
        ).show()
        loadTavernUrl(bookmark.url)
    }

    private fun getNotifyModeShortLabel(mode: Int): String {
        return when (mode) {
            NOTIFY_MODE_BANNER_SOUND -> "横幅+提示音"
            NOTIFY_MODE_BANNER_SILENT -> "静音横幅"
            NOTIFY_MODE_STATUS_BAR -> "静默图标"
            NOTIFY_MODE_VIBRATE_ONLY -> "仅震动"
            else -> "横幅+提示音"
        }
    }

    /**
     * 方案三「哑光极简控制台」：
     * - 底部宽幅抽屉弹出（无窄边拥挤），深浅色全去黄字；
     * - 顶部横向自定义酒馆书签快切 + 2×2 高频快捷开关磁贴 + 下方精简子项入口。
     */
    private fun showSettingsDialog(
        isFirstLaunch: Boolean,
        draftUrl: String? = null,
        draftLabel: String? = null,
        initialScrollY: Int = 0,
        fixedEasterEggIndex: Int? = null,
        advanceRotation: Boolean = true
    ) {
        if (settingsDialog?.isShowing == true || isFinishing || isDestroyed) return

        if (advanceRotation) {
            ConsoleThemeStore.advanceRotationIfNeeded(this, prefs)
        }
        val palette = getCurrentConsolePalette()
        val sheetCtx = getBottomSheetContext()
        val dialogView = LayoutInflater.from(sheetCtx).inflate(R.layout.dialog_settings, null)

        val layoutSettingsRoot = dialogView.findViewById<LinearLayout>(R.id.layoutSettingsRoot)
        val layoutConsoleTopbar = dialogView.findViewById<LinearLayout>(R.id.layoutConsoleTopbar)
        val scrollSettingsBody = dialogView.findViewById<ScrollView>(R.id.scrollSettingsBody)
        val tvConsoleTitle = dialogView.findViewById<TextView>(R.id.tvConsoleTitle)
        val tvConsoleVerBadge = dialogView.findViewById<TextView>(R.id.tvConsoleVerBadge)
        val viewConsoleGauge = dialogView.findViewById<ConsoleGaugeView>(R.id.viewConsoleGauge)
        val viewConsoleAmbientFx = dialogView.findViewById<ConsoleAmbientFxView>(R.id.viewConsoleAmbientFx)
        val btnConsoleRefresh = dialogView.findViewById<FrameLayout>(R.id.btnConsoleRefresh)
        val ivConsoleRefresh = dialogView.findViewById<ImageView>(R.id.ivConsoleRefresh)
        val btnToggleTheme = dialogView.findViewById<FrameLayout>(R.id.btnToggleTheme)
        val ivToggleTheme = dialogView.findViewById<ImageView>(R.id.ivToggleTheme)
        val btnConsoleClose = dialogView.findViewById<FrameLayout>(R.id.btnConsoleClose)
        val ivConsoleClose = dialogView.findViewById<ImageView>(R.id.ivConsoleClose)

        val layoutFirstLaunchBox = dialogView.findViewById<LinearLayout>(R.id.layoutFirstLaunchBox)
        val tvFirstLaunchTitle = dialogView.findViewById<TextView>(R.id.tvFirstLaunchTitle)
        val tvFirstLaunchHint = dialogView.findViewById<TextView>(R.id.tvFirstLaunchHint)
        val etFirstBookmarkLabel = dialogView.findViewById<EditText>(R.id.etFirstBookmarkLabel)
        val etServerUrl = dialogView.findViewById<EditText>(R.id.etServerUrl)
        val btnFirstLaunchConnect = dialogView.findViewById<TextView>(R.id.btnFirstLaunchConnect)

        val containerConsoleSections = dialogView.findViewById<LinearLayout>(R.id.containerConsoleSections)
        val layoutBookmarksSection = dialogView.findViewById<LinearLayout>(R.id.layoutBookmarksSection)
        val containerBookmarkPills = dialogView.findViewById<LinearLayout>(R.id.containerBookmarkPills)
        val scrollBookmarkPills = dialogView.findViewById<View>(R.id.scrollBookmarkPills)
        val layoutSiteUrlBar = dialogView.findViewById<LinearLayout>(R.id.layoutSiteUrlBar)
        val tvCurrentSiteUrl = dialogView.findViewById<TextView>(R.id.tvCurrentSiteUrl)
        val btnOpenAccountManager = dialogView.findViewById<TextView>(R.id.btnOpenAccountManager)

        val sectionTilesGrid = dialogView.findViewById<LinearLayout>(R.id.sectionTilesGrid)
        val rowTilesTop = dialogView.findViewById<LinearLayout>(R.id.rowTilesTop)
        val rowTilesBottom = dialogView.findViewById<LinearLayout>(R.id.rowTilesBottom)
        val tileKeepScreenOn = dialogView.findViewById<LinearLayout>(R.id.tileKeepScreenOn)
        val ivTileScreenOn = dialogView.findViewById<ImageView>(R.id.ivTileScreenOn)
        val tvTileScreenOnTitle = dialogView.findViewById<TextView>(R.id.tvTileScreenOnTitle)
        val dotTileScreenOn = dialogView.findViewById<View>(R.id.dotTileScreenOn)
        val tvTileScreenOnStatus = dialogView.findViewById<TextView>(R.id.tvTileScreenOnStatus)

        val tileKeepBgAlive = dialogView.findViewById<LinearLayout>(R.id.tileKeepBgAlive)
        val ivTileBgAlive = dialogView.findViewById<ImageView>(R.id.ivTileBgAlive)
        val tvTileBgAliveTitle = dialogView.findViewById<TextView>(R.id.tvTileBgAliveTitle)
        val dotTileBgAlive = dialogView.findViewById<View>(R.id.dotTileBgAlive)
        val tvTileBgAliveStatus = dialogView.findViewById<TextView>(R.id.tvTileBgAliveStatus)

        val tileBgReplyNotify = dialogView.findViewById<LinearLayout>(R.id.tileBgReplyNotify)
        val ivTileReplyNotify = dialogView.findViewById<ImageView>(R.id.ivTileReplyNotify)
        val tvTileReplyNotifyTitle = dialogView.findViewById<TextView>(R.id.tvTileReplyNotifyTitle)
        val dotTileReplyNotify = dialogView.findViewById<View>(R.id.dotTileReplyNotify)
        val tvTileReplyNotifyStatus = dialogView.findViewById<TextView>(R.id.tvTileReplyNotifyStatus)

        val tileBackInPageNav = dialogView.findViewById<LinearLayout>(R.id.tileBackInPageNav)
        val ivTileBackNav = dialogView.findViewById<ImageView>(R.id.ivTileBackNav)
        val tvTileBackNavTitle = dialogView.findViewById<TextView>(R.id.tvTileBackNavTitle)
        val dotTileBackNav = dialogView.findViewById<View>(R.id.dotTileBackNav)
        val tvTileBackNavStatus = dialogView.findViewById<TextView>(R.id.tvTileBackNavStatus)

        val cardPerformanceMode = dialogView.findViewById<LinearLayout>(R.id.cardPerformanceMode)
        val ivPerfMode = dialogView.findViewById<ImageView>(R.id.ivPerfMode)
        val tvPerfModeTitle = dialogView.findViewById<TextView>(R.id.tvPerfModeTitle)
        val tvPerfModeSubtitle = dialogView.findViewById<TextView>(R.id.tvPerfModeSubtitle)
        val dotPerfMode = dialogView.findViewById<View>(R.id.dotPerfMode)
        val tvPerfModeStatus = dialogView.findViewById<TextView>(R.id.tvPerfModeStatus)

        val cardPowerSaverMode = dialogView.findViewById<LinearLayout>(R.id.cardPowerSaverMode)
        val ivPowerSaver = dialogView.findViewById<ImageView>(R.id.ivPowerSaver)
        val tvPowerSaverTitle = dialogView.findViewById<TextView>(R.id.tvPowerSaverTitle)
        val tvPowerSaverSubtitle = dialogView.findViewById<TextView>(R.id.tvPowerSaverSubtitle)
        val dotPowerSaver = dialogView.findViewById<View>(R.id.dotPowerSaver)
        val tvPowerSaverStatus = dialogView.findViewById<TextView>(R.id.tvPowerSaverStatus)

        val cardEyeCareMode = dialogView.findViewById<LinearLayout>(R.id.cardEyeCareMode)
        val layoutEyeCareHeader = dialogView.findViewById<LinearLayout>(R.id.layoutEyeCareHeader)
        val ivEyeCare = dialogView.findViewById<ImageView>(R.id.ivEyeCare)
        val tvEyeCareTitle = dialogView.findViewById<TextView>(R.id.tvEyeCareTitle)
        val tvEyeCareSubtitle = dialogView.findViewById<TextView>(R.id.tvEyeCareSubtitle)
        val btnEyeCareAdjust = dialogView.findViewById<TextView>(R.id.btnEyeCareAdjust)
        val dotEyeCare = dialogView.findViewById<View>(R.id.dotEyeCare)
        val tvEyeCareStatus = dialogView.findViewById<TextView>(R.id.tvEyeCareStatus)

        val cardPipKeepAlive = dialogView.findViewById<LinearLayout>(R.id.cardPipKeepAlive)
        val ivPipKeepAlive = dialogView.findViewById<ImageView>(R.id.ivPipKeepAlive)
        val tvPipKeepAliveTitle = dialogView.findViewById<TextView>(R.id.tvPipKeepAliveTitle)
        val tvPipKeepAliveSubtitle = dialogView.findViewById<TextView>(R.id.tvPipKeepAliveSubtitle)
        val dotPipKeepAlive = dialogView.findViewById<View>(R.id.dotPipKeepAlive)
        val tvPipKeepAliveStatus = dialogView.findViewById<TextView>(R.id.tvPipKeepAliveStatus)

        val cardConsoleRows = dialogView.findViewById<LinearLayout>(R.id.cardConsoleRows)
        val rowNotifySettings = dialogView.findViewById<LinearLayout>(R.id.rowNotifySettings)
        val ivRowNotify = dialogView.findViewById<ImageView>(R.id.ivRowNotify)
        val tvRowNotifyTitle = dialogView.findViewById<TextView>(R.id.tvRowNotifyTitle)
        val tvRowNotifySummary = dialogView.findViewById<TextView>(R.id.tvRowNotifySummary)
        val ivChevronNotify = dialogView.findViewById<ImageView>(R.id.ivChevronNotify)
        val divRow1 = dialogView.findViewById<View>(R.id.divRow1)

        val rowDisplaySettings = dialogView.findViewById<LinearLayout>(R.id.rowDisplaySettings)
        val ivRowDisplay = dialogView.findViewById<ImageView>(R.id.ivRowDisplay)
        val tvRowDisplayTitle = dialogView.findViewById<TextView>(R.id.tvRowDisplayTitle)
        val tvRowDisplaySummary = dialogView.findViewById<TextView>(R.id.tvRowDisplaySummary)
        val ivChevronDisplay = dialogView.findViewById<ImageView>(R.id.ivChevronDisplay)
        val divRow2 = dialogView.findViewById<View>(R.id.divRow2)

        val rowTriggerSettings = dialogView.findViewById<LinearLayout>(R.id.rowTriggerSettings)
        val ivRowTrigger = dialogView.findViewById<ImageView>(R.id.ivRowTrigger)
        val tvRowTriggerTitle = dialogView.findViewById<TextView>(R.id.tvRowTriggerTitle)
        val tvRowTriggerSummary = dialogView.findViewById<TextView>(R.id.tvRowTriggerSummary)
        val ivChevronTrigger = dialogView.findViewById<ImageView>(R.id.ivChevronTrigger)
        val divRow3 = dialogView.findViewById<View>(R.id.divRow3)

        val rowConsoleAppearance = dialogView.findViewById<LinearLayout>(R.id.rowConsoleAppearance)
        val ivRowAppearance = dialogView.findViewById<ImageView>(R.id.ivRowAppearance)
        val tvRowAppearanceTitle = dialogView.findViewById<TextView>(R.id.tvRowAppearanceTitle)
        val tvRowAppearanceSummary = dialogView.findViewById<TextView>(R.id.tvRowAppearanceSummary)
        val ivChevronAppearance = dialogView.findViewById<ImageView>(R.id.ivChevronAppearance)
        val divRow4 = dialogView.findViewById<View>(R.id.divRow4)

        val rowModeFxToggle = dialogView.findViewById<LinearLayout>(R.id.rowModeFxToggle)
        val ivRowModeFx = dialogView.findViewById<ImageView>(R.id.ivRowModeFx)
        val tvRowModeFxTitle = dialogView.findViewById<TextView>(R.id.tvRowModeFxTitle)
        val tvRowModeFxSummary = dialogView.findViewById<TextView>(R.id.tvRowModeFxSummary)
        val dotRowModeFx = dialogView.findViewById<View>(R.id.dotRowModeFx)
        val tvRowModeFxStatus = dialogView.findViewById<TextView>(R.id.tvRowModeFxStatus)
        val divRow5 = dialogView.findViewById<View>(R.id.divRow5)

        val rowReduceMotionToggle = dialogView.findViewById<LinearLayout>(R.id.rowReduceMotionToggle)
        val ivRowReduceMotion = dialogView.findViewById<ImageView>(R.id.ivRowReduceMotion)
        val tvRowReduceMotionTitle = dialogView.findViewById<TextView>(R.id.tvRowReduceMotionTitle)
        val tvRowReduceMotionSummary = dialogView.findViewById<TextView>(R.id.tvRowReduceMotionSummary)
        val dotRowReduceMotion = dialogView.findViewById<View>(R.id.dotRowReduceMotion)
        val tvRowReduceMotionStatus = dialogView.findViewById<TextView>(R.id.tvRowReduceMotionStatus)
        val divRow6 = dialogView.findViewById<View>(R.id.divRow6)

        val rowUpdateSettings = dialogView.findViewById<LinearLayout>(R.id.rowUpdateSettings)
        val ivRowUpdate = dialogView.findViewById<ImageView>(R.id.ivRowUpdate)
        val tvRowUpdateTitle = dialogView.findViewById<TextView>(R.id.tvRowUpdateTitle)
        val tvRowUpdateVersion = dialogView.findViewById<TextView>(R.id.tvRowUpdateVersion)
        val ivChevronUpdate = dialogView.findViewById<ImageView>(R.id.ivChevronUpdate)

        val tvConsoleFooterHint = dialogView.findViewById<TextView>(R.id.tvConsoleFooterHint)
        val divEasterEgg = dialogView.findViewById<View>(R.id.divEasterEgg)
        val sectionEasterEgg = dialogView.findViewById<LinearLayout>(R.id.sectionEasterEgg)
        val scrollEasterEgg = dialogView.findViewById<ViewGroup>(R.id.scrollEasterEgg)
        val tvConsoleEasterEgg = dialogView.findViewById<TextView>(R.id.tvConsoleEasterEgg)

        // 1. 统一着色、外观边框、背景肌理与字体气质
        val density = resources.displayMetrics.density
        val cardStrokePx = if (palette.isPixelWinter) dp(2) else dp(1)
        val pillStrokePx = dp(1)
        layoutSettingsRoot.background = palette.topSheetBackground(
            topRadiusPx = dpF(20),
            strokePx = cardStrokePx,
            density = density
        )
        tvConsoleTitle.setTextColor(palette.textPrimary)
        tvConsoleVerBadge.text = "v${getCurrentAppVersionName()}"
        tvConsoleVerBadge.setTextColor(
            if (palette.isInk || palette.isPixelWinter) palette.accent else palette.textSecondary
        )
        tvConsoleVerBadge.background = palette.badgeDrawable(
            fillColor = palette.surfacePill,
            strokeColor = palette.borderSubtle,
            strokePx = dp(1),
            radiusPx = dpF(10),
            density = density
        )

        btnConsoleRefresh.background = palette.pillCard(
            fillColor = palette.surfacePill,
            strokeColor = palette.borderSubtle,
            strokePx = pillStrokePx,
            radiusPx = dpF(17),
            density = density
        )
        ivConsoleRefresh.setColorFilter(palette.textPrimary)

        btnToggleTheme.background = palette.pillCard(
            fillColor = palette.surfacePill,
            strokeColor = palette.borderSubtle,
            strokePx = pillStrokePx,
            radiusPx = dpF(17),
            density = density
        )
        ivToggleTheme.setImageResource(
            if (palette.isDark) R.drawable.ic_console_theme_dark else R.drawable.ic_console_theme_light
        )
        ivToggleTheme.setColorFilter(palette.textPrimary)

        btnConsoleClose.background = palette.pillCard(
            fillColor = palette.surfacePill,
            strokeColor = palette.borderSubtle,
            strokePx = pillStrokePx,
            radiusPx = dpF(17),
            density = density
        )
        ivConsoleClose.setColorFilter(palette.textPrimary)

        cardConsoleRows.background = palette.roundedCard(
            fillColor = palette.surfaceTile,
            strokeColor = palette.borderSubtle,
            strokePx = cardStrokePx,
            radiusPx = dpF(14),
            density = density
        )
        divRow1.setBackgroundColor(palette.divider)
        divRow2.setBackgroundColor(palette.divider)
        divRow3.setBackgroundColor(palette.divider)
        divRow4.setBackgroundColor(palette.divider)
        divRow5.setBackgroundColor(palette.divider)
        divRow6.setBackgroundColor(palette.divider)

        listOf(ivRowNotify, ivRowDisplay, ivRowTrigger, ivRowAppearance, ivRowModeFx, ivRowReduceMotion, ivRowUpdate).forEach {
            it.setColorFilter(palette.textSecondary)
        }
        if (palette.isInk || palette.isPixelWinter) {
            ivRowAppearance.setColorFilter(palette.accent)
        }
        listOf(ivChevronNotify, ivChevronDisplay, ivChevronTrigger, ivChevronAppearance, ivChevronUpdate).forEach {
            it.setColorFilter(palette.textSecondary)
        }
        listOf(tvRowNotifyTitle, tvRowDisplayTitle, tvRowTriggerTitle, tvRowAppearanceTitle, tvRowModeFxTitle, tvRowReduceMotionTitle, tvRowUpdateTitle).forEach {
            it.setTextColor(palette.textPrimary)
        }
        listOf(tvRowNotifySummary, tvRowDisplaySummary, tvRowTriggerSummary, tvRowAppearanceSummary, tvRowModeFxSummary, tvRowReduceMotionSummary, tvRowUpdateVersion).forEach {
            it.setTextColor(palette.textSecondary)
        }
        tvConsoleFooterHint.setTextColor(palette.textSecondary)
        divEasterEgg.setBackgroundColor(palette.divider)
        val easterCfg = palette.easterConfig ?: ConsoleEasterConfig.defaults()
        val easterItems = easterCfg.items?.takeIf { it.isNotEmpty() } ?: ConsoleEasterEggs.patterns
        var currentEasterEggIdx = when {
            fixedEasterEggIndex != null -> fixedEasterEggIndex.coerceIn(0, easterItems.lastIndex)
            easterCfg.mode == "fixed" -> easterCfg.fixedIndex.coerceIn(0, easterItems.lastIndex)
            easterCfg.mode == "sequence" -> {
                val prevSeq = prefs.getInt(KEY_EASTER_SEQ_INDEX, 0)
                val nextSeq = if (advanceRotation && easterCfg.rotateOnOpen) {
                    (prevSeq + 1) % easterItems.size
                } else {
                    prevSeq % easterItems.size
                }
                prefs.edit().putInt(KEY_EASTER_SEQ_INDEX, nextSeq).apply()
                nextSeq
            }
            else -> {
                if (easterCfg.rotateOnOpen || fixedEasterEggIndex == null) {
                    if (easterItems.size <= 1) 0 else kotlin.random.Random.nextInt(easterItems.size)
                } else 0
            }
        }

        // 应用寄语布局 / 换行 / 对齐 / 字体 / 字号 / 行距 / 字距 / 透明度 / 颜色 / 内边距 / 分割线
        divEasterEgg.visibility = if (easterCfg.showDivider) View.VISIBLE else View.GONE
        sectionEasterEgg.setPadding(0, dp(easterCfg.paddingTopDp), 0, dp(easterCfg.paddingBottomDp))
        val targetGravity = when (easterCfg.align) {
            "left" -> Gravity.START
            "right" -> Gravity.END
            else -> Gravity.CENTER_HORIZONTAL
        }
        if (easterCfg.wrapText) {
            (tvConsoleEasterEgg.parent as? ViewGroup)?.removeView(tvConsoleEasterEgg)
            scrollEasterEgg.visibility = View.GONE
            sectionEasterEgg.addView(
                tvConsoleEasterEgg,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            tvConsoleEasterEgg.gravity = targetGravity
            tvConsoleEasterEgg.setPadding(dp(8), dp(4), dp(8), dp(4))
        } else {
            (scrollEasterEgg.layoutParams as? LinearLayout.LayoutParams)?.gravity = targetGravity
            tvConsoleEasterEgg.gravity = Gravity.START
        }
        tvConsoleEasterEgg.typeface = if (easterCfg.fontFamily == "follow") {
            palette.fontFamilyTypeface()
        } else {
            ConsoleThemePalette.resolveTypeface(easterCfg.fontFamily, palette.customFontTypeface)
        }
        tvConsoleEasterEgg.setTextSize(TypedValue.COMPLEX_UNIT_SP, easterCfg.fontSizeSp.coerceIn(6f, 20f))
        tvConsoleEasterEgg.setLineSpacing(0f, easterCfg.lineSpacing.coerceIn(0.8f, 1.8f))
        tvConsoleEasterEgg.letterSpacing = easterCfg.letterSpacing.coerceIn(-0.05f, 0.35f)
        tvConsoleEasterEgg.alpha = easterCfg.opacity.coerceIn(0.15f, 1.0f)
        tvConsoleEasterEgg.setTextColor(easterCfg.color ?: palette.textSecondary)
        tvConsoleEasterEgg.text = easterItems.getOrElse(currentEasterEggIdx) { easterItems[0] }

        fun advanceEasterItem() {
            if (easterItems.size <= 1) return
            currentEasterEggIdx = if (easterCfg.mode == "sequence") {
                val n = (currentEasterEggIdx + 1) % easterItems.size
                prefs.edit().putInt(KEY_EASTER_SEQ_INDEX, n).apply()
                n
            } else {
                var n = kotlin.random.Random.nextInt(easterItems.size)
                if (n == currentEasterEggIdx) n = (n + 1 + kotlin.random.Random.nextInt(easterItems.size - 1)) % easterItems.size
                n
            }
            tvConsoleEasterEgg.text = easterItems[currentEasterEggIdx]
        }
        tvConsoleEasterEgg.setOnClickListener {
            if (easterCfg.rotateOnTap) advanceEasterItem()
        }
        easterRotateRunnable?.let { mainHandler.removeCallbacks(it) }
        easterRotateRunnable = null
        if (easterCfg.enabled && easterCfg.rotateIntervalSec >= 3 && easterItems.size > 1) {
            val intervalMs = easterCfg.rotateIntervalSec * 1000L
            val r = object : Runnable {
                override fun run() {
                    if (settingsDialog?.isShowing != true || isFinishing || isDestroyed) return
                    advanceEasterItem()
                    mainHandler.postDelayed(this, intervalMs)
                }
            }
            easterRotateRunnable = r
            mainHandler.postDelayed(r, intervalMs)
        }
        tvCurrentSiteUrl.setTextColor(palette.textSecondary)
        btnOpenAccountManager.setTextColor(palette.accent)

        // 首次连接输入框样式
        layoutFirstLaunchBox.background = palette.roundedCard(
            fillColor = palette.surfaceTile,
            strokeColor = palette.borderSubtle,
            strokePx = cardStrokePx,
            radiusPx = dpF(14),
            density = density
        )
        tvFirstLaunchTitle.setTextColor(palette.textPrimary)
        tvFirstLaunchHint.setTextColor(palette.textSecondary)
        listOf(etFirstBookmarkLabel, etServerUrl).forEach { et ->
            et.background = palette.pillCard(
                fillColor = palette.surfaceInput,
                strokeColor = palette.borderSubtle,
                strokePx = dp(1),
                radiusPx = dpF(10),
                density = density
            )
            et.setTextColor(palette.textPrimary)
            et.setHintTextColor(palette.textSecondary)
        }
        btnFirstLaunchConnect.background = palette.roundedCard(
            fillColor = palette.btnPrimaryBg,
            strokeColor = if (palette.isPixelWinter) palette.borderActive else palette.btnPrimaryBg,
            strokePx = if (palette.isPixelWinter) dp(1) else 0,
            radiusPx = dpF(10),
            density = density
        )
        btnFirstLaunchConnect.setTextColor(palette.btnPrimaryText)

        // 应用 JSON 导入的高自由度布局参数（尺寸 / 列数 / 间距 / 字号 / 标题 / 显示开关 / 区块顺序）
        palette.layoutConfig?.let { cfg ->
            cfg.titleText?.let { tvConsoleTitle.text = it }
            cfg.verBadgeText?.let { tvConsoleVerBadge.text = it }
            cfg.showVersionBadge?.let { show ->
                tvConsoleVerBadge.visibility = if (show) View.VISIBLE else View.GONE
            }
            cfg.titleSizeSp?.let { tvConsoleTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, it) }
            cfg.tileTitleSizeSp?.let { sz ->
                listOf(tvTileScreenOnTitle, tvTileBgAliveTitle, tvTileReplyNotifyTitle, tvTileBackNavTitle, tvPerfModeTitle, tvPowerSaverTitle, tvEyeCareTitle, tvPipKeepAliveTitle).forEach {
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, sz)
                }
            }
            cfg.rowTitleSizeSp?.let { sz ->
                listOf(tvRowNotifyTitle, tvRowDisplayTitle, tvRowTriggerTitle, tvRowAppearanceTitle, tvRowModeFxTitle, tvRowReduceMotionTitle, tvRowUpdateTitle).forEach {
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, sz)
                }
            }
            cfg.summarySizeSp?.let { sz ->
                listOf(
                    tvTileScreenOnStatus, tvTileBgAliveStatus, tvTileReplyNotifyStatus, tvTileBackNavStatus,
                    tvPerfModeSubtitle, tvPerfModeStatus, tvPowerSaverSubtitle, tvPowerSaverStatus,
                    tvEyeCareSubtitle, tvEyeCareStatus, tvPipKeepAliveSubtitle, tvPipKeepAliveStatus,
                    tvRowNotifySummary, tvRowDisplaySummary, tvRowTriggerSummary, tvRowAppearanceSummary,
                    tvRowModeFxSummary, tvRowModeFxStatus, tvRowReduceMotionSummary, tvRowReduceMotionStatus, tvRowUpdateVersion
                ).forEach {
                    it.setTextSize(TypedValue.COMPLEX_UNIT_SP, sz)
                }
            }
            cfg.rootPaddingHorizontalDp?.let { hDp ->
                val px = dp(hDp)
                containerConsoleSections.setPadding(
                    px,
                    containerConsoleSections.paddingTop,
                    px,
                    containerConsoleSections.paddingBottom
                )
            }
            val gapPx = dp(cfg.tileGapDp ?: 10)
            if (cfg.tileColumns == 1) {
                listOf(rowTilesTop, rowTilesBottom).forEach { r ->
                    r.orientation = LinearLayout.VERTICAL
                }
                listOf(tileKeepScreenOn, tileKeepBgAlive, tileBgReplyNotify, tileBackInPageNav).forEachIndexed { i, t ->
                    t.layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        if (i == 1 || i == 3) topMargin = gapPx
                    }
                    t.minimumHeight = dp(52)
                }
                (rowTilesBottom.layoutParams as? LinearLayout.LayoutParams)?.topMargin = gapPx
            } else if (cfg.tileGapDp != null) {
                (tileKeepScreenOn.layoutParams as? LinearLayout.LayoutParams)?.marginEnd = gapPx
                (tileBgReplyNotify.layoutParams as? LinearLayout.LayoutParams)?.marginEnd = gapPx
                (rowTilesBottom.layoutParams as? LinearLayout.LayoutParams)?.topMargin = gapPx
            }
            cfg.sectionGapDp?.let { sgDp ->
                val sgPx = dp(sgDp)
                (sectionTilesGrid.layoutParams as? LinearLayout.LayoutParams)?.topMargin = sgPx
                (cardPerformanceMode.layoutParams as? LinearLayout.LayoutParams)?.topMargin = (sgPx - dp(4)).coerceAtLeast(dp(4))
                (cardPowerSaverMode.layoutParams as? LinearLayout.LayoutParams)?.topMargin = (sgPx - dp(6)).coerceAtLeast(dp(4))
                (cardEyeCareMode.layoutParams as? LinearLayout.LayoutParams)?.topMargin = (sgPx - dp(6)).coerceAtLeast(dp(4))
                (cardPipKeepAlive.layoutParams as? LinearLayout.LayoutParams)?.topMargin = (sgPx - dp(6)).coerceAtLeast(dp(4))
                (cardConsoleRows.layoutParams as? LinearLayout.LayoutParams)?.topMargin = sgPx
            }
            cfg.cardPaddingDp?.let { padDp ->
                val p = dp(padDp)
                listOf(tileKeepScreenOn, tileKeepBgAlive, tileBgReplyNotify, tileBackInPageNav).forEach {
                    it.setPadding(p, p, p, p)
                }
                val vPad = (p - dp(2)).coerceAtLeast(dp(6))
                cardPerformanceMode.setPadding(p, vPad, p, vPad)
                cardPowerSaverMode.setPadding(p, vPad, p, vPad)
                layoutEyeCareHeader.setPadding(p, vPad, p, vPad)
                cardPipKeepAlive.setPadding(p, vPad, p, vPad)
            }
            cfg.rowMinHeightDp?.let { mhDp ->
                val mhPx = dp(mhDp)
                listOf(rowNotifySettings, rowDisplaySettings, rowTriggerSettings, rowConsoleAppearance, rowModeFxToggle, rowReduceMotionToggle, rowUpdateSettings).forEach {
                    it.minimumHeight = mhPx
                }
            }
            cfg.showDividers?.let { show ->
                listOf(divRow1, divRow2, divRow3, divRow4, divRow5, divRow6).forEach {
                    it.visibility = if (show) View.VISIBLE else View.GONE
                }
            }
            cfg.dividerThicknessPx?.let { thick ->
                if (thick <= 0) {
                    listOf(divRow1, divRow2, divRow3, divRow4, divRow5, divRow6).forEach { it.visibility = View.GONE }
                } else {
                    listOf(divRow1, divRow2, divRow3, divRow4, divRow5, divRow6).forEach {
                        it.layoutParams = (it.layoutParams as LinearLayout.LayoutParams).apply {
                            height = thick
                        }
                    }
                }
            }
            cfg.showStatusDots?.let { show ->
                val vis = if (show) View.VISIBLE else View.GONE
                listOf(dotTileScreenOn, dotTileBgAlive, dotTileReplyNotify, dotTileBackNav, dotPerfMode, dotPowerSaver, dotEyeCare, dotPipKeepAlive, dotRowModeFx, dotRowReduceMotion).forEach {
                    it.visibility = vis
                }
            }
            cfg.showFooterHint?.let { show ->
                tvConsoleFooterHint.visibility = if (show) View.VISIBLE else View.GONE
            }
            cfg.hiddenSections?.let { hidden ->
                if ("topbar" in hidden) layoutConsoleTopbar.visibility = View.GONE
                if ("header_badge" in hidden) tvConsoleVerBadge.visibility = View.GONE
                if ("header_gauge" in hidden) viewConsoleGauge.visibility = View.GONE
                if ("header_refresh" in hidden) btnConsoleRefresh.visibility = View.GONE
                if ("header_theme" in hidden) btnToggleTheme.visibility = View.GONE
                if ("header_close" in hidden) btnConsoleClose.visibility = View.GONE

                if ("bookmarks" in hidden) layoutBookmarksSection.visibility = View.GONE
                if ("bookmark_pills" in hidden) scrollBookmarkPills.visibility = View.GONE
                if ("site_url" in hidden) tvCurrentSiteUrl.visibility = View.GONE
                if ("account_btn" in hidden) btnOpenAccountManager.visibility = View.GONE
                if ("site_url" in hidden && "account_btn" in hidden) layoutSiteUrlBar.visibility = View.GONE

                if ("tile_screen" in hidden) tileKeepScreenOn.visibility = View.GONE
                if ("tile_bg" in hidden) tileKeepBgAlive.visibility = View.GONE
                if ("tile_notify" in hidden) tileBgReplyNotify.visibility = View.GONE
                if ("tile_back" in hidden) tileBackInPageNav.visibility = View.GONE
                val topEmpty = "tile_screen" in hidden && "tile_bg" in hidden
                val botEmpty = "tile_notify" in hidden && "tile_back" in hidden
                if (topEmpty) {
                    rowTilesTop.visibility = View.GONE
                    (rowTilesBottom.layoutParams as? LinearLayout.LayoutParams)?.topMargin = 0
                }
                if (botEmpty) rowTilesBottom.visibility = View.GONE
                if ("tiles" in hidden || (topEmpty && botEmpty)) sectionTilesGrid.visibility = View.GONE

                if ("perf" in hidden) cardPerformanceMode.visibility = View.GONE
                if ("power" in hidden) cardPowerSaverMode.visibility = View.GONE
                if ("eye" in hidden) cardEyeCareMode.visibility = View.GONE
                if ("eye_adjust" in hidden) btnEyeCareAdjust.visibility = View.GONE
                if ("pip" in hidden) cardPipKeepAlive.visibility = View.GONE

                val rowEntries = listOf(
                    "row_notify" to rowNotifySettings,
                    "row_display" to rowDisplaySettings,
                    "row_trigger" to rowTriggerSettings,
                    "row_appearance" to rowConsoleAppearance,
                    "row_mode_fx" to rowModeFxToggle,
                    "row_reduce_motion" to rowReduceMotionToggle,
                    "row_update" to rowUpdateSettings
                )
                val rowDivs = listOf(divRow1, divRow2, divRow3, divRow4, divRow5, divRow6)
                var visibleRowCount = 0
                rowEntries.forEach { (key, view) ->
                    if (key in hidden) {
                        view.visibility = View.GONE
                    } else {
                        visibleRowCount++
                    }
                }
                if ("rows" in hidden || visibleRowCount == 0) {
                    cardConsoleRows.visibility = View.GONE
                } else {
                    val divAllowed = (cfg.showDividers ?: true) && ((cfg.dividerThicknessPx ?: 1) > 0)
                    var seenVisible = false
                    rowEntries.forEachIndexed { idx, (_, view) ->
                        val isVis = view.visibility == View.VISIBLE
                        if (idx > 0) {
                            val d = rowDivs[idx - 1]
                            d.visibility = if (divAllowed && isVis && seenVisible) View.VISIBLE else View.GONE
                        }
                        if (isVis) seenVisible = true
                    }
                }

                if ("footer" in hidden) tvConsoleFooterHint.visibility = View.GONE
                if ("easter" in hidden) {
                    sectionEasterEgg.visibility = View.GONE
                }
            }
            if (!easterCfg.enabled) {
                sectionEasterEgg.visibility = View.GONE
            }
            cfg.order?.let { orderList ->
                val sectionMap = mapOf(
                    "bookmarks" to layoutBookmarksSection,
                    "tiles" to sectionTilesGrid,
                    "perf" to cardPerformanceMode,
                    "power" to cardPowerSaverMode,
                    "eye" to cardEyeCareMode,
                    "pip" to cardPipKeepAlive,
                    "rows" to cardConsoleRows,
                    "easter" to sectionEasterEgg
                )
                val orderedViews = mutableListOf<View>(layoutFirstLaunchBox)
                for (key in orderList) {
                    sectionMap[key]?.let { if (it !in orderedViews) orderedViews.add(it) }
                    if (key == "perf" && "power" !in orderList && cardPowerSaverMode !in orderedViews) {
                        orderedViews.add(cardPowerSaverMode)
                    }
                    if (key == "power" && "eye" !in orderList && cardEyeCareMode !in orderedViews) {
                        orderedViews.add(cardEyeCareMode)
                    }
                }
                listOf("bookmarks", "tiles", "perf", "power", "eye", "pip", "rows").forEach { key ->
                    sectionMap[key]?.let { if (it !in orderedViews) orderedViews.add(it) }
                }
                if (tvConsoleFooterHint !in orderedViews) orderedViews.add(tvConsoleFooterHint)
                if (sectionEasterEgg !in orderedViews) orderedViews.add(sectionEasterEgg)

                containerConsoleSections.removeAllViews()
                for (v in orderedViews) {
                    containerConsoleSections.addView(v)
                }
            }
        }
        // 若外观配置未通过 order 指定位置，则按 easterCfg.position 摆放寄语（top / above_rows / bottom）
        if (palette.layoutConfig?.order == null && easterCfg.position != "bottom") {
            containerConsoleSections.removeView(sectionEasterEgg)
            val targetIdx = when (easterCfg.position) {
                "top" -> (containerConsoleSections.indexOfChild(layoutFirstLaunchBox) + 1).coerceAtLeast(0)
                "above_rows" -> containerConsoleSections.indexOfChild(cardConsoleRows).coerceAtLeast(0)
                else -> containerConsoleSections.childCount
            }
            containerConsoleSections.addView(sectionEasterEgg, targetIdx.coerceIn(0, containerConsoleSections.childCount))
        }
        if (!easterCfg.enabled) {
            sectionEasterEgg.visibility = View.GONE
        }
        applyConsoleTypography(layoutSettingsRoot, palette, R.id.tvConsoleEasterEgg, R.id.tvCurrentSiteUrl)

        val createdDialog = AppCompatDialog(sheetCtx, getBottomSheetThemeResId())
        createdDialog.setContentView(dialogView)
        createdDialog.setCancelable(!isFirstLaunch)
        createdDialog.setCanceledOnTouchOutside(!isFirstLaunch)

        fun styleTileState(
            tile: LinearLayout,
            icon: ImageView,
            title: TextView,
            dot: View,
            statusView: TextView,
            enabled: Boolean,
            statusText: String
        ) {
            tile.background = palette.roundedCard(
                fillColor = if (enabled) palette.surfaceTileActive else palette.surfaceTile,
                strokeColor = if (enabled) palette.borderActive else palette.borderSubtle,
                strokePx = cardStrokePx,
                radiusPx = dpF(14),
                density = density
            )
            icon.setColorFilter(if (enabled) palette.accent else palette.textSecondary)
            title.setTextColor(palette.textPrimary)
            dot.background = palette.indicatorDot(if (enabled) palette.statusOn else palette.statusOff)
            statusView.text = statusText
            statusView.setTextColor(palette.textSecondary)
        }

        fun renderBookmarkPills(bookmarks: List<TavernBookmark>, active: TavernBookmark?) {
            containerBookmarkPills.removeAllViews()
            for (bm in bookmarks) {
                val isSelected = active != null && bm.id == active.id
                val pill = LinearLayout(sheetCtx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    isClickable = true
                    isFocusable = true
                    setPadding(dp(12), dp(7), dp(12), dp(7))
                    background = palette.pillCard(
                        fillColor = if (isSelected) palette.surfacePillActive else palette.surfacePill,
                        strokeColor = if (isSelected) palette.borderActive else palette.borderSubtle,
                        strokePx = pillStrokePx,
                        radiusPx = dpF(18),
                        density = density
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = dp(8)
                    }
                }
                if (isSelected) {
                    val dot = View(sheetCtx).apply {
                        layoutParams = LinearLayout.LayoutParams(dp(6), dp(6)).apply {
                            marginEnd = dp(6)
                        }
                        background = palette.indicatorDot(palette.statusOn)
                    }
                    pill.addView(dot)
                }
                val tvLabel = TextView(sheetCtx).apply {
                    text = TavernBookmarkStore.displayLabel(bm)
                    textSize = 12.5f
                    maxLines = 1
                    isSingleLine = true
                    ellipsize = TextUtils.TruncateAt.END
                    maxWidth = dp(150)
                    typeface = Typeface.create(palette.fontFamilyTypeface(), Typeface.NORMAL)
                    setTextColor(if (isSelected) palette.textPrimary else palette.textSecondary)
                }
                pill.addView(tvLabel)
                pill.setOnClickListener {
                    if (isSelected) {
                        showAddOrEditBookmarkDialog(existing = bm) {
                            renderConsoleUiStateIfReady()
                        }
                    } else {
                        activateBookmarkAndLoad(bm, closeConsole = true)
                    }
                }
                pill.setOnLongClickListener {
                    showAddOrEditBookmarkDialog(existing = bm) {
                        renderConsoleUiStateIfReady()
                    }
                    true
                }
                containerBookmarkPills.addView(pill)
            }

            fun makeActionPill(textLabel: String, onClick: () -> Unit): TextView {
                return TextView(sheetCtx).apply {
                    text = textLabel
                    textSize = 12.5f
                    maxLines = 1
                    isSingleLine = true
                    isClickable = true
                    isFocusable = true
                    setTextColor(palette.textSecondary)
                    setPadding(dp(12), dp(7), dp(12), dp(7))
                    typeface = Typeface.create(palette.fontFamilyTypeface(), Typeface.NORMAL)
                    background = palette.pillCard(
                        fillColor = palette.surfacePill,
                        strokeColor = palette.borderSubtle,
                        strokePx = pillStrokePx,
                        radiusPx = dpF(18),
                        density = density
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = dp(8)
                    }
                    setOnClickListener { onClick() }
                }
            }

            containerBookmarkPills.addView(
                makeActionPill("+ 新增") {
                    showAddOrEditBookmarkDialog(existing = null) {
                        renderConsoleUiStateIfReady()
                    }
                }
            )
            if (bookmarks.isNotEmpty()) {
                containerBookmarkPills.addView(
                    makeActionPill("管理") {
                        showBookmarkManagerDialog {
                            renderConsoleUiStateIfReady()
                        }
                    }
                )
            }
        }

        lateinit var renderConsoleUiState: () -> Unit
        renderConsoleUiState = {
            val bookmarks = TavernBookmarkStore.loadBookmarks(prefs)
            val activeBookmark = TavernBookmarkStore.getActiveBookmark(prefs, bookmarks)
            val currentUrl = prefs.getString(KEY_SERVER_URL, null)?.trim().orEmpty()
            val showFirstBox = isFirstLaunch && bookmarks.isEmpty() && currentUrl.isEmpty()

            val hiddenSet = palette.layoutConfig?.hiddenSections ?: emptySet()
            layoutFirstLaunchBox.visibility = if (showFirstBox) View.VISIBLE else View.GONE
            layoutBookmarksSection.visibility = if (showFirstBox || "bookmarks" in hiddenSet) View.GONE else View.VISIBLE
            btnConsoleRefresh.visibility = if (showFirstBox || "header_refresh" in hiddenSet) View.GONE else View.VISIBLE
            btnConsoleClose.visibility = if ((isFirstLaunch && bookmarks.isEmpty() && currentUrl.isEmpty()) || "header_close" in hiddenSet) View.GONE else View.VISIBLE

            if (!showFirstBox) {
                renderBookmarkPills(bookmarks, activeBookmark)
                val shownUrl = activeBookmark?.url ?: currentUrl
                val boundAccountSuffix = activeBookmark?.accountUser?.takeIf { it.isNotBlank() }
                    ?.let { " · 账户:$it" }
                    .orEmpty()
                tvCurrentSiteUrl.text = if (shownUrl.isNotEmpty()) {
                    "$shownUrl$boundAccountSuffix"
                } else {
                    "点击上方「+ 新增」添加酒馆地址"
                }
            }

            val accCount = loadSavedAccounts().size
            btnOpenAccountManager.text = if (accCount > 0) "账户 ($accCount) ›" else "账户管理 ›"

            val keepScreen = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
            styleTileState(
                tileKeepScreenOn, ivTileScreenOn, tvTileScreenOnTitle, dotTileScreenOn, tvTileScreenOnStatus,
                enabled = keepScreen,
                statusText = if (keepScreen) "已开启" else "已关闭"
            )

            val keepBg = prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)
            styleTileState(
                tileKeepBgAlive, ivTileBgAlive, tvTileBgAliveTitle, dotTileBgAlive, tvTileBgAliveStatus,
                enabled = keepBg,
                statusText = if (keepBg) "已开启" else "已关闭"
            )

            val bgNotify = prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)
            val notifyMode = getReplyNotifyMode()
            val notifyVibrate = isReplyVibrateEnabled()
            val notifyTileStatus = if (!bgNotify) {
                "已关闭"
            } else {
                val base = getNotifyModeShortLabel(notifyMode)
                if (notifyMode != NOTIFY_MODE_VIBRATE_ONLY && notifyVibrate) "$base · 震动" else base
            }
            styleTileState(
                tileBgReplyNotify, ivTileReplyNotify, tvTileReplyNotifyTitle, dotTileReplyNotify, tvTileReplyNotifyStatus,
                enabled = bgNotify,
                statusText = notifyTileStatus
            )

            val backNav = prefs.getBoolean(KEY_BACK_IN_PAGE_NAV, true)
            styleTileState(
                tileBackInPageNav, ivTileBackNav, tvTileBackNavTitle, dotTileBackNav, tvTileBackNavStatus,
                enabled = backNav,
                statusText = if (backNav) "已开启" else "已关闭"
            )

            val perfOn = isPerfModeEnabledCached
            val powerOn = isPowerSaverEnabledCached
            val perfSpec = getPerfEffectSpec(palette)
            val ecoSpec = getEcoEffectSpec(palette)
            val activeSpec = when {
                !isModeFxEnabledCached -> null
                perfOn -> perfSpec.takeIf { it.enabled }
                powerOn -> ecoSpec.takeIf { it.enabled }
                else -> null
            }

            // 模式特效总开关与防卡顿静态开关状态同步
            ivRowModeFx.setColorFilter(if (isModeFxEnabledCached) palette.accent else palette.textSecondary)
            dotRowModeFx.background = palette.indicatorDot(if (isModeFxEnabledCached) palette.statusOn else palette.statusOff)
            tvRowModeFxStatus.text = if (isModeFxEnabledCached) "已开启" else "已关闭"
            tvRowModeFxStatus.setTextColor(if (isModeFxEnabledCached) palette.accent else palette.textSecondary)
            tvRowModeFxSummary.text = if (isModeFxEnabledCached) {
                "切换过场与常驻氛围 · 长按预览"
            } else {
                "已关闭全部特效（仅保留配色变化）"
            }

            ivRowReduceMotion.setColorFilter(if (isReduceMotionCached) palette.accent else palette.textSecondary)
            dotRowReduceMotion.background = palette.indicatorDot(if (isReduceMotionCached) palette.statusOn else palette.statusOff)
            tvRowReduceMotionStatus.text = if (isReduceMotionCached) "已开启" else "已关闭"
            tvRowReduceMotionStatus.setTextColor(if (isReduceMotionCached) palette.accent else palette.textSecondary)
            tvRowReduceMotionSummary.text = if (isReduceMotionCached) {
                "已停用动画，仅保留静态配色与描边"
            } else {
                "仅保留静态配色与描边，防手机卡顿"
            }

            // 控制台顶层外框与常驻氛围特效随模式及外观 JSON 自定义特效联动
            viewConsoleAmbientFx.setTopRadiusPx(dpF(20))
            viewConsoleAmbientFx.setSpec(activeSpec, palette.isDark, isStaticOnly = isReduceMotionCached)
            viewConsoleGauge.setSpec(
                if ("header_gauge" in hiddenSet) null else activeSpec,
                palette.isDark,
                isStaticOnly = isReduceMotionCached
            )
            activeConsoleAmbientFx = viewConsoleAmbientFx
            activeConsoleGauge = viewConsoleGauge

            val sheetBaseBg = palette.topSheetBackground(
                topRadiusPx = dpF(20),
                strokePx = cardStrokePx,
                density = density
            )
            layoutSettingsRoot.background = sheetBaseBg

            val perfAccentColor = if (palette.isDark) perfSpec.primaryColor else ModeFxConstants.darken(perfSpec.primaryColor, 0.72f)
            val perfCardFill = ModeFxConstants.withAlpha(perfSpec.secondaryColor, if (palette.isDark) perfSpec.cardFillAlpha else perfSpec.cardFillAlpha * 0.58f)
            val perfCardStroke = ModeFxConstants.withAlpha(perfSpec.secondaryColor, if (palette.isDark) perfSpec.cardStrokeAlpha else perfSpec.cardStrokeAlpha * 0.88f)
            cardPerformanceMode.background = palette.roundedCard(
                fillColor = if (perfOn) perfCardFill else palette.surfaceTile,
                strokeColor = if (perfOn) perfCardStroke else palette.borderSubtle,
                strokePx = cardStrokePx,
                radiusPx = dpF(14),
                density = density
            )
            ivPerfMode.setColorFilter(if (perfOn) perfAccentColor else palette.textSecondary)
            tvPerfModeTitle.text = perfSpec.cardTitle.ifEmpty { getString(R.string.perf_mode_title) }
            tvPerfModeTitle.setTextColor(if (perfOn) perfAccentColor else palette.textPrimary)
            tvPerfModeSubtitle.text = if (perfOn) {
                perfSpec.cardSubOn.ifEmpty { "${perfSpec.heroTitle.ifEmpty { "OVERDRIVE" }} · 高刷与特效已激活" }
            } else {
                perfSpec.cardSubOff.ifEmpty { "高刷解锁 · 去模糊 · 长按预览特效" }
            }
            tvPerfModeSubtitle.setTextColor(if (perfOn && palette.isDark) ModeFxConstants.withAlphaInt(perfSpec.coreColor, 228) else palette.textSecondary)
            dotPerfMode.background = palette.indicatorDot(if (perfOn) perfSpec.primaryColor else palette.statusOff)
            tvPerfModeStatus.text = if (perfOn) {
                perfSpec.cardStatusOn.ifEmpty { "全开" }
            } else {
                perfSpec.cardStatusOff.ifEmpty { "标准" }
            }
            tvPerfModeStatus.setTextColor(if (perfOn) perfAccentColor else palette.textSecondary)

            val ecoAccentColor = if (palette.isDark) ecoSpec.secondaryColor else ModeFxConstants.darken(ecoSpec.primaryColor, 0.78f)
            val ecoCardFill = ModeFxConstants.withAlpha(ecoSpec.primaryColor, if (palette.isDark) ecoSpec.cardFillAlpha else ecoSpec.cardFillAlpha * 0.58f)
            val ecoCardStroke = ModeFxConstants.withAlpha(ecoSpec.primaryColor, if (palette.isDark) ecoSpec.cardStrokeAlpha else ecoSpec.cardStrokeAlpha * 0.88f)
            cardPowerSaverMode.background = palette.roundedCard(
                fillColor = if (powerOn) ecoCardFill else palette.surfaceTile,
                strokeColor = if (powerOn) ecoCardStroke else palette.borderSubtle,
                strokePx = cardStrokePx,
                radiusPx = dpF(14),
                density = density
            )
            ivPowerSaver.setColorFilter(if (powerOn) ecoAccentColor else palette.textSecondary)
            tvPowerSaverTitle.text = ecoSpec.cardTitle.ifEmpty { getString(R.string.power_saver_title) }
            tvPowerSaverTitle.setTextColor(if (powerOn) ecoAccentColor else palette.textPrimary)
            tvPowerSaverSubtitle.text = if (powerOn) {
                ecoSpec.cardSubOn.ifEmpty { "省电静谧 · 60Hz与柔光生效中" }
            } else {
                ecoSpec.cardSubOff.ifEmpty { "锁定60Hz · 降功耗去动画 · 长按预览" }
            }
            tvPowerSaverSubtitle.setTextColor(if (powerOn && palette.isDark) ModeFxConstants.withAlphaInt(ecoSpec.coreColor, 225) else palette.textSecondary)
            dotPowerSaver.background = palette.indicatorDot(if (powerOn) ecoSpec.primaryColor else palette.statusOff)
            tvPowerSaverStatus.text = if (powerOn) {
                ecoSpec.cardStatusOn.ifEmpty { "已开启" }
            } else {
                ecoSpec.cardStatusOff.ifEmpty { "已关闭" }
            }
            tvPowerSaverStatus.setTextColor(if (powerOn) ecoAccentColor else palette.textSecondary)

            // 护眼模式卡片（无内联展开，点击开关不跳动窗口高度；点「调节」弹无遮罩调色面板）
            val eyeOn = isEyeCareEnabledCached
            val eyeTone = eyeCareToneCached
            val eyePct = eyeCareIntensityCached
            val eyeCfg = palette.eyeCareConfig ?: ConsoleEyeCareConfig.defaults()
            val curToneSpec = eyeCfg.specForTone(eyeTone)
            val eyeSwatchColor = if (eyeTone == ModeFxConstants.EYE_TONE_CUSTOM && eyeCareCustomColorOverride != null) {
                eyeCareCustomColorOverride!!
            } else {
                curToneSpec.color
            }
            cardEyeCareMode.background = palette.roundedCard(
                fillColor = if (eyeOn) palette.surfaceTileActive else palette.surfaceTile,
                strokeColor = if (eyeOn) palette.borderActive else palette.borderSubtle,
                strokePx = cardStrokePx,
                radiusPx = dpF(14),
                density = density
            )
            val eyeAccentVisual = if (eyeOn) eyeSwatchColor else palette.textSecondary
            ivEyeCare.setColorFilter(eyeAccentVisual)
            tvEyeCareTitle.setTextColor(palette.textPrimary)
            tvEyeCareSubtitle.text = if (eyeOn) {
                "${curToneSpec.label} · ${eyePct}%"
            } else if ("eye_adjust" in hiddenSet) {
                "柔和滤镜 · 长按可调色温强度"
            } else {
                "柔和滤镜 · 点右侧「调节」改色温强度"
            }
            tvEyeCareSubtitle.setTextColor(palette.textSecondary)
            btnEyeCareAdjust.background = palette.pillCard(
                fillColor = palette.surfacePill,
                strokeColor = palette.borderSubtle,
                strokePx = pillStrokePx,
                radiusPx = dpF(10),
                density = density
            )
            btnEyeCareAdjust.setTextColor(if (eyeOn) palette.accent else palette.textSecondary)
            dotEyeCare.background = palette.indicatorDot(if (eyeOn) eyeSwatchColor else palette.statusOff)
            tvEyeCareStatus.text = if (eyeOn) "已开启" else "已关闭"
            tvEyeCareStatus.setTextColor(if (eyeOn) palette.accent else palette.textSecondary)

            val pipSupported = canUsePip()
            val pipOn = pipSupported && isPipKeepAliveEnabledCached
            cardPipKeepAlive.background = palette.roundedCard(
                fillColor = if (pipOn) palette.surfaceTileActive else palette.surfaceTile,
                strokeColor = if (pipOn) palette.borderActive else palette.borderSubtle,
                strokePx = cardStrokePx,
                radiusPx = dpF(14),
                density = density
            )
            cardPipKeepAlive.alpha = if (pipSupported) 1.0f else 0.55f
            ivPipKeepAlive.setColorFilter(if (pipOn) palette.accent else palette.textSecondary)
            tvPipKeepAliveTitle.setTextColor(palette.textPrimary)
            tvPipKeepAliveSubtitle.text = when {
                !pipSupported -> "当前系统不支持画中画（需 Android 8.0+）"
                pipOn -> "切后台自动缩为小窗 · 保持全力运行"
                else -> "开启性能模式时默认联动 · 可独立开关"
            }
            tvPipKeepAliveSubtitle.setTextColor(palette.textSecondary)
            dotPipKeepAlive.background = palette.indicatorDot(if (pipOn) palette.statusOn else palette.statusOff)
            tvPipKeepAliveStatus.text = when {
                !pipSupported -> "不可用"
                pipOn -> "已开启"
                else -> "已关闭"
            }
            tvPipKeepAliveStatus.setTextColor(if (pipOn) palette.accent else palette.textSecondary)

            val activeSlot = getActiveThemeSlot()
            val rotatingCount = ConsoleThemeStore.loadSlots(this@MainActivity, prefs).count { it.rotation }
            val rotMark = if (ConsoleThemeStore.isRotationEnabled(prefs) && rotatingCount >= 2) " ⟳" else ""
            tvRowAppearanceSummary.text = "${activeSlot.name}$rotMark"

            tvRowNotifySummary.text = if (!bgNotify) {
                "已关闭（点此开启或配置通知方式与震动）"
            } else {
                val modeFull = when (notifyMode) {
                    NOTIFY_MODE_BANNER_SOUND -> "横幅弹窗 + 提示音"
                    NOTIFY_MODE_BANNER_SILENT -> "仅横幅弹窗 (静音)"
                    NOTIFY_MODE_STATUS_BAR -> "仅通知栏静默图标"
                    NOTIFY_MODE_VIBRATE_ONLY -> "仅震动提示 (不弹通知)"
                    else -> "横幅弹窗 + 提示音"
                }
                val vibPart = if (notifyMode == NOTIFY_MODE_VIBRATE_ONLY || notifyVibrate) " · 震动开" else " · 震动关"
                "$modeFull$vibPart"
            }

            val displayParts = mutableListOf<String>()
            if (prefs.getBoolean(KEY_SHOW_BATTERY, true)) {
                displayParts.add("电量 ${prefs.getInt(KEY_BATTERY_SIZE_SP, BATTERY_DEFAULT_SIZE_SP)}sp")
            }
            if (prefs.getBoolean(KEY_SHOW_TIME, true)) {
                displayParts.add("时间 ${prefs.getInt(KEY_TIME_SIZE_SP, TIME_DEFAULT_SIZE_SP)}sp")
            }
            displayParts.add(if (prefs.getBoolean(KEY_AVOID_CUTOUT, true)) "挖孔避让" else "全屏延伸")
            displayParts.add(if (prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)) "外部浏览器" else "内层浮窗")
            tvRowDisplaySummary.text = displayParts.joinToString(" · ")

            ensureAtLeastOneTriggerEnabled()
            val triggerParts = mutableListOf<String>()
            if (prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)) triggerParts.add("小齿轮")
            if (prefs.getBoolean(KEY_TRIGGER_SHAKE, true)) {
                triggerParts.add("摇一摇(${resolveShakeSensitivityLabel(getShakeSensitivityLevel())})")
            }
            if (prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)) triggerParts.add("三连击")
            if (prefs.getBoolean(KEY_TRIGGER_VOLUME_COMBO, false)) triggerParts.add("音量双键")
            if (prefs.getBoolean(KEY_TRIGGER_VOLUME_DOUBLE_TAP, false)) triggerParts.add("连点音量键")
            tvRowTriggerSummary.text = triggerParts.joinToString(" · ")

            tvRowUpdateVersion.text = "v${getCurrentAppVersionName()}"
        }

        // 先填充草稿值并渲染 UI
        if (!draftLabel.isNullOrEmpty()) {
            etFirstBookmarkLabel.setText(draftLabel)
        }
        etServerUrl.setText(draftUrl ?: DEFAULT_URL_TEMPLATE)
        etServerUrl.setSelection(etServerUrl.text.length)
        renderConsoleUiState()

        // 用于子弹窗与胶囊回调
        var renderUiAction: () -> Unit = {}
        renderUiAction = {
            if (!isFinishing && !isDestroyed && createdDialog.isShowing) {
                renderConsoleUiState()
            }
        }
        refreshConsoleUiCallback = renderUiAction

        // 绑定 2×2 磁贴一键切换
        tileKeepScreenOn.setOnClickListener {
            val next = !prefs.getBoolean(KEY_KEEP_SCREEN_ON, true)
            prefs.edit().putBoolean(KEY_KEEP_SCREEN_ON, next).apply()
            applyKeepScreenOn(next)
            renderConsoleUiState()
            val msgRes = if (next) R.string.screen_on_enabled else R.string.screen_on_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        tileKeepBgAlive.setOnClickListener {
            val next = !prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)
            prefs.edit().putBoolean(KEY_KEEP_BG_ALIVE, next).apply()
            applyKeepBackgroundAlive(next, askBatteryOptimization = next)
            renderConsoleUiState()
            val msgRes = if (next) R.string.bg_alive_enabled else R.string.bg_alive_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        tileBgReplyNotify.setOnClickListener {
            val next = !prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)
            prefs.edit().putBoolean(KEY_BG_REPLY_NOTIFY, next).apply()
            if (next) {
                ensureReplyNotificationChannels()
                if (needsPostNotificationPermission() && getReplyNotifyMode() != NOTIFY_MODE_VIBRATE_ONLY) {
                    requestNotificationPermissionIfNeeded()
                }
            } else {
                cancelBackgroundReplyNotification()
            }
            renderConsoleUiState()
            val msgRes = if (next) R.string.bg_reply_notify_enabled else R.string.bg_reply_notify_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        tileBackInPageNav.setOnClickListener {
            val next = !prefs.getBoolean(KEY_BACK_IN_PAGE_NAV, true)
            prefs.edit().putBoolean(KEY_BACK_IN_PAGE_NAV, next).apply()
            renderConsoleUiState()
            val msgRes = if (next) R.string.back_in_page_enabled else R.string.back_in_page_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        cardPerformanceMode.setOnClickListener {
            val next = !prefs.getBoolean(KEY_PERFORMANCE_MODE, false)
            val editor = prefs.edit().putBoolean(KEY_PERFORMANCE_MODE, next)
            var extraNote = ""
            if (next) {
                if (isPowerSaverEnabledCached) {
                    isPowerSaverEnabledCached = false
                    editor.putBoolean(KEY_POWER_SAVER_MODE, false)
                    KeepAliveService.setPowerSaver(false)
                    extraNote += " · 已退出省电"
                }
                if (canUsePip() && !prefs.getBoolean(KEY_PIP_USER_OPT_OUT, false)) {
                    editor.putBoolean(KEY_PIP_KEEP_ALIVE, true)
                    editor.putBoolean(KEY_PIP_AUTO_BY_PERF, true)
                    isPipKeepAliveEnabledCached = true
                    KeepAliveService.start(this, powerSaver = false)
                    extraNote += " · 已联动小窗保活"
                }
            } else if (prefs.getBoolean(KEY_PIP_AUTO_BY_PERF, false)) {
                editor.putBoolean(KEY_PIP_KEEP_ALIVE, false)
                editor.putBoolean(KEY_PIP_AUTO_BY_PERF, false)
                isPipKeepAliveEnabledCached = false
            }
            isPerfModeEnabledCached = next
            editor.apply()
            applyPowerModeState(injectWeb = true)
            updatePictureInPictureParams()
            renderConsoleUiState()
            if (next) {
                playModeBurst(getPerfEffectSpec(getCurrentConsolePalette()))
            }
            val baseMsg = getString(if (next) R.string.perf_mode_enabled else R.string.perf_mode_disabled)
            Toast.makeText(this, "$baseMsg$extraNote", Toast.LENGTH_SHORT).show()
        }
        cardPerformanceMode.setOnLongClickListener {
            playModeBurst(getPerfEffectSpec(getCurrentConsolePalette()))
            true
        }

        cardPowerSaverMode.setOnClickListener {
            val next = !prefs.getBoolean(KEY_POWER_SAVER_MODE, false)
            val editor = prefs.edit().putBoolean(KEY_POWER_SAVER_MODE, next)
            var extraNote = ""
            if (next && isPerfModeEnabledCached) {
                isPerfModeEnabledCached = false
                editor.putBoolean(KEY_PERFORMANCE_MODE, false)
                if (prefs.getBoolean(KEY_PIP_AUTO_BY_PERF, false)) {
                    editor.putBoolean(KEY_PIP_KEEP_ALIVE, false)
                    editor.putBoolean(KEY_PIP_AUTO_BY_PERF, false)
                    isPipKeepAliveEnabledCached = false
                }
                extraNote = " · 已退出性能模式"
            }
            isPowerSaverEnabledCached = next
            editor.apply()
            KeepAliveService.setPowerSaver(next)
            applyPowerModeState(injectWeb = true)
            updatePictureInPictureParams()
            renderConsoleUiState()
            if (next) {
                playModeBurst(getEcoEffectSpec(getCurrentConsolePalette()))
            }
            val baseMsg = getString(if (next) R.string.power_saver_enabled else R.string.power_saver_disabled)
            Toast.makeText(this, "$baseMsg$extraNote", Toast.LENGTH_SHORT).show()
        }
        cardPowerSaverMode.setOnLongClickListener {
            playModeBurst(getEcoEffectSpec(getCurrentConsolePalette()))
            true
        }

        layoutEyeCareHeader.setOnClickListener {
            val next = !isEyeCareEnabledCached
            isEyeCareEnabledCached = next
            prefs.edit().putBoolean(KEY_EYE_CARE_ENABLED, next).apply()
            updateAllEyeCareOverlays()
            renderConsoleUiState()
            val msgRes = if (next) R.string.eye_care_enabled else R.string.eye_care_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }
        btnEyeCareAdjust.setOnClickListener {
            showEyeCareAdjustDialog { renderConsoleUiState() }
        }
        layoutEyeCareHeader.setOnLongClickListener {
            showEyeCareAdjustDialog { renderConsoleUiState() }
            true
        }

        cardPipKeepAlive.setOnClickListener {
            if (!canUsePip()) {
                Toast.makeText(this, getString(R.string.pip_not_supported), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val next = !prefs.getBoolean(KEY_PIP_KEEP_ALIVE, false)
            prefs.edit()
                .putBoolean(KEY_PIP_KEEP_ALIVE, next)
                .putBoolean(KEY_PIP_USER_OPT_OUT, !next)
                .putBoolean(KEY_PIP_AUTO_BY_PERF, false)
                .apply()
            isPipKeepAliveEnabledCached = next
            if (next) {
                KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
            } else if (!prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)) {
                KeepAliveService.stop(this)
            }
            updatePictureInPictureParams()
            renderConsoleUiState()
            val msgRes = if (next) R.string.pip_keep_alive_enabled else R.string.pip_keep_alive_disabled
            Toast.makeText(this, getString(msgRes), Toast.LENGTH_SHORT).show()
        }

        // 绑定顶部地址 / 账户 / 4个入口行
        tvCurrentSiteUrl.setOnClickListener {
            val bookmarks = TavernBookmarkStore.loadBookmarks(prefs)
            val active = TavernBookmarkStore.getActiveBookmark(prefs, bookmarks)
            showAddOrEditBookmarkDialog(existing = active) {
                renderUiAction()
            }
        }
        btnOpenAccountManager.setOnClickListener {
            showAccountManagerDialog(onAccountsUpdated = {
                renderUiAction()
                refreshWebPasswordHelper()
            })
        }
        rowNotifySettings.setOnClickListener {
            showNotifySettingsDialog { renderUiAction() }
        }
        rowDisplaySettings.setOnClickListener {
            showDisplayAndBrowserDialog { renderUiAction() }
        }
        rowTriggerSettings.setOnClickListener {
            showTriggerSettingsDialog { renderUiAction() }
        }
        fun rebuildSettingsSheet() {
            val curDraftUrl = etServerUrl.text?.toString()
            val curDraftLabel = etFirstBookmarkLabel.text?.toString()
            val savedScrollY = scrollSettingsBody.scrollY
            settingsDialog = null
            createdDialog.dismiss()
            showSettingsDialog(
                isFirstLaunch = isFirstLaunch,
                draftUrl = curDraftUrl,
                draftLabel = curDraftLabel,
                initialScrollY = savedScrollY,
                fixedEasterEggIndex = currentEasterEggIdx,
                advanceRotation = false
            )
        }

        // 安全逃生门：即便极简外观隐藏了「外观风格」行，长按标题仍可打开切换外观
        tvConsoleTitle.setOnLongClickListener {
            showAppearancePickerDialog(
                onSelectSlot = { slot ->
                    ConsoleThemeStore.setActiveSlot(prefs, slot.id)
                    applyPresetStatesIfConfigured(ConsoleThemeStore.buildPaletteForSlot(this, slot, isEffectiveDarkMode()))
                    Toast.makeText(this, slot.name, Toast.LENGTH_SHORT).show()
                    rebuildSettingsSheet()
                },
                onNeedRebuild = { rebuildSettingsSheet() }
            )
            true
        }

        rowConsoleAppearance.setOnClickListener {
            showAppearancePickerDialog(
                onSelectSlot = { slot ->
                    ConsoleThemeStore.setActiveSlot(prefs, slot.id)
                    applyPresetStatesIfConfigured(ConsoleThemeStore.buildPaletteForSlot(this, slot, isEffectiveDarkMode()))
                    Toast.makeText(this, slot.name, Toast.LENGTH_SHORT).show()
                    rebuildSettingsSheet()
                },
                onNeedRebuild = { rebuildSettingsSheet() }
            )
        }
        rowModeFxToggle.setOnClickListener {
            val next = !isModeFxEnabledCached
            isModeFxEnabledCached = next
            prefs.edit().putBoolean(KEY_MODE_FX_ENABLED, next).apply()
            if (!next) {
                activeModeBurstView?.cancel()
                activeModeBurstView = null
            }
            updateGearModeVisual()
            renderConsoleUiState()
            Toast.makeText(this, if (next) "已开启模式特效" else "已关闭模式特效（仅保留配色）", Toast.LENGTH_SHORT).show()
        }
        rowModeFxToggle.setOnLongClickListener {
            val pal = getCurrentConsolePalette()
            val spec = if (isPowerSaverEnabledCached) getEcoEffectSpec(pal) else getPerfEffectSpec(pal)
            playModeBurst(spec, ignoreMasterSwitch = true)
            true
        }
        rowReduceMotionToggle.setOnClickListener {
            val next = !isReduceMotionCached
            isReduceMotionCached = next
            prefs.edit().putBoolean(KEY_REDUCE_MOTION, next).apply()
            if (next) {
                activeModeBurstView?.cancel()
                activeModeBurstView = null
            }
            updateGearModeVisual()
            renderConsoleUiState()
            Toast.makeText(
                this,
                if (next) "已关闭动态特效（仅保留静态配色与描边）" else "已恢复动态特效",
                Toast.LENGTH_SHORT
            ).show()
        }
        rowUpdateSettings.setOnClickListener {
            showUpdateSettingsDialog()
        }

        // 首次连接按钮逻辑
        fun submitFirstLaunchUrl() {
            val normalized = normalizeServerUrl(etServerUrl.text?.toString()?.trim().orEmpty())
            if (normalized.isEmpty()) {
                Toast.makeText(this, getString(R.string.url_empty_toast), Toast.LENGTH_SHORT).show()
                return
            }
            val labelInput = etFirstBookmarkLabel.text?.toString()?.trim().orEmpty()
            TavernBookmarkStore.ensureBookmarkForUrl(prefs, labelInput, normalized)
            createdDialog.dismiss()
            if (needsPostNotificationPermission() && !prefs.getBoolean(KEY_ASKED_NOTIF_PERM, false)) {
                prefs.edit().putBoolean(KEY_ASKED_NOTIF_PERM, true).apply()
                requestNotificationPermissionIfNeeded()
            }
            loadTavernUrl(normalized)
        }
        btnFirstLaunchConnect.setOnClickListener { submitFirstLaunchUrl() }
        etServerUrl.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                submitFirstLaunchUrl()
                true
            } else {
                false
            }
        }

        // 顶部刷新、深浅色切换、关闭按钮
        btnConsoleRefresh.setOnClickListener {
            createdDialog.dismiss()
            webView.reload()
        }
        btnConsoleClose.setOnClickListener {
            createdDialog.dismiss()
        }
        btnToggleTheme.setOnClickListener {
            val nextMode = if (isEffectiveDarkMode()) THEME_LIGHT else THEME_DARK
            prefs.edit().putInt(KEY_THEME_MODE, nextMode).apply()
            val toastRes = if (nextMode == THEME_DARK) {
                R.string.theme_switch_dark_toast
            } else {
                R.string.theme_switch_light_toast
            }
            Toast.makeText(this, getString(toastRes), Toast.LENGTH_SHORT).show()
            rebuildSettingsSheet()
        }
        btnToggleTheme.setOnLongClickListener {
            prefs.edit().putInt(KEY_THEME_MODE, THEME_FOLLOW_SYSTEM).apply()
            Toast.makeText(this, getString(R.string.theme_switch_system_toast), Toast.LENGTH_SHORT).show()
            rebuildSettingsSheet()
            true
        }

        createdDialog.setOnShowListener {
            createdDialog.window?.let { win ->
                win.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                win.decorView.setPadding(0, 0, 0, 0)
                win.setGravity(Gravity.BOTTOM)
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                attachEyeCareOverlay(win)
            }
            layoutSettingsRoot.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val targetH = v.height
                val lp = viewConsoleAmbientFx.layoutParams
                if (targetH > 0 && lp.height != targetH) {
                    lp.height = targetH
                    viewConsoleAmbientFx.layoutParams = lp
                }
            }
            layoutSettingsRoot.post {
                val targetH = layoutSettingsRoot.height
                val lp = viewConsoleAmbientFx.layoutParams
                if (targetH > 0 && lp.height != targetH) {
                    lp.height = targetH
                    viewConsoleAmbientFx.layoutParams = lp
                }
            }

            fun updateSheetScrollHeight(imeBottomPx: Int = 0) {
                val contentHeight = scrollSettingsBody.getChildAt(0)?.height ?: 0
                val screenH = resources.displayMetrics.heightPixels
                val rootH = rootContainer.height.takeIf { it > 0 } ?: screenH
                val availWindowH = (minOf(screenH, rootH) - imeBottomPx).coerceAtLeast(dp(200))
                val maxBodyHeight = minOf((screenH * 0.72f).toInt(), (availWindowH - dp(88)).coerceAtLeast(dp(120)))
                val targetHeight = if (contentHeight > 0) minOf(contentHeight, maxBodyHeight) else maxBodyHeight
                if (targetHeight > 0) {
                    val lp = scrollSettingsBody.layoutParams
                    if (lp.height != targetHeight) {
                        lp.height = targetHeight
                        scrollSettingsBody.layoutParams = lp
                    }
                }
            }

            scrollSettingsBody.post { updateSheetScrollHeight() }
            ViewCompat.setOnApplyWindowInsetsListener(dialogView) { v, insets ->
                val imeBottom = if (insets.isVisible(WindowInsetsCompat.Type.ime())) {
                    insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                } else {
                    0
                }
                val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                val desiredBottomPad = dp(16) + navBottom
                if (layoutSettingsRoot.paddingBottom != desiredBottomPad) {
                    layoutSettingsRoot.setPadding(
                        layoutSettingsRoot.paddingLeft,
                        layoutSettingsRoot.paddingTop,
                        layoutSettingsRoot.paddingRight,
                        desiredBottomPad
                    )
                }
                v.post { updateSheetScrollHeight(imeBottom) }
                ViewCompat.onApplyWindowInsets(v, insets)
            }

            if (layoutFirstLaunchBox.visibility != View.VISIBLE) {
                etServerUrl.clearFocus()
                layoutSettingsRoot.requestFocus()
            }
            if (initialScrollY > 0) {
                scrollSettingsBody.post { scrollSettingsBody.scrollTo(0, initialScrollY) }
            }
        }
        createdDialog.setOnKeyListener { _, _, keyEvent ->
            keyEvent?.let { handleVolumeComboKeyEvent(it) } ?: false
        }
        createdDialog.setOnDismissListener {
            easterRotateRunnable?.let { mainHandler.removeCallbacks(it) }
            easterRotateRunnable = null
            viewConsoleAmbientFx.stop()
            viewConsoleGauge.stop()
            if (activeConsoleAmbientFx === viewConsoleAmbientFx) activeConsoleAmbientFx = null
            if (activeConsoleGauge === viewConsoleGauge) activeConsoleGauge = null
            if (settingsDialog === createdDialog) {
                activeModeBurstView?.cancel()
                activeModeBurstView = null
                settingsDialog = null
                refreshConsoleUiCallback = null
            }
            hideSystemBars()
        }

        settingsDialog = createdDialog
        createdDialog.show()
    }

    /**
     * 安全刷新控制台视图（若控制台正在显示，先由外层回调同步）
     */
    private fun showNotifySettingsDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(6))
        }

        val tvOsNotifyStatus = TextView(themedCtx).apply {
            textSize = 12f
            setPadding(0, 0, 0, dp(4))
        }
        val btnOpenOsNotify = Button(themedCtx).apply {
            text = "打开系统通知设置"
            textSize = 12.5f
            isAllCaps = false
            visibility = View.GONE
            setOnClickListener {
                suppressNextAutoPipBriefly()
                try {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                        }
                    } else {
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", packageName, null)
                        }
                    }
                    startActivity(intent)
                } catch (_: Exception) {
                    runCatching {
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", packageName, null)
                        })
                    }
                }
            }
        }
        fun refreshOsNotifyStatus() {
            val enabled = prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)
            val mode = getReplyNotifyMode()
            val vib = isReplyVibrateEnabled()
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val osEnabled = nm?.areNotificationsEnabled() ?: true
            val hasRuntimePerm = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            val channelBlocked = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mode != NOTIFY_MODE_VIBRATE_ONLY) {
                ensureReplyNotificationChannels()
                val ch = nm?.getNotificationChannel(resolveChannelIdForMode(mode, vib))
                ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE
            } else {
                false
            }
            when {
                !enabled -> {
                    tvOsNotifyStatus.text = "后台回复提醒当前已关闭"
                    tvOsNotifyStatus.setTextColor(Color.parseColor("#6B7280"))
                    btnOpenOsNotify.visibility = View.GONE
                }
                mode == NOTIFY_MODE_VIBRATE_ONLY -> {
                    tvOsNotifyStatus.text = "当前为仅震动提示（不依赖系统通知权限）"
                    tvOsNotifyStatus.setTextColor(Color.parseColor("#16A34A"))
                    btnOpenOsNotify.visibility = View.GONE
                }
                !osEnabled || !hasRuntimePerm -> {
                    tvOsNotifyStatus.text = "⚠ 系统通知权限未开启，后台回复将无法弹出通知"
                    tvOsNotifyStatus.setTextColor(Color.parseColor("#DC2626"))
                    btnOpenOsNotify.visibility = View.VISIBLE
                }
                channelBlocked -> {
                    tvOsNotifyStatus.text = "⚠ 当前提醒渠道已被系统关闭，请重新开启"
                    tvOsNotifyStatus.setTextColor(Color.parseColor("#DC2626"))
                    btnOpenOsNotify.visibility = View.VISIBLE
                }
                else -> {
                    tvOsNotifyStatus.text = "✓ 系统通知权限正常"
                    tvOsNotifyStatus.setTextColor(Color.parseColor("#16A34A"))
                    btnOpenOsNotify.visibility = View.GONE
                }
            }
        }

        val switchEnable = SwitchCompat(themedCtx).apply {
            text = getString(R.string.bg_reply_notify)
            isChecked = prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)
            textSize = 14f
        }
        val tvModeLabel = TextView(themedCtx).apply {
            text = "\n提醒方式："
            textSize = 13f
            setPadding(0, 0, 0, dp(4))
        }
        val modeLabels = listOf(
            "横幅弹窗 + 提示音",
            "仅横幅弹窗 (静音)",
            "仅通知栏静默图标",
            "仅震动提示 (不弹通知)"
        )
        val radioGroup = RadioGroup(themedCtx).apply {
            orientation = RadioGroup.VERTICAL
        }
        val modeButtons = modeLabels.mapIndexed { idx, label ->
            RadioButton(themedCtx).apply {
                id = View.generateViewId()
                text = label
                textSize = 13.5f
                tag = idx
                setPadding(dp(4), dp(6), dp(4), dp(6))
            }.also { radioGroup.addView(it) }
        }
        val curMode = getReplyNotifyMode()
        radioGroup.check(modeButtons.getOrElse(curMode) { modeButtons[0] }.id)

        val switchVibrate = SwitchCompat(themedCtx).apply {
            text = getString(R.string.bg_reply_vibrate)
            textSize = 13.5f
            setPadding(0, dp(10), 0, 0)
        }
        var updatingVibrate = false
        fun syncVibrateState(mode: Int) {
            updatingVibrate = true
            if (mode == NOTIFY_MODE_VIBRATE_ONLY) {
                switchVibrate.isChecked = true
                switchVibrate.isEnabled = false
            } else {
                switchVibrate.isEnabled = true
                switchVibrate.isChecked = isReplyVibrateEnabled()
            }
            updatingVibrate = false
        }
        syncVibrateState(curMode)

        switchEnable.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_BG_REPLY_NOTIFY, isChecked).apply()
            if (isChecked) {
                ensureReplyNotificationChannels()
                if (needsPostNotificationPermission() && getReplyNotifyMode() != NOTIFY_MODE_VIBRATE_ONLY) {
                    requestNotificationPermissionIfNeeded()
                }
            } else {
                cancelBackgroundReplyNotification()
            }
            refreshOsNotifyStatus()
            onChanged()
        }

        radioGroup.setOnCheckedChangeListener { group, checkedId ->
            val rb = group.findViewById<RadioButton>(checkedId) ?: return@setOnCheckedChangeListener
            val pos = (rb.tag as? Int) ?: return@setOnCheckedChangeListener
            if (pos == getReplyNotifyMode()) return@setOnCheckedChangeListener
            prefs.edit().putInt(KEY_BG_REPLY_NOTIFY_MODE, pos).apply()
            if (pos == NOTIFY_MODE_VIBRATE_ONLY) {
                prefs.edit().putBoolean(KEY_BG_REPLY_VIBRATE, true).apply()
            }
            syncVibrateState(pos)
            ensureReplyNotificationChannels()
            if (switchEnable.isChecked && pos != NOTIFY_MODE_VIBRATE_ONLY) {
                requestNotificationPermissionIfNeeded()
            }
            if (pos == NOTIFY_MODE_VIBRATE_ONLY) {
                triggerReplyVibration(isPreview = true)
            }
            refreshOsNotifyStatus()
            onChanged()
        }

        switchVibrate.setOnCheckedChangeListener { _, isChecked ->
            if (updatingVibrate) return@setOnCheckedChangeListener
            if (getReplyNotifyMode() == NOTIFY_MODE_VIBRATE_ONLY && !isChecked) {
                updatingVibrate = true
                switchVibrate.isChecked = true
                updatingVibrate = false
                return@setOnCheckedChangeListener
            }
            prefs.edit().putBoolean(KEY_BG_REPLY_VIBRATE, isChecked).apply()
            ensureReplyNotificationChannels()
            if (isChecked) {
                triggerReplyVibration(isPreview = true)
            }
            refreshOsNotifyStatus()
            onChanged()
        }

        refreshOsNotifyStatus()
        container.addView(tvOsNotifyStatus)
        container.addView(btnOpenOsNotify)
        container.addView(switchEnable)
        container.addView(tvModeLabel)
        container.addView(radioGroup)
        container.addView(switchVibrate)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("提醒方式与震动设置")
            .setView(ScrollView(themedCtx).apply { addView(container) })
            .setPositiveButton("完成", null)
            .create()
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showEyeCareAdjustDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val palette = getCurrentConsolePalette()
        val eyeCfg = palette.eyeCareConfig ?: ConsoleEyeCareConfig.defaults()
        val themedCtx = getThemedDialogContext()
        val density = resources.displayMetrics.density

        val root = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(10))
        }

        val switchOn = SwitchCompat(themedCtx).apply {
            text = "开启护眼滤镜"
            isChecked = isEyeCareEnabledCached
            textSize = 14f
        }
        root.addView(switchOn)

        val chipRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(6))
        }
        val customRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))
            visibility = if (eyeCareToneCached == ModeFxConstants.EYE_TONE_CUSTOM) View.VISIBLE else View.GONE
        }
        val curCustomCol = eyeCareCustomColorOverride ?: eyeCfg.custom.color
        val etCustomHex = EditText(themedCtx).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            hint = "#F5D9AE"
            setText(ConsoleThemePalette.formatHexColor(curCustomCol))
            isSingleLine = true
            textSize = 13f
        }
        val btnApplyHex = Button(themedCtx).apply {
            text = "应用"
            textSize = 12f
        }
        customRow.addView(TextView(themedCtx).apply {
            text = "自定义色："
            textSize = 12.5f
        })
        customRow.addView(etCustomHex)
        customRow.addView(btnApplyHex)

        val toneIds = listOf(
            ModeFxConstants.EYE_TONE_AMBER,
            ModeFxConstants.EYE_TONE_PAPER,
            ModeFxConstants.EYE_TONE_SAGE,
            ModeFxConstants.EYE_TONE_NIGHT,
            ModeFxConstants.EYE_TONE_CUSTOM
        )
        val chips = mutableListOf<TextView>()
        fun refreshChipStyles() {
            toneIds.forEachIndexed { idx, tid ->
                val chip = chips[idx]
                val spec = eyeCfg.specForTone(tid)
                val selected = tid == eyeCareToneCached
                val swatch = if (tid == ModeFxConstants.EYE_TONE_CUSTOM && eyeCareCustomColorOverride != null) {
                    eyeCareCustomColorOverride!!
                } else spec.color
                chip.background = GradientDrawable().apply {
                    cornerRadius = dpF(10)
                    setColor(if (selected) ModeFxConstants.withAlphaInt(swatch, 110) else palette.surfacePill)
                    setStroke(dp(1).coerceAtLeast(2), if (selected) swatch else palette.borderSubtle)
                }
                chip.setTextColor(if (selected) palette.textPrimary else palette.textSecondary)
                chip.setTypeface(chip.typeface, if (selected) Typeface.BOLD else Typeface.NORMAL)
            }
            customRow.visibility = if (eyeCareToneCached == ModeFxConstants.EYE_TONE_CUSTOM) View.VISIBLE else View.GONE
        }

        toneIds.forEachIndexed { idx, tid ->
            val spec = eyeCfg.specForTone(tid)
            val chip = TextView(themedCtx).apply {
                text = spec.label
                gravity = Gravity.CENTER
                textSize = 11.5f
                maxLines = 1
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                    if (idx < toneIds.lastIndex) marginEnd = dp(5)
                }
                setOnClickListener {
                    eyeCareToneCached = tid
                    prefs.edit().putInt(KEY_EYE_CARE_TONE, tid).apply()
                    if (!isEyeCareEnabledCached) {
                        isEyeCareEnabledCached = true
                        switchOn.isChecked = true
                        prefs.edit().putBoolean(KEY_EYE_CARE_ENABLED, true).apply()
                    }
                    refreshChipStyles()
                    updateAllEyeCareOverlays()
                    onChanged()
                }
            }
            chips.add(chip)
            chipRow.addView(chip)
        }
        root.addView(chipRow)
        root.addView(customRow)

        val seekRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        val tvPct = TextView(themedCtx).apply {
            text = "${eyeCareIntensityCached}%"
            textSize = 12f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.END
            layoutParams = LinearLayout.LayoutParams(dp(42), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        val seekBar = SeekBar(themedCtx).apply {
            max = 100
            progress = eyeCareIntensityCached
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        seekRow.addView(TextView(themedCtx).apply { text = "强度"; textSize = 12.5f })
        seekRow.addView(seekBar)
        seekRow.addView(tvPct)
        root.addView(seekRow)

        val tipText = TextView(themedCtx).apply {
            text = "提示：本面板无遮罩变暗，拖动时显示即为真实滤镜色。"
            textSize = 11f
            setTextColor(palette.textSecondary)
            setPadding(0, dp(6), 0, 0)
        }
        root.addView(tipText)

        switchOn.setOnCheckedChangeListener { _, checked ->
            isEyeCareEnabledCached = checked
            prefs.edit().putBoolean(KEY_EYE_CARE_ENABLED, checked).apply()
            updateAllEyeCareOverlays()
            onChanged()
        }
        btnApplyHex.setOnClickListener {
            val parsed = ConsoleThemePalette.parseHexColor(etCustomHex.text?.toString())
            if (parsed == null) {
                Toast.makeText(this, "请输入合法色值（如 #F5D9AE）", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            eyeCareCustomColorOverride = parsed
            eyeCareToneCached = ModeFxConstants.EYE_TONE_CUSTOM
            prefs.edit()
                .putInt(KEY_EYE_CARE_CUSTOM_COLOR, parsed)
                .putInt(KEY_EYE_CARE_TONE, ModeFxConstants.EYE_TONE_CUSTOM)
                .apply()
            if (!isEyeCareEnabledCached) {
                isEyeCareEnabledCached = true
                switchOn.isChecked = true
                prefs.edit().putBoolean(KEY_EYE_CARE_ENABLED, true).apply()
            }
            refreshChipStyles()
            updateAllEyeCareOverlays()
            onChanged()
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                val pct = progress.coerceIn(0, 100)
                eyeCareIntensityCached = pct
                tvPct.text = "${pct}%"
                updateAllEyeCareOverlays()
                onChanged()
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                prefs.edit().putInt(KEY_EYE_CARE_INTENSITY, eyeCareIntensityCached).apply()
            }
        })
        refreshChipStyles()

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("护眼滤镜调节")
            .setView(root)
            .setPositiveButton("完成", null)
            .create()
        dlg.setOnShowListener {
            // 取消弹窗暗背景遮罩，方便实时看清真实护眼色温
            dlg.window?.setDimAmount(0f)
            styleDialogButtonsToPreventMisalignment(dlg)
        }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showDisplayAndBrowserDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(6))
        }

        val switchCutout = SwitchCompat(themedCtx).apply {
            text = getString(R.string.avoid_cutout)
            isChecked = prefs.getBoolean(KEY_AVOID_CUTOUT, true)
            textSize = 14f
        }
        switchCutout.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_AVOID_CUTOUT, isChecked).apply()
            ViewCompat.requestApplyInsets(rootContainer)
            onChanged()
        }

        val switchExtBrowser = SwitchCompat(themedCtx).apply {
            text = getString(R.string.open_external_in_browser)
            isChecked = prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        switchExtBrowser.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_OPEN_EXTERNAL_BROWSER, isChecked).apply()
            onChanged()
        }

        val curShowBat = prefs.getBoolean(KEY_SHOW_BATTERY, true)
        val curBatSp = prefs.getInt(KEY_BATTERY_SIZE_SP, BATTERY_DEFAULT_SIZE_SP)
            .coerceIn(BATTERY_MIN_SIZE_SP, BATTERY_MAX_SIZE_SP)
        val switchBat = SwitchCompat(themedCtx).apply {
            text = getString(R.string.show_battery_indicator)
            isChecked = curShowBat
            textSize = 14f
            setPadding(0, dp(10), 0, 0)
        }
        val tvBatSize = TextView(themedCtx).apply {
            text = "电量字号：${curBatSp}sp"
            textSize = 12.5f
        }
        val seekBat = SeekBar(themedCtx).apply {
            max = BATTERY_MAX_SIZE_SP - BATTERY_MIN_SIZE_SP
            progress = curBatSp - BATTERY_MIN_SIZE_SP
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        }
        val rowBatSize = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = if (curShowBat) View.VISIBLE else View.GONE
            setPadding(0, dp(4), 0, 0)
            addView(tvBatSize)
            addView(seekBat)
        }
        switchBat.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_BATTERY, isChecked).apply()
            rowBatSize.visibility = if (isChecked) View.VISIBLE else View.GONE
            applyBatteryVisibility(isChecked)
            onChanged()
        }
        seekBat.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sp = BATTERY_MIN_SIZE_SP + progress
                tvBatSize.text = "电量字号：${sp}sp"
                if (fromUser) {
                    prefs.edit().putInt(KEY_BATTERY_SIZE_SP, sp).apply()
                    applyBatteryTextSize(sp)
                    onChanged()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        val curShowTime = prefs.getBoolean(KEY_SHOW_TIME, true)
        val curTimeSp = prefs.getInt(KEY_TIME_SIZE_SP, TIME_DEFAULT_SIZE_SP)
            .coerceIn(TIME_MIN_SIZE_SP, TIME_MAX_SIZE_SP)
        val switchTime = SwitchCompat(themedCtx).apply {
            text = getString(R.string.show_time_indicator)
            isChecked = curShowTime
            textSize = 14f
            setPadding(0, dp(10), 0, 0)
        }
        val tvTimeSize = TextView(themedCtx).apply {
            text = "时间字号：${curTimeSp}sp"
            textSize = 12.5f
        }
        val seekTime = SeekBar(themedCtx).apply {
            max = TIME_MAX_SIZE_SP - TIME_MIN_SIZE_SP
            progress = curTimeSp - TIME_MIN_SIZE_SP
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(8)
            }
        }
        val rowTimeSize = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            visibility = if (curShowTime) View.VISIBLE else View.GONE
            setPadding(0, dp(4), 0, 0)
            addView(tvTimeSize)
            addView(seekTime)
        }
        val switch12h = SwitchCompat(themedCtx).apply {
            text = getString(R.string.time_12h_format)
            isChecked = prefs.getBoolean(KEY_TIME_12H_FORMAT, false)
            textSize = 13.5f
            setPadding(0, dp(8), 0, 0)
        }
        switchTime.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_SHOW_TIME, isChecked).apply()
            rowTimeSize.visibility = if (isChecked) View.VISIBLE else View.GONE
            applyTimeVisibility(isChecked)
            onChanged()
        }
        seekTime.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val sp = TIME_MIN_SIZE_SP + progress
                tvTimeSize.text = "时间字号：${sp}sp"
                if (fromUser) {
                    prefs.edit().putInt(KEY_TIME_SIZE_SP, sp).apply()
                    applyTimeTextSize(sp)
                    onChanged()
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        switch12h.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_TIME_12H_FORMAT, isChecked).apply()
            updateFloatingTimeText()
            onChanged()
        }

        container.addView(switchCutout)
        container.addView(switchExtBrowser)
        container.addView(switchBat)
        container.addView(rowBatSize)
        container.addView(switchTime)
        container.addView(rowTimeSize)
        container.addView(switch12h)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("浮标显示与浏览行为")
            .setView(ScrollView(themedCtx).apply { addView(container) })
            .setPositiveButton("完成", null)
            .create()
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showTriggerSettingsDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        ensureAtLeastOneTriggerEnabled()
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(6))
        }

        val swBtn = SwitchCompat(themedCtx).apply {
            text = getString(R.string.show_floating_btn)
            isChecked = prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)
            textSize = 14f
        }
        val swShake = SwitchCompat(themedCtx).apply {
            text = getString(R.string.trigger_shake)
            isChecked = prefs.getBoolean(KEY_TRIGGER_SHAKE, true)
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val tvShakeSens = TextView(themedCtx).apply {
            text = "${getString(R.string.shake_sensitivity_label)}："
            textSize = 12.5f
        }
        val rgShakeSens = RadioGroup(themedCtx).apply {
            orientation = RadioGroup.HORIZONTAL
        }
        val sensOptions = listOf(
            SHAKE_SENS_HIGH to "高",
            SHAKE_SENS_MEDIUM to "中",
            SHAKE_SENS_LOW to "低"
        )
        val sensButtons = sensOptions.map { (level, label) ->
            RadioButton(themedCtx).apply {
                id = View.generateViewId()
                text = label
                textSize = 13f
                tag = level
                setPadding(dp(2), dp(2), dp(12), dp(2))
            }.also { rgShakeSens.addView(it) }
        }
        val curShakeSens = getShakeSensitivityLevel()
        rgShakeSens.check(sensButtons.firstOrNull { (it.tag as? Int) == curShakeSens }?.id ?: sensButtons[1].id)
        val rowShakeSens = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(2), 0, dp(4))
            addView(tvShakeSens)
            addView(rgShakeSens)
        }
        fun syncShakeSensEnabled(enabled: Boolean) {
            rowShakeSens.alpha = if (enabled) 1f else 0.45f
            sensButtons.forEach { it.isEnabled = enabled }
        }
        syncShakeSensEnabled(swShake.isChecked)

        val swTriple = SwitchCompat(themedCtx).apply {
            text = getString(R.string.trigger_triple_tap)
            isChecked = prefs.getBoolean(KEY_TRIGGER_TRIPLE_TAP, false)
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val swVolumeCombo = SwitchCompat(themedCtx).apply {
            text = getString(R.string.trigger_volume_combo)
            isChecked = prefs.getBoolean(KEY_TRIGGER_VOLUME_COMBO, false)
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }
        val tvVolumeComboHint = TextView(themedCtx).apply {
            text = "可先按住一端再按另一端触发（部分系统会拦截纯同时按）"
            textSize = 11.5f
            alpha = 0.7f
            setPadding(dp(4), dp(2), dp(4), dp(2))
        }
        val swVolumeDoubleTap = SwitchCompat(themedCtx).apply {
            text = getString(R.string.trigger_volume_double_tap)
            isChecked = prefs.getBoolean(KEY_TRIGGER_VOLUME_DOUBLE_TAP, false)
            textSize = 14f
            setPadding(0, dp(8), 0, 0)
        }

        var reverting = false
        fun rejectIfNoneLeft(sv: SwitchCompat, checked: Boolean): Boolean {
            if (checked) return false
            val anyOther = (sv !== swBtn && swBtn.isChecked) ||
                (sv !== swShake && swShake.isChecked) ||
                (sv !== swTriple && swTriple.isChecked) ||
                (sv !== swVolumeCombo && swVolumeCombo.isChecked) ||
                (sv !== swVolumeDoubleTap && swVolumeDoubleTap.isChecked)
            if (!anyOther) {
                reverting = true
                sv.isChecked = true
                reverting = false
                Toast.makeText(this, getString(R.string.trigger_min_one_toast), Toast.LENGTH_SHORT).show()
                return true
            }
            return false
        }

        swBtn.setOnCheckedChangeListener { _, isChecked ->
            if (reverting || rejectIfNoneLeft(swBtn, isChecked)) return@setOnCheckedChangeListener
            prefs.edit().putBoolean(KEY_SHOW_FLOATING_BTN, isChecked).apply()
            applyFloatingButtonVisibility(isChecked)
            onChanged()
        }
        swShake.setOnCheckedChangeListener { _, isChecked ->
            if (reverting || rejectIfNoneLeft(swShake, isChecked)) return@setOnCheckedChangeListener
            isShakeEnabledCached = isChecked
            prefs.edit().putBoolean(KEY_TRIGGER_SHAKE, isChecked).apply()
            syncShakeSensEnabled(isChecked)
            updateShakeSensorRegistration()
            onChanged()
        }
        rgShakeSens.setOnCheckedChangeListener { group, checkedId ->
            val rb = group.findViewById<RadioButton>(checkedId) ?: return@setOnCheckedChangeListener
            val level = (rb.tag as? Int) ?: return@setOnCheckedChangeListener
            prefs.edit().putInt(KEY_SHAKE_SENSITIVITY, level).apply()
            val shakeG = resolveShakeThresholdG(level)
            shakeThresholdSqCached = shakeG * shakeG
            onChanged()
        }
        swTriple.setOnCheckedChangeListener { _, isChecked ->
            if (reverting || rejectIfNoneLeft(swTriple, isChecked)) return@setOnCheckedChangeListener
            isTripleTapEnabledCached = isChecked
            prefs.edit().putBoolean(KEY_TRIGGER_TRIPLE_TAP, isChecked).apply()
            onChanged()
        }
        swVolumeCombo.setOnCheckedChangeListener { _, isChecked ->
            if (reverting || rejectIfNoneLeft(swVolumeCombo, isChecked)) return@setOnCheckedChangeListener
            isVolumeComboEnabledCached = isChecked
            if (!isChecked) {
                isVolUpDown = false
                isVolDownDown = false
                volUpDownEventTime = 0L
                volDownDownEventTime = 0L
                volComboTriggered = false
            }
            prefs.edit().putBoolean(KEY_TRIGGER_VOLUME_COMBO, isChecked).apply()
            Toast.makeText(
                this,
                getString(if (isChecked) R.string.volume_combo_enabled else R.string.volume_combo_disabled),
                Toast.LENGTH_SHORT
            ).show()
            onChanged()
        }
        swVolumeDoubleTap.setOnCheckedChangeListener { _, isChecked ->
            if (reverting || rejectIfNoneLeft(swVolumeDoubleTap, isChecked)) return@setOnCheckedChangeListener
            isVolumeDoubleTapEnabledCached = isChecked
            if (!isChecked) {
                lastSingleVolKeyCode = 0
                lastSingleVolKeyTime = 0L
                volDoubleTapSwallowCode = 0
            }
            prefs.edit().putBoolean(KEY_TRIGGER_VOLUME_DOUBLE_TAP, isChecked).apply()
            Toast.makeText(
                this,
                getString(if (isChecked) R.string.volume_double_tap_enabled else R.string.volume_double_tap_disabled),
                Toast.LENGTH_SHORT
            ).show()
            onChanged()
        }

        container.addView(swBtn)
        container.addView(swShake)
        container.addView(rowShakeSens)
        container.addView(swTriple)
        container.addView(swVolumeCombo)
        container.addView(tvVolumeComboHint)
        container.addView(swVolumeDoubleTap)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("呼出方式设置（至少保留一项）")
            .setView(ScrollView(themedCtx).apply { addView(container) })
            .setPositiveButton("完成", null)
            .create()
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showUpdateSettingsDialog() {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(6))
        }
        val tvVer = TextView(themedCtx).apply {
            text = "当前版本：v${getCurrentAppVersionName()}"
            textSize = 14f
            setPadding(0, 0, 0, dp(8))
        }
        val swAuto = SwitchCompat(themedCtx).apply {
            text = getString(R.string.auto_check_update)
            isChecked = prefs.getBoolean(KEY_AUTO_CHECK_UPDATE, true)
            textSize = 14f
        }
        swAuto.setOnCheckedChangeListener { _, isChecked ->
            prefs.edit().putBoolean(KEY_AUTO_CHECK_UPDATE, isChecked).apply()
        }
        container.addView(tvVer)
        container.addView(swAuto)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("版本与更新")
            .setView(container)
            .setPositiveButton(R.string.btn_check_update) { _, _ ->
                checkForUpdates(isManual = true)
            }
            .setNeutralButton(R.string.btn_open_repo) { _, _ ->
                settingsDialog?.dismiss()
                openExternalOrOverlayUrl(GITHUB_REPO_URL)
            }
            .setNegativeButton("关闭", null)
            .create()
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showBookmarkManagerDialog(onBookmarksChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeBookmarkManagerDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val bookmarks = TavernBookmarkStore.loadBookmarks(prefs)
        val activeId = TavernBookmarkStore.getActiveBookmark(prefs, bookmarks)?.id

        val root = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(8))
        }

        val tvHint = TextView(themedCtx).apply {
            text = if (bookmarks.isEmpty()) {
                "当前还没有保存的酒馆地址。\n点击下方「+ 新增地址」即可添加自定义站点标签。"
            } else {
                "点击站点名称立即切换连接；也可编辑标签、地址或删除（共 ${bookmarks.size} 个）："
            }
            textSize = 13f
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(tvHint)

        var managerDialog: AlertDialog? = null
        var reopeningInternally = false

        for (bm in bookmarks) {
            val isCurrent = bm.id == activeId
            val row = LinearLayout(themedCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                isBaselineAligned = false
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(8), dp(4), dp(8))
            }
            val tvInfo = TextView(themedCtx).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                val titlePrefix = if (isCurrent) "● " else "   "
                val accNote = if (bm.accountUser.isNotBlank()) " · 账户:${bm.accountUser}" else ""
                text = "$titlePrefix${TavernBookmarkStore.displayLabel(bm)}\n    ${bm.url}$accNote"
                textSize = 13.5f
                setOnClickListener {
                    managerDialog?.dismiss()
                    onBookmarksChanged()
                    activateBookmarkAndLoad(bm, closeConsole = true)
                }
            }
            val btnEdit = Button(themedCtx).apply {
                text = "编辑"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    reopeningInternally = true
                    managerDialog?.dismiss()
                    showAddOrEditBookmarkDialog(existing = bm) {
                        onBookmarksChanged()
                        showBookmarkManagerDialog(onBookmarksChanged)
                    }
                }
            }
            val btnDel = Button(themedCtx).apply {
                text = "删除"
                textSize = 12f
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(10), dp(4), dp(10), dp(4))
                setOnClickListener {
                    val nextActive = TavernBookmarkStore.deleteBookmark(prefs, bm.id)
                    if (nextActive == null) {
                        prefs.edit().remove(KEY_SERVER_URL).apply()
                    }
                    Toast.makeText(
                        this@MainActivity,
                        "已删除：${TavernBookmarkStore.displayLabel(bm)}",
                        Toast.LENGTH_SHORT
                    ).show()
                    reopeningInternally = true
                    managerDialog?.dismiss()
                    onBookmarksChanged()
                    showBookmarkManagerDialog(onBookmarksChanged)
                }
            }
            row.addView(tvInfo)
            row.addView(btnEdit)
            row.addView(btnDel)
            root.addView(row)
        }

        val createdDialog = newThemedAlertDialogBuilder()
            .setTitle("自定义酒馆书签")
            .setView(ScrollView(themedCtx).apply { addView(root) })
            .setPositiveButton("+ 新增地址") { _, _ ->
                reopeningInternally = true
                showAddOrEditBookmarkDialog(existing = null) {
                    onBookmarksChanged()
                    showBookmarkManagerDialog(onBookmarksChanged)
                }
            }
            .setNegativeButton("完成", null)
            .create()
        managerDialog = createdDialog

        createdDialog.setOnShowListener { styleDialogButtonsToPreventMisalignment(createdDialog) }
        createdDialog.setOnDismissListener {
            if (activeBookmarkManagerDialog === createdDialog) {
                activeBookmarkManagerDialog = null
            }
            if (!reopeningInternally && !isActivityDestroying && !isFinishing && !isDestroyed) {
                onBookmarksChanged()
            }
        }
        activeBookmarkManagerDialog = createdDialog
        createdDialog.show()
    }

    private fun showAddOrEditBookmarkDialog(
        existing: TavernBookmark?,
        onSaved: () -> Unit
    ) {
        if (isFinishing || isDestroyed) return
        activeAddEditBookmarkDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(14), dp(20), dp(4))
        }

        val etLabel = EditText(themedCtx).apply {
            hint = "自定义标签（可留空，如：主用 / 节点1）"
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
            setText(existing?.label.orEmpty())
        }
        val etUrl = EditText(themedCtx).apply {
            hint = getString(R.string.url_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
            setText(existing?.url.orEmpty())
        }

        val accounts = loadSavedAccounts()
        val accSpinner = AppCompatSpinner(themedCtx)
        val accountOptions = mutableListOf("不单独绑定（使用默认账户）")
        accounts.forEach { accountOptions.add("绑定账户：${it.username}") }
        accSpinner.adapter = ArrayAdapter(
            themedCtx,
            android.R.layout.simple_spinner_dropdown_item,
            accountOptions
        )
        val initialAccIdx = if (existing != null && existing.accountUser.isNotBlank()) {
            val found = accounts.indexOfFirst { it.username.equals(existing.accountUser, ignoreCase = true) }
            if (found >= 0) found + 1 else 0
        } else {
            0
        }
        accSpinner.setSelection(initialAccIdx)

        val cbConnectNow = CheckBox(themedCtx).apply {
            text = "保存后立即切换到此地址连接"
            isChecked = existing == null
            textSize = 13.5f
            setPadding(0, dp(8), 0, 0)
        }

        container.addView(etLabel)
        container.addView(etUrl)
        if (accounts.isNotEmpty()) {
            val tvAccLabel = TextView(themedCtx).apply {
                text = "\n关联账户（可选）："
                textSize = 12.5f
                setPadding(0, 0, 0, dp(4))
            }
            container.addView(tvAccLabel)
            container.addView(accSpinner)
        }
        container.addView(cbConnectNow)

        val builder = newThemedAlertDialogBuilder()
            .setTitle(if (existing == null) "新增酒馆书签" else "编辑酒馆书签")
            .setView(container)
            .setPositiveButton("保存", null)
            .setNegativeButton("取消", null)
        if (existing != null) {
            builder.setNeutralButton("删除") { _, _ ->
                val nextActive = TavernBookmarkStore.deleteBookmark(prefs, existing.id)
                if (nextActive == null) {
                    prefs.edit().remove(KEY_SERVER_URL).apply()
                }
                Toast.makeText(this, "已删除书签", Toast.LENGTH_SHORT).show()
                onSaved()
            }
        }

        val addEditDialog = builder.create()
        addEditDialog.setOnShowListener {
            styleDialogButtonsToPreventMisalignment(addEditDialog)
            addEditDialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
                val normalized = normalizeServerUrl(etUrl.text?.toString()?.trim().orEmpty())
                if (normalized.isEmpty()) {
                    Toast.makeText(this, getString(R.string.url_empty_toast), Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                val newLabel = etLabel.text?.toString()?.trim().orEmpty()
                val selPos = accSpinner.selectedItemPosition
                val boundUser = if (selPos in 1..accounts.size) accounts[selPos - 1].username else ""
                val connectNow = cbConnectNow.isChecked
                val savedItem = TavernBookmarkStore.upsertBookmark(
                    prefs = prefs,
                    existingId = existing?.id,
                    label = newLabel,
                    normalizedUrl = normalized,
                    accountUser = boundUser,
                    setAsActive = connectNow || (existing != null &&
                        TavernBookmarkStore.getActiveBookmark(prefs, TavernBookmarkStore.loadBookmarks(prefs))?.id == existing.id)
                )
                addEditDialog.dismiss()
                if (connectNow) {
                    activateBookmarkAndLoad(savedItem, closeConsole = true)
                } else {
                    Toast.makeText(
                        this,
                        "已保存「${TavernBookmarkStore.displayLabel(savedItem)}」",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
        addEditDialog.setOnDismissListener {
            if (activeAddEditBookmarkDialog === addEditDialog) {
                activeAddEditBookmarkDialog = null
            }
            if (!isActivityDestroying && !isFinishing && !isDestroyed) {
                onSaved()
            }
        }
        activeAddEditBookmarkDialog = addEditDialog
        addEditDialog.show()
    }

    /**
     * 安全触发当前正在显示的控制台刷新
     */
    private fun renderConsoleUiStateIfReady() {
        refreshConsoleUiCallback?.invoke()
    }

    /**
     * 获取当前安装的应用版本号（versionName）
     */
    private fun getCurrentAppVersionName(): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            info.versionName?.trim()?.ifEmpty { "1.6.0" } ?: "1.6.0"
        } catch (_: Exception) {
            "1.6.0"
        }
    }

    /**
     * 按当前用户设置打开 GitHub 仓库或发行版页面（优先遵循“在浏览器打开跳转网站”开关）
     */
    private fun openExternalOrOverlayUrl(url: String) {
        val uri = Uri.parse(url)
        if (prefs.getBoolean(KEY_OPEN_EXTERNAL_BROWSER, true)) {
            openInSystemBrowser(uri)
        } else {
            showOverlayPage(url)
        }
    }

    /**
     * 语义化版本号（保留预发行后缀，确保 1.3.4-beta < 1.3.4 且 beta1 < beta2）
     */
    private data class SemVer(val core: List<Int>, val preRelease: String?)

    private fun parseSemVer(rawVersion: String): SemVer {
        val trimmed = rawVersion.trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore("+")
        val dashIdx = trimmed.indexOf('-')
        val coreStr = if (dashIdx >= 0) trimmed.substring(0, dashIdx) else trimmed
        val preStr = if (dashIdx >= 0) trimmed.substring(dashIdx + 1).trim().takeIf { it.isNotEmpty() } else null
        val core = if (coreStr.isEmpty()) {
            listOf(0)
        } else {
            coreStr.split(".").map { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
        }
        return SemVer(core, preStr)
    }

    private fun comparePreRelease(a: String?, b: String?): Int {
        if (a == null && b == null) return 0
        if (a == null) return 1 // 正式版严格高于同主版本的预发行版
        if (b == null) return -1
        val segA = a.split('.', '-', '_')
        val segB = b.split('.', '-', '_')
        val maxLen = maxOf(segA.size, segB.size)
        for (i in 0 until maxLen) {
            if (i >= segA.size) return -1
            if (i >= segB.size) return 1
            val sa = segA[i]
            val sb = segB[i]
            val na = sa.toIntOrNull()
            val nb = sb.toIntOrNull()
            if (na != null && nb != null) {
                if (na != nb) return na.compareTo(nb)
            } else {
                // 处理例如 beta1 vs beta2 的字母+数字组合
                val prefixA = sa.takeWhile { !it.isDigit() }.lowercase(Locale.ROOT)
                val prefixB = sb.takeWhile { !it.isDigit() }.lowercase(Locale.ROOT)
                val numA = sa.drop(prefixA.length).toIntOrNull()
                val numB = sb.drop(prefixB.length).toIntOrNull()
                if (prefixA == prefixB && numA != null && numB != null) {
                    if (numA != numB) return numA.compareTo(numB)
                } else {
                    val cmp = sa.lowercase(Locale.ROOT).compareTo(sb.lowercase(Locale.ROOT))
                    if (cmp != 0) return cmp
                }
            }
        }
        return 0
    }

    private fun compareSemVer(a: SemVer, b: SemVer): Int {
        val maxLen = maxOf(a.core.size, b.core.size)
        for (i in 0 until maxLen) {
            val x = a.core.getOrElse(i) { 0 }
            val y = b.core.getOrElse(i) { 0 }
            if (x != y) return if (x > y) 1 else -1
        }
        return comparePreRelease(a.preRelease, b.preRelease)
    }

    private fun isRemoteVersionNewer(localVer: String, remoteVer: String): Boolean {
        return compareSemVer(parseSemVer(remoteVer), parseSemVer(localVer)) > 0
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(Locale.US, "%.2f MB", mb)
        } else {
            val kb = bytes / 1024.0
            String.format(Locale.US, "%.0f KB", kb)
        }
    }

    /**
     * 直连 GitHub 官方 API 检查最新版本（不经过任何第三方镜像，避免包污染风险）
     */
    private fun checkForUpdates(isManual: Boolean) {
        if (isCheckingUpdate) {
            if (isManual) {
                Toast.makeText(this, getString(R.string.update_checking_toast), Toast.LENGTH_SHORT).show()
            }
            return
        }
        isCheckingUpdate = true
        if (isManual) {
            Toast.makeText(this, getString(R.string.update_checking_toast), Toast.LENGTH_SHORT).show()
        }

        Thread {
            try {
                val release = fetchLatestGitHubRelease()
                val currentVer = getCurrentAppVersionName()
                val isNewer = isRemoteVersionNewer(currentVer, release.tagName)
                val ignoredVer = prefs.getString(KEY_IGNORED_UPDATE_VERSION, "").orEmpty()

                runOnUiThread {
                    isCheckingUpdate = false
                    if (isFinishing || isDestroyed) return@runOnUiThread

                    if (isNewer) {
                        if (!isManual && ignoredVer.equals(release.tagName, ignoreCase = true)) {
                            return@runOnUiThread
                        }
                        showUpdateAvailableDialog(currentVer, release)
                    } else if (isManual) {
                        Toast.makeText(
                            this,
                            "${getString(R.string.update_already_latest)} (v$currentVer)",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    isCheckingUpdate = false
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    if (isManual) {
                        activeUpdateErrorDialog?.dismiss()
                        val errDlg = newThemedAlertDialogBuilder()
                            .setTitle("检查更新失败 (GitHub)")
                            .setMessage(
                                "无法连接到 GitHub 官方接口检查新版本（可能是当前网络环境访问 GitHub 受限）。\n\n" +
                                    "错误信息：${e.localizedMessage ?: "网络连接超时"}"
                            )
                            .setPositiveButton("手动打开仓库 (GitHub)") { _, _ ->
                                if (prefs.getString(KEY_SERVER_URL, null)?.isNotBlank() == true) {
                                    settingsDialog?.dismiss()
                                }
                                openExternalOrOverlayUrl(GITHUB_RELEASES_LATEST_URL)
                            }
                            .setNegativeButton("关闭", null)
                            .create()
                        errDlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(errDlg) }
                        errDlg.setOnDismissListener {
                            if (activeUpdateErrorDialog === errDlg) activeUpdateErrorDialog = null
                        }
                        activeUpdateErrorDialog = errDlg
                        errDlg.show()
                    }
                }
            }
        }.start()
    }

    /**
     * 读取单个 GitHub 接口并解析为 JSONObject
     */
    private fun fetchReleaseJsonObject(url: String): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SillyTavernViewer-Android/${getCurrentAppVersionName()}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API HTTP $code")
            }
            val bodyText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return JSONObject(bodyText)
        } finally {
            conn.disconnect()
        }
    }

    /**
     * 读取 GitHub 发行版列表（包含 beta 等预发行版本）
     */
    private fun fetchReleasesJsonArray(url: String): List<JSONObject> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12000
            readTimeout = 12000
            instanceFollowRedirects = true
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "SillyTavernViewer-Android/${getCurrentAppVersionName()}")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("GitHub API HTTP $code")
            }
            val bodyText = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val arr = JSONArray(bodyText)
            val result = mutableListOf<JSONObject>()
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { result.add(it) }
            }
            return result
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchLatestGitHubRelease(): GitHubReleaseInfo {
        // 同时请求「latest 接口」和「发行版列表接口」：
        // - latest：不受列表缓存影响（但会忽略预发行版本）
        // - 列表：能拿到 beta 等预发行版本（但 GitHub 侧存在几分钟的列表缓存延迟）
        // 两边都取回后按版本号取最高者，既不怕列表缓存，也不会漏掉 beta。
        val candidates = mutableListOf<JSONObject>()
        val errors = mutableListOf<String>()
        runCatching { fetchReleaseJsonObject(GITHUB_API_LATEST_RELEASE) }
            .onSuccess { candidates.add(it) }
            .onFailure { err -> errors.add("latest: ${err.localizedMessage ?: err.javaClass.simpleName}") }
        runCatching { fetchReleasesJsonArray(GITHUB_API_RELEASES_LIST) }
            .onSuccess { list -> list.forEach { candidates.add(it) } }
            .onFailure { err -> errors.add("releases: ${err.localizedMessage ?: err.javaClass.simpleName}") }

        if (candidates.isEmpty()) {
            throw IllegalStateException(
                errors.joinToString("; ").ifBlank { "无法从 GitHub 读取发行版信息" }
            )
        }

        var bestRelease: JSONObject? = null
        var bestSemVer = SemVer(listOf(0), null)
        for (rel in candidates) {
            if (rel.optBoolean("draft", false)) continue
            val tag = rel.optString("tag_name").trim()
            if (tag.isEmpty()) continue
            val ver = parseSemVer(tag)
            if (bestRelease == null || compareSemVer(ver, bestSemVer) > 0) {
                bestRelease = rel
                bestSemVer = ver
            }
        }
        val json = bestRelease ?: throw IllegalStateException("未找到有效发布版本")

        val tagName = json.optString("tag_name").trim()
        if (tagName.isEmpty()) {
            throw IllegalStateException("未读取到有效发布版本号")
        }
        val releaseName = json.optString("name").trim().ifEmpty { tagName }
        val releaseBody = json.optString("body").trim()
        val htmlUrl = json.optString("html_url").trim().ifEmpty { GITHUB_RELEASES_LATEST_URL }

        var apkUrl: String? = null
        var apkName: String? = null
        var apkSize = 0L
        val assets = json.optJSONArray("assets")
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val name = asset.optString("name").trim()
                val downloadUrl = asset.optString("browser_download_url").trim()
                if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotEmpty()) {
                    apkUrl = downloadUrl
                    apkName = name
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        return GitHubReleaseInfo(
            tagName = tagName,
            releaseName = releaseName,
            body = releaseBody,
            htmlUrl = htmlUrl,
            apkDownloadUrl = apkUrl,
            apkFileName = apkName,
            apkSizeBytes = apkSize
        )
    }

    /**
     * 弹出新版本更新对话框，由用户自主选择：应用内直连 GitHub 下载安装 / 打开 GitHub 发布页 / 忽略或稍后再说
     */
    private fun showUpdateAvailableDialog(currentVer: String, release: GitHubReleaseInfo) {
        val displayRemote = if (release.tagName.startsWith("v", ignoreCase = true)) {
            release.tagName
        } else {
            "v${release.tagName}"
        }
        val sizeSuffix = if (release.apkSizeBytes > 0L) {
            "（${formatFileSize(release.apkSizeBytes)}）"
        } else {
            ""
        }

        val themedCtx = getThemedDialogContext()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(4))
        }

        val tvVersion = TextView(themedCtx).apply {
            text = "当前版本：v$currentVer\n最新版本：$displayRemote$sizeSuffix"
            textSize = 14f
        }
        container.addView(tvVersion)

        val notesText = release.body.ifBlank { "作者未填写本次更新日志，可前往 GitHub 查看详情。" }
        val tvNotes = TextView(themedCtx).apply {
            text = "\n更新内容：\n$notesText"
            textSize = 13f
            alpha = 0.85f
        }
        container.addView(tvNotes)

        val cbIgnore = CheckBox(themedCtx).apply {
            text = "忽略此版本 ($displayRemote) 的启动更新提示"
            textSize = 12.5f
            setPadding(0, dp(10), 0, 0)
        }
        container.addView(cbIgnore)

        val scrollWrapper = ScrollView(themedCtx).apply {
            addView(container)
        }

        val builder = newThemedAlertDialogBuilder()
            .setTitle("发现新版本 (GitHub)")
            .setView(scrollWrapper)

        var updateActionTaken = false
        if (!release.apkDownloadUrl.isNullOrBlank()) {
            builder.setPositiveButton("立即下载更新 (GitHub)") { _, _ ->
                updateActionTaken = true
                if (prefs.getString(KEY_SERVER_URL, null)?.isNotBlank() == true) {
                    settingsDialog?.dismiss()
                }
                downloadAndInstallApk(
                    apkUrl = release.apkDownloadUrl,
                    fileName = release.apkFileName ?: "SillyTavernViewer-${release.tagName}.apk",
                    expectedSizeBytes = release.apkSizeBytes
                )
            }
            builder.setNeutralButton("前往发布页 (GitHub)") { _, _ ->
                updateActionTaken = true
                if (prefs.getString(KEY_SERVER_URL, null)?.isNotBlank() == true) {
                    settingsDialog?.dismiss()
                }
                openExternalOrOverlayUrl(release.htmlUrl)
            }
        } else {
            builder.setPositiveButton("前往发布页 (GitHub)") { _, _ ->
                updateActionTaken = true
                if (prefs.getString(KEY_SERVER_URL, null)?.isNotBlank() == true) {
                    settingsDialog?.dismiss()
                }
                openExternalOrOverlayUrl(release.htmlUrl)
            }
        }

        builder.setNegativeButton("稍后再说", null)

        activeUpdateAvailableDialog?.dismiss()
        val updateDialog = builder.create()
        updateDialog.setOnShowListener { styleDialogButtonsToPreventMisalignment(updateDialog) }
        updateDialog.setOnDismissListener {
            if (activeUpdateAvailableDialog === updateDialog) activeUpdateAvailableDialog = null
            if (!updateActionTaken && cbIgnore.isChecked) {
                prefs.edit().putString(KEY_IGNORED_UPDATE_VERSION, release.tagName).apply()
            }
        }
        activeUpdateAvailableDialog = updateDialog
        updateDialog.show()
    }

    /**
     * 应用内直连 GitHub 下载 APK 并拉起系统安装界面（固定签名可直接覆盖升级）
     */
    private fun downloadAndInstallApk(
        apkUrl: String,
        fileName: String,
        expectedSizeBytes: Long
    ) {
        updateProgressDialog?.dismiss()
        val cancelled = AtomicBoolean(false)
        val themedCtx = getThemedDialogContext()

        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(16), dp(22), dp(8))
        }
        val tvStatus = TextView(themedCtx).apply {
            text = "正在连接 GitHub 下载安装包…"
            textSize = 13.5f
        }
        val pb = ProgressBar(themedCtx, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            isIndeterminate = true
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(12)
            }
        }
        container.addView(tvStatus)
        container.addView(pb)

        val progressDialog = newThemedAlertDialogBuilder()
            .setTitle("下载更新 (GitHub)")
            .setView(container)
            .setCancelable(false)
            .setNegativeButton("取消下载") { _, _ ->
                cancelled.set(true)
            }
            .create()
        updateProgressDialog = progressDialog
        progressDialog.show()

        Thread {
            val updatesDir = File(cacheDir, "updates").apply {
                if (!exists()) mkdirs()
            }
            val safeName = sanitizeFileName(fileName, "application/vnd.android.package-archive")
            val targetFile = File(updatesDir, safeName)
            val tempFile = File(updatesDir, "$safeName.part")

            var conn: HttpURLConnection? = null
            try {
                // 清理旧的缓存安装包
                updatesDir.listFiles()?.forEach { old ->
                    if (old.isFile) old.delete()
                }

                // 显式跟随 GitHub 302 跳转（github.com -> objects.githubusercontent.com）
                var currentUrl = apkUrl
                var redirects = 0
                while (true) {
                    if (cancelled.get()) {
                        throw InterruptedException("用户已取消下载")
                    }
                    val c = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 15000
                        readTimeout = 30000
                        instanceFollowRedirects = false
                        setRequestProperty("User-Agent", "SillyTavernViewer-Android/${getCurrentAppVersionName()}")
                    }
                    val code = c.responseCode
                    if (cancelled.get()) {
                        c.disconnect()
                        throw InterruptedException("用户已取消下载")
                    }
                    if (code in listOf(301, 302, 303, 307, 308) && redirects < 6) {
                        val loc = c.getHeaderField("Location")
                        c.disconnect()
                        if (loc.isNullOrBlank()) {
                            throw IllegalStateException("重定向地址为空")
                        }
                        currentUrl = URL(URL(currentUrl), loc).toString()
                        redirects++
                        continue
                    }
                    conn = c
                    break
                }

                val activeConn = conn ?: throw IllegalStateException("无法建立下载连接")
                val statusCode = activeConn.responseCode
                if (statusCode !in 200..299) {
                    throw IllegalStateException("下载失败 HTTP $statusCode")
                }

                val totalBytes = activeConn.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
                var downloadedBytes = 0L
                var lastUiUpdateMs = 0L

                activeConn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (cancelled.get()) {
                                throw InterruptedException("用户已取消下载")
                            }
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read

                            val now = SystemClock.elapsedRealtime()
                            if (now - lastUiUpdateMs >= 120L) {
                                lastUiUpdateMs = now
                                val downloadedCopy = downloadedBytes
                                runOnUiThread {
                                    if (!progressDialog.isShowing) return@runOnUiThread
                                    if (totalBytes > 0L) {
                                        val percent = ((downloadedCopy * 100L) / totalBytes)
                                            .toInt()
                                            .coerceIn(0, 100)
                                        pb.isIndeterminate = false
                                        pb.progress = percent
                                        tvStatus.text =
                                            "正在从 GitHub 下载… $percent% (${formatFileSize(downloadedCopy)} / ${formatFileSize(totalBytes)})"
                                    } else {
                                        pb.isIndeterminate = true
                                        tvStatus.text = "正在从 GitHub 下载… ${formatFileSize(downloadedCopy)}"
                                    }
                                }
                            }
                        }
                        output.flush()
                    }
                }

                if (cancelled.get()) {
                    tempFile.delete()
                    return@Thread
                }

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                runOnUiThread {
                    if (!isFinishing && !isDestroyed && progressDialog.isShowing) {
                        progressDialog.dismiss()
                    }
                    if (!isFinishing && !isDestroyed) {
                        installDownloadedApk(targetFile)
                    }
                }
            } catch (e: Exception) {
                tempFile.delete()
                runOnUiThread {
                    if (!isFinishing && !isDestroyed && progressDialog.isShowing) {
                        progressDialog.dismiss()
                    }
                    if (cancelled.get() || isFinishing || isDestroyed) return@runOnUiThread
                    newThemedAlertDialogBuilder()
                        .setTitle("下载更新失败 (GitHub)")
                        .setMessage(
                            "从 GitHub 下载安装包时中断或超时。\n\n" +
                                "错误信息：${e.localizedMessage ?: "网络异常"}"
                        )
                        .setPositiveButton("去发布页手动下载 (GitHub)") { _, _ ->
                            openExternalOrOverlayUrl(GITHUB_RELEASES_LATEST_URL)
                        }
                        .setNegativeButton("关闭", null)
                        .show()
                }
            } finally {
                try {
                    conn?.disconnect()
                } catch (_: Exception) {
                }
            }
        }.start()
    }

    private fun savePendingInstallApkRecord(apkFile: File) {
        pendingInstallApkFile = apkFile
        prefs.edit()
            .putString(KEY_PENDING_INSTALL_APK_PATH, apkFile.absolutePath)
            .putLong(KEY_PENDING_INSTALL_APK_TIME, System.currentTimeMillis())
            .apply()
    }

    private fun clearPendingInstallApkRecord() {
        pendingInstallApkFile = null
        prefs.edit()
            .remove(KEY_PENDING_INSTALL_APK_PATH)
            .remove(KEY_PENDING_INSTALL_APK_TIME)
            .apply()
    }

    /**
     * 拉起安卓系统安装界面安装已下载的 APK（Android 8+ 若尚未开启安装未知应用权限则自动引导授权并在返回后继续安装）
     */
    private fun installDownloadedApk(apkFile: File) {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            clearPendingInstallApkRecord()
            Toast.makeText(this, "安装包文件无效，请重试", Toast.LENGTH_SHORT).show()
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !packageManager.canRequestPackageInstalls()) {
            savePendingInstallApkRecord(apkFile)
            newThemedAlertDialogBuilder()
                .setTitle("需要允许安装更新")
                .setMessage("系统要求先开启「允许安装未知应用」权限，授权后返回本软件将自动继续安装新版本。")
                .setPositiveButton("前往开启") { _, _ ->
                    try {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:$packageName")
                        )
                        suppressNextAutoPipBriefly()
                        startActivity(intent)
                    } catch (_: Exception) {
                        Toast.makeText(this, "请前往系统设置允许本应用安装未知来源应用", Toast.LENGTH_LONG).show()
                    }
                }
                .setNegativeButton("取消") { _, _ ->
                    clearPendingInstallApkRecord()
                }
                .show()
            return
        }

        clearPendingInstallApkRecord()
        try {
            val contentUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                apkFile
            )
            val installIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            suppressNextAutoPipBriefly()
            startActivity(installIntent)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "无法拉起系统安装器: ${e.localizedMessage}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun getReplyNotifyMode(): Int {
        return prefs.getInt(KEY_BG_REPLY_NOTIFY_MODE, NOTIFY_MODE_BANNER_SOUND)
            .coerceIn(NOTIFY_MODE_BANNER_SOUND, NOTIFY_MODE_VIBRATE_ONLY)
    }

    private fun isReplyVibrateEnabled(): Boolean {
        if (getReplyNotifyMode() == NOTIFY_MODE_VIBRATE_ONLY) return true
        return prefs.getBoolean(KEY_BG_REPLY_VIBRATE, true)
    }

    private fun needsPostNotificationPermission(): Boolean {
        return prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true) &&
            getReplyNotifyMode() != NOTIFY_MODE_VIBRATE_ONLY
    }

    /**
     * 供 WebView 调用的“切后台 AI 回复完成提醒”桥接类
     */
    inner class ReplyNotifyBridge {
        @JavascriptInterface
        fun onGenerationStateChanged(generating: Boolean) {
            isGeneratingInWeb = generating
            mainHandler.post {
                updateGearModeVisual()
                if (isInPipModeNow()) updatePipStatusText()
                if (generating && !isActivityResumed && prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) {
                    bgWatchdogStartMs = SystemClock.elapsedRealtime()
                    startBgWatchdog()
                }
            }
        }

        @JavascriptInterface
        fun onReplyFinished(characterName: String?) {
            isGeneratingInWeb = false
            runOnUiThread {
                updateGearModeVisual()
                if (isInPipModeNow()) updatePipStatusText()
                if (!prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) return@runOnUiThread
                // 仅在 App 切到后台、小窗或息屏时弹出系统提醒，前台全屏观看时不打扰
                if (isActivityResumed && !isInPipModeNow()) return@runOnUiThread
                val now = SystemClock.elapsedRealtime()
                if (now - lastReplyNotificationTime < 2000L) return@runOnUiThread
                lastReplyNotificationTime = now
                if (isInPipModeNow()) updatePipStatusText()
                showBackgroundReplyNotification(characterName)
            }
        }
    }

    /**
     * 原生后台巡检脉冲（由 KeepAliveService + WakeLock 保障不被 Chromium 节流）：
     * 解决部分 Android WebView 在 Activity onStop 后暂停 JS setTimeout/setInterval 导致切后台不提醒、切回来才触发的问题。
     */
    private fun startBgWatchdog() {
        if (bgWatchdogRunnable != null) return
        if (!prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) return
        bgWatchdogStartMs = SystemClock.elapsedRealtime()
        val task = object : Runnable {
            override fun run() {
                if (isActivityResumed || isFinishing || isDestroyed || mainWebViewDestroyed) {
                    stopBgWatchdog()
                    return
                }
                if (!prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) {
                    stopBgWatchdog()
                    return
                }
                val elapsed = SystemClock.elapsedRealtime() - bgWatchdogStartMs
                // 省电模式降频巡检减少唤醒；标准/性能模式保持高频及时提醒
                val maxIdleMs = if (isPowerSaverEnabledCached) 1_200_000L else 3_600_000L
                if (!isGeneratingInWeb && elapsed > maxIdleMs) {
                    stopBgWatchdog()
                    return
                }
                try {
                    webView.resumeTimers()
                    webView.evaluateJavascript(
                        "window.__stBgWatchdogCheck && window.__stBgWatchdogCheck();",
                        null
                    )
                } catch (_: Exception) {
                }
                val nextDelay = if (isPowerSaverEnabledCached) {
                    when {
                        isGeneratingInWeb -> 3000L
                        elapsed <= 180_000L -> 8000L
                        else -> 20_000L
                    }
                } else {
                    when {
                        isGeneratingInWeb -> 1500L
                        elapsed <= 300_000L -> 3000L
                        else -> 10_000L
                    }
                }
                mainHandler.postDelayed(this, nextDelay)
            }
        }
        bgWatchdogRunnable = task
        mainHandler.postDelayed(task, 1800L)
    }

    private fun stopBgWatchdog() {
        bgWatchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        bgWatchdogRunnable = null
    }

    /**
     * 统一应用性能模式 / 省电模式（两者互斥，省电模式绝不修改屏幕亮度）：
     * - 性能模式：解锁最高刷新率、去模糊、禁用过卷重绘、异步懒加载旧消息图片；
     * - 省电模式：锁定 60Hz、去模糊与旧消息/背景动画、释放高功耗低延迟 Wi-Fi 锁、降频后台巡检（不调亮度）。
     */
    private fun applyPowerModeState(injectWeb: Boolean) {
        applyDisplayRefreshRate()
        KeepAliveService.setPowerSaver(isPowerSaverEnabledCached)
        if (!mainWebViewDestroyed) {
            try {
                // 保持 offscreenPreRaster = false：流式输出与快速滑动时强行预光栅化屏外图块反而加剧 GPU 掉帧与耗电
                webView.settings.offscreenPreRaster = false
                webView.overScrollMode = if (isPerfModeEnabledCached || isPowerSaverEnabledCached) {
                    View.OVER_SCROLL_NEVER
                } else {
                    View.OVER_SCROLL_IF_CONTENT_SCROLLS
                }
                webView.isScrollbarFadingEnabled = true
            } catch (_: Exception) {
            }
        }
        // 避免在 WebView 之上叠加带软件模糊半径的浮标阴影（减少合成器开销）
        tvBatteryIndicator.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        tvTimeIndicator.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT)
        updateGearModeVisual()

        if (injectWeb && !mainWebViewDestroyed) {
            injectPerformanceModeScript(isPerfModeEnabledCached)
            injectPowerSaverModeScript(isPowerSaverEnabledCached)
        }
    }

    private fun applyDisplayRefreshRate() {
        try {
            val attrs = window.attributes
            if (!isPerfModeEnabledCached && !isPowerSaverEnabledCached) {
                if (attrs.preferredDisplayModeId != 0) {
                    attrs.preferredDisplayModeId = 0
                    window.attributes = attrs
                }
                return
            }
            val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                this.display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val curMode = display.mode
            val sameResModes = display.supportedModes.filter {
                it.physicalWidth == curMode.physicalWidth &&
                    it.physicalHeight == curMode.physicalHeight
            }
            val candidates = if (sameResModes.isNotEmpty()) sameResModes else display.supportedModes.toList()
            val targetMode = if (isPerfModeEnabledCached) {
                candidates.maxByOrNull { it.refreshRate }
            } else {
                // 省电模式：优先锁定 60Hz（过滤掉 24/30Hz 视频档位）
                candidates.filter { it.refreshRate >= 59f }.minByOrNull { it.refreshRate }
                    ?: candidates.minByOrNull { it.refreshRate }
            } ?: return
            if (attrs.preferredDisplayModeId != targetMode.modeId) {
                attrs.preferredDisplayModeId = targetMode.modeId
                window.attributes = attrs
            }
        } catch (_: Exception) {
        }
    }

    private fun canUsePip(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    private fun isInPipModeNow(): Boolean {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode
    }

    private fun shouldAutoEnterPip(): Boolean {
        return canUsePip() && isPipKeepAliveEnabledCached
    }

    private fun suppressNextAutoPipBriefly() {
        suppressPipUntilMs = SystemClock.elapsedRealtime() + 2500L
    }

    private fun updatePictureInPictureParams() {
        if (!canUsePip()) return
        try {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(shouldAutoEnterPip())
                builder.setSeamlessResizeEnabled(false)
            }
            setPictureInPictureParams(builder.build())
        } catch (_: Exception) {
        }
    }

    private fun dismissDialogsForPip() {
        runCatching { settingsDialog?.dismiss() }
        runCatching { activeSubConsoleDialog?.dismiss() }
        runCatching { activeBookmarkManagerDialog?.dismiss() }
        runCatching { activeAddEditBookmarkDialog?.dismiss() }
        runCatching { activeAccountManagerDialog?.dismiss() }
        runCatching { activeAddEditAccountDialog?.dismiss() }
        runCatching { activeUpdateAvailableDialog?.dismiss() }
        runCatching { activeUpdateErrorDialog?.dismiss() }
    }

    private fun updatePipStatusText() {
        val recentReply = lastReplyNotificationTime > 0L &&
            (SystemClock.elapsedRealtime() - lastReplyNotificationTime) < 60_000L
        val dotColor: Int
        val statusText: String
        when {
            isGeneratingInWeb -> {
                dotColor = 0xFFE6A23C.toInt()
                statusText = "AI 正在全力生成…"
            }
            recentReply -> {
                dotColor = 0xFF52C48A.toInt()
                statusText = "回复已完成 · 点此展开"
            }
            else -> {
                dotColor = 0xFF52C48A.toInt()
                statusText = "后台全力运行中"
            }
        }
        val curPalette = getCurrentConsolePalette()
        dotPipState.background = curPalette.indicatorDot(dotColor)
        tvPipStatus.text = statusText
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.O until Build.VERSION_CODES.S &&
            shouldAutoEnterPip() &&
            !isInPipModeNow() &&
            !isFinishing &&
            !isDestroyed &&
            SystemClock.elapsedRealtime() > suppressPipUntilMs
        ) {
            try {
                dismissDialogsForPip()
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Exception) {
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        if (isInPictureInPictureMode) {
            dismissDialogsForPip()
            savedOverlayVisibleBeforePip = overlayContainer.visibility == View.VISIBLE
            savedProgressVisibleBeforePip = progressBar.visibility == View.VISIBLE
            btnQuickSettings.visibility = View.GONE
            tvBatteryIndicator.visibility = View.GONE
            tvTimeIndicator.visibility = View.GONE
            progressBar.visibility = View.GONE
            overlayContainer.visibility = View.GONE
            pasteAssistBar.visibility = View.GONE
            // 关键：保持底层 webView 仍为 View.VISIBLE，让 Chromium 认为页面处于可见窗口状态而不冻结 JS/SSE
            pipStatusOverlay.visibility = View.VISIBLE
            updatePipStatusText()
            if (!mainWebViewDestroyed) {
                runCatching { webView.resumeTimers() }
            }
            if (prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) {
                startBgWatchdog()
            }
            if (isPipKeepAliveEnabledCached || prefs.getBoolean(KEY_KEEP_BG_ALIVE, true)) {
                KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
            }
        } else {
            pipStatusOverlay.visibility = View.GONE
            btnQuickSettings.visibility =
                if (prefs.getBoolean(KEY_SHOW_FLOATING_BTN, true)) View.VISIBLE else View.GONE
            tvBatteryIndicator.visibility =
                if (prefs.getBoolean(KEY_SHOW_BATTERY, true)) View.VISIBLE else View.GONE
            tvTimeIndicator.visibility =
                if (prefs.getBoolean(KEY_SHOW_TIME, true)) View.VISIBLE else View.GONE
            progressBar.visibility =
                if (savedProgressVisibleBeforePip) View.VISIBLE else View.GONE
            overlayContainer.visibility =
                if (savedOverlayVisibleBeforePip && overlayWebView != null) View.VISIBLE else View.GONE
            applyDisplayRefreshRate()
            if (isActivityResumed && !isFinishing && !isDestroyed) {
                hideSystemBars()
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun showAppearancePickerDialog(
        onSelectSlot: (ConsoleThemeSlot) -> Unit,
        onNeedRebuild: () -> Unit
    ) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val slots = ConsoleThemeStore.loadSlots(this, prefs)
        val activeSlot = ConsoleThemeStore.resolveActiveSlot(prefs, slots)
        val activePalette = getCurrentConsolePalette()
        val density = resources.displayMetrics.density
        val themedCtx = getThemedDialogContext()

        val rootContainer = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }

        val scrollWrap = ScrollView(themedCtx).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val listContainer = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        scrollWrap.addView(listContainer)

        var pickerDialog: AlertDialog? = null
        var swRotation: SwitchCompat? = null

        fun updateRotationSwitchLabel() {
            val count = slots.count { it.rotation }
            swRotation?.text = if (count > 0) "轮换 ($count)" else "轮换"
        }

        fun launchImportPicker(replaceSlotId: String?) {
            try {
                pendingThemeRebuildCallback = onNeedRebuild
                pendingImportReplaceSlotId = replaceSlotId
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(
                        Intent.EXTRA_MIME_TYPES,
                        arrayOf("application/json", "text/plain", "application/octet-stream")
                    )
                }
                suppressNextAutoPipBriefly()
                themeJsonImportLauncher.launch(intent)
            } catch (_: Exception) {
                pendingThemeRebuildCallback = null
                pendingImportReplaceSlotId = null
                Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
            }
        }

        fun launchExportPicker(slotId: String?, fileName: String) {
            try {
                pendingExportSlotId = slotId
                val safeName = fileName.replace(Regex("""[\\/:*?"<>|]"""), "_")
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "application/json"
                    putExtra(Intent.EXTRA_TITLE, "$safeName.json")
                }
                suppressNextAutoPipBriefly()
                themeJsonExportLauncher.launch(intent)
            } catch (_: Exception) {
                pendingExportSlotId = null
                Toast.makeText(this, "无法打开保存选择器", Toast.LENGTH_SHORT).show()
            }
        }

        val rowGapPx = dp(7)
        lateinit var renderRows: () -> Unit
        renderRows = {
            listContainer.removeAllViews()
            slots.forEachIndexed { _, slot ->
                val isSelected = slot.id == activeSlot.id
                val row = LinearLayout(themedCtx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    isClickable = true
                    isFocusable = true
                    setPadding(dp(4), dp(8), dp(6), dp(8))
                    background = activePalette.roundedCard(
                        fillColor = if (isSelected) activePalette.surfaceTileActive else activePalette.surfaceTile,
                        strokeColor = if (isSelected) activePalette.borderActive else activePalette.borderSubtle,
                        strokePx = dp(1),
                        radiusPx = dpF(10),
                        density = density
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        bottomMargin = rowGapPx
                    }
                }

                // 拖动排序把手
                val dragHandle = TextView(themedCtx).apply {
                    text = "≡"
                    textSize = 17f
                    gravity = Gravity.CENTER
                    setTextColor(activePalette.textSecondary)
                    layoutParams = LinearLayout.LayoutParams(dp(28), dp(34))
                }
                var dragStartRawY = 0f
                var dragIndex = -1
                dragHandle.setOnTouchListener { _, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            dragIndex = listContainer.indexOfChild(row)
                            if (dragIndex < 0) return@setOnTouchListener false
                            dragStartRawY = event.rawY
                            scrollWrap.requestDisallowInterceptTouchEvent(true)
                            row.elevation = dpF(6)
                            row.alpha = 0.90f
                            true
                        }
                        MotionEvent.ACTION_MOVE -> {
                            if (dragIndex < 0) return@setOnTouchListener false
                            val dy = event.rawY - dragStartRawY
                            row.translationY = dy
                            if (dragIndex < listContainer.childCount - 1) {
                                val nextView = listContainer.getChildAt(dragIndex + 1)
                                val threshold = (nextView.height + rowGapPx) * 0.52f
                                if (dy > threshold && threshold > 0f) {
                                    val movedSlot = slots.removeAt(dragIndex)
                                    slots.add(dragIndex + 1, movedSlot)
                                    listContainer.removeViewAt(dragIndex)
                                    listContainer.addView(row, dragIndex + 1)
                                    dragIndex++
                                    dragStartRawY += nextView.height + rowGapPx
                                    row.translationY = event.rawY - dragStartRawY
                                }
                            }
                            if (dragIndex > 0) {
                                val prevView = listContainer.getChildAt(dragIndex - 1)
                                val threshold = (prevView.height + rowGapPx) * 0.52f
                                if (dy < -threshold && threshold > 0f) {
                                    val movedSlot = slots.removeAt(dragIndex)
                                    slots.add(dragIndex - 1, movedSlot)
                                    listContainer.removeViewAt(dragIndex)
                                    listContainer.addView(row, dragIndex - 1)
                                    dragIndex--
                                    dragStartRawY -= prevView.height + rowGapPx
                                    row.translationY = event.rawY - dragStartRawY
                                }
                            }
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            scrollWrap.requestDisallowInterceptTouchEvent(false)
                            row.translationY = 0f
                            row.elevation = 0f
                            row.alpha = 1f
                            dragIndex = -1
                            ConsoleThemeStore.saveSlots(prefs, slots)
                            true
                        }
                        else -> false
                    }
                }

                // 缩略色卡
                val swatch = FrameLayout(themedCtx).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(28)).apply {
                        marginEnd = dp(10)
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dpF(if (slot.baseStyle == ConsoleThemePalette.STYLE_PIXEL_WINTER && slot.dynamicBase) 0 else 5)
                        setColor(slot.previewBase)
                        setStroke(dp(1), slot.previewAccent)
                    }
                }
                val innerBlock = View(themedCtx).apply {
                    layoutParams = FrameLayout.LayoutParams(dp(20), dp(12)).apply {
                        gravity = Gravity.BOTTOM or Gravity.START
                        marginStart = dp(4)
                        bottomMargin = dp(4)
                    }
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dpF(if (slot.baseStyle == ConsoleThemePalette.STYLE_PIXEL_WINTER && slot.dynamicBase) 0 else 2)
                        setColor(slot.previewTile)
                    }
                }
                val accentDot = View(themedCtx).apply {
                    layoutParams = FrameLayout.LayoutParams(dp(6), dp(6)).apply {
                        gravity = Gravity.TOP or Gravity.END
                        topMargin = dp(4)
                        marginEnd = dp(4)
                    }
                    background = GradientDrawable().apply {
                        shape = if (slot.baseStyle == ConsoleThemePalette.STYLE_PIXEL_WINTER && slot.dynamicBase) {
                            GradientDrawable.RECTANGLE
                        } else {
                            GradientDrawable.OVAL
                        }
                        setColor(slot.previewAccent)
                    }
                }
                swatch.addView(innerBlock)
                swatch.addView(accentDot)

                val tvTitle = TextView(themedCtx).apply {
                    text = slot.name
                    textSize = 14f
                    setTextColor(activePalette.textPrimary)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }

                // 轮换参与按钮
                val btnRot = TextView(themedCtx).apply {
                    text = "⟳"
                    textSize = 14f
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    layoutParams = LinearLayout.LayoutParams(dp(30), dp(30)).apply {
                        marginEnd = dp(2)
                    }
                    fun syncRotStyle() {
                        val idx = slots.indexOfFirst { it.id == slot.id }
                        val checked = if (idx >= 0) slots[idx].rotation else false
                        setTextColor(if (checked) activePalette.accent else activePalette.textSecondary)
                        alpha = if (checked) 1f else 0.4f
                    }
                    syncRotStyle()
                    setOnClickListener {
                        val idx = slots.indexOfFirst { it.id == slot.id }
                        if (idx >= 0) {
                            val updated = slots[idx].copy(rotation = !slots[idx].rotation)
                            slots[idx] = updated
                            ConsoleThemeStore.saveSlots(prefs, slots)
                            syncRotStyle()
                            updateRotationSwitchLabel()
                        }
                    }
                }

                // 更多操作（替换 / 导出 / 删除）
                val btnMore = TextView(themedCtx).apply {
                    text = "⋮"
                    textSize = 16f
                    gravity = Gravity.CENTER
                    isClickable = true
                    isFocusable = true
                    setTextColor(activePalette.textSecondary)
                    layoutParams = LinearLayout.LayoutParams(dp(28), dp(32))
                    setOnClickListener { anchor ->
                        val menu = PopupMenu(themedCtx, anchor)
                        menu.menu.add(0, 1, 0, "替换 (JSON)")
                        menu.menu.add(0, 2, 1, "导出 JSON")
                        menu.menu.add(0, 3, 2, "删除")
                        menu.setOnMenuItemClickListener { item ->
                            when (item.itemId) {
                                1 -> {
                                    pickerDialog?.dismiss()
                                    launchImportPicker(replaceSlotId = slot.id)
                                    true
                                }
                                2 -> {
                                    launchExportPicker(slotId = slot.id, fileName = slot.name)
                                    true
                                }
                                3 -> {
                                    if (slots.size <= 1) {
                                        Toast.makeText(this@MainActivity, "至少保留一个外观", Toast.LENGTH_SHORT).show()
                                    } else {
                                        val wasActive = slot.id == ConsoleThemeStore.resolveActiveSlot(prefs, slots).id
                                        ConsoleThemeStore.deleteSlot(this@MainActivity, prefs, slot.id)
                                        slots.clear()
                                        slots.addAll(ConsoleThemeStore.loadSlots(this@MainActivity, prefs))
                                        updateRotationSwitchLabel()
                                        if (wasActive) {
                                            pickerDialog?.dismiss()
                                            onNeedRebuild()
                                        } else {
                                            renderRows()
                                        }
                                    }
                                    true
                                }
                                else -> false
                            }
                        }
                        menu.show()
                    }
                }

                row.addView(dragHandle)
                row.addView(swatch)
                row.addView(tvTitle)
                row.addView(btnRot)
                row.addView(btnMore)
                row.setOnClickListener {
                    pickerDialog?.dismiss()
                    if (!isSelected) {
                        onSelectSlot(slot)
                    }
                }
                listContainer.addView(row)
            }
        }
        renderRows()

        // 控制区域固定在滚动列表下方
        val maxListHeight = (resources.displayMetrics.heightPixels * 0.42f).toInt().coerceAtLeast(dp(180))
        scrollWrap.layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            if (slots.size > 5) maxListHeight else ViewGroup.LayoutParams.WRAP_CONTENT
        )
        rootContainer.addView(scrollWrap)

        val divider = View(themedCtx).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = dp(8)
                bottomMargin = dp(8)
            }
            setBackgroundColor(activePalette.divider)
        }
        rootContainer.addView(divider)

        val rotSwitch = SwitchCompat(themedCtx).apply {
            isChecked = ConsoleThemeStore.isRotationEnabled(prefs)
            textSize = 13.5f
            setPadding(dp(4), dp(2), dp(4), dp(8))
            setOnCheckedChangeListener { _, checked ->
                ConsoleThemeStore.setRotationEnabled(prefs, checked)
            }
        }
        swRotation = rotSwitch
        updateRotationSwitchLabel()
        rootContainer.addView(rotSwitch)

        fun makeActionRow(label: String, onClick: () -> Unit): TextView {
            return TextView(themedCtx).apply {
                text = label
                textSize = 13.5f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setPadding(dp(10), dp(9), dp(10), dp(9))
                setTextColor(activePalette.textPrimary)
                background = activePalette.pillCard(
                    fillColor = activePalette.surfaceTile,
                    strokeColor = activePalette.borderSubtle,
                    strokePx = dp(1),
                    radiusPx = dpF(10),
                    density = density
                )
                setOnClickListener { onClick() }
            }
        }

        val btnRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = dp(6)
            }
        }
        btnRow.addView(
            makeActionRow("字体") {
                pickerDialog?.dismiss()
                showFontSettingsDialog(onChanged = onNeedRebuild)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.78f).apply {
                    marginEnd = dp(6)
                }
            }
        )
        btnRow.addView(
            makeActionRow("颜色") {
                pickerDialog?.dismiss()
                showCustomColorsDialog(onChanged = onNeedRebuild)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.78f).apply {
                    marginEnd = dp(6)
                }
            }
        )
        btnRow.addView(
            makeActionRow("导入 JSON") {
                pickerDialog?.dismiss()
                launchImportPicker(replaceSlotId = null)
            }.apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f)
            }
        )
        rootContainer.addView(btnRow)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("外观风格")
            .setView(rootContainer)
            .setNeutralButton("恢复默认") { _, _ ->
                newThemedAlertDialogBuilder()
                    .setTitle("恢复默认外观")
                    .setMessage("确定恢复为默认的 4 个外观栏位吗？")
                    .setPositiveButton("确定") { _, _ ->
                        ConsoleThemeStore.resetToDefaults(this, prefs)
                        onNeedRebuild()
                    }
                    .setNegativeButton("取消", null)
                    .show()
            }
            .setNegativeButton("关闭", null)
            .create()
        pickerDialog = dlg
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showFontSettingsDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val palette = getCurrentConsolePalette()
        val density = resources.displayMetrics.density
        val userFontFile = ConsoleThemePalette.userFontFile(this)
        val hasUserFont = userFontFile.exists() && userFontFile.length() >= 1024L
        val userFontName = prefs.getString(KEY_USER_FONT_NAME, "已导入字体").orEmpty()
        var selectedStyle = prefs.getString(KEY_USER_FONT_STYLE, "").orEmpty()

        val root = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(6))
        }
        val tvCur = TextView(themedCtx).apply {
            text = if (hasUserFont) "当前已导入本地字体：$userFontName" else "提示：内置预设免导入即切换；也可导入任意可爱/手写 .ttf / .otf 字体文件（上限 16MB）。"
            textSize = 11.5f
            setTextColor(palette.textSecondary)
            setPadding(0, 0, 0, dp(8))
        }
        root.addView(tvCur)

        val btnImportRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
        }
        var fontDlg: AlertDialog? = null
        fun makeFontBtn(label: String, weight: Float, endGap: Int = 0, onClick: () -> Unit): TextView {
            return TextView(themedCtx).apply {
                text = label
                textSize = 12.5f
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                setPadding(dp(8), dp(8), dp(8), dp(8))
                setTextColor(palette.textPrimary)
                background = palette.pillCard(palette.surfaceTile, palette.borderSubtle, dp(1), dpF(10), density)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, weight).apply {
                    if (endGap > 0) marginEnd = dp(endGap)
                }
                setOnClickListener { onClick() }
            }
        }
        btnImportRow.addView(makeFontBtn("导入 .ttf/.otf", 1.2f, if (hasUserFont) 8 else 0) {
            try {
                pendingThemeRebuildCallback = onChanged
                fontDlg?.dismiss()
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("font/ttf", "font/otf", "application/x-font-ttf", "application/x-font-opentype", "application/octet-stream"))
                }
                suppressNextAutoPipBriefly()
                userFontImportLauncher.launch(intent)
            } catch (_: Exception) {
                pendingThemeRebuildCallback = null
                Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show()
            }
        })
        if (hasUserFont) {
            btnImportRow.addView(makeFontBtn("清除本地字体", 0.9f) {
                userFontFile.delete()
                ConsoleThemePalette.clearUserFontCache()
                val ed = prefs.edit().remove(KEY_USER_FONT_NAME)
                if (prefs.getString(KEY_USER_FONT_STYLE, "") == "custom") ed.remove(KEY_USER_FONT_STYLE)
                ed.apply()
                fontDlg?.dismiss()
                Toast.makeText(this, "已清除本地字体", Toast.LENGTH_SHORT).show()
                onChanged()
            })
        }
        root.addView(btnImportRow)

        val swGlobal = SwitchCompat(themedCtx).apply {
            text = "覆盖所有外观预设的字体"
            isChecked = prefs.getBoolean(KEY_USER_FONT_GLOBAL, true)
            textSize = 13f
            setPadding(dp(2), dp(2), dp(2), dp(8))
        }
        root.addView(swGlobal)

        val presets = mutableListOf(
            "" to "跟随外观默认",
            "sans" to "黑体 Sans（清晰默认）",
            "rounded" to "圆润可爱体 Rounded",
            "casual" to "随性手写体 Casual",
            "cursive" to "手写花体 Cursive",
            "serif" to "书卷宋体 Serif",
            "kai" to "毛笔楷体 Kai",
            "mono" to "等宽代码 / 像素 Mono",
            "condensed" to "窄体杂志 Condensed",
            "thin" to "纤细极简 Thin",
            "light" to "轻盈清透 Light",
            "medium" to "雅致中粗 Medium",
            "black" to "粗黑海报 Black",
            "smallcaps" to "复古铭文 SmallCaps"
        )
        if (hasUserFont) presets.add(1, "custom" to "本地字体：$userFontName")

        val scroll = ScrollView(themedCtx).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (resources.displayMetrics.heightPixels * 0.36f).toInt().coerceAtLeast(dp(180)))
        }
        val listWrap = LinearLayout(themedCtx).apply { orientation = LinearLayout.VERTICAL }
        val userTf = ConsoleThemePalette.loadUserFontTypeface(this)
        val itemViews = mutableListOf<Pair<String, TextView>>()
        fun refreshFontItems() {
            itemViews.forEach { (key, tv) ->
                val sel = key == selectedStyle
                tv.background = palette.roundedCard(
                    fillColor = if (sel) palette.surfaceTileActive else palette.surfaceTile,
                    strokeColor = if (sel) palette.borderActive else palette.borderSubtle,
                    strokePx = dp(1),
                    radiusPx = dpF(9),
                    density = density
                )
                tv.setTextColor(if (sel) palette.accent else palette.textPrimary)
            }
        }
        presets.forEach { (key, label) ->
            val tv = TextView(themedCtx).apply {
                text = "$label   Aa123"
                textSize = 13f
                setPadding(dp(12), dp(9), dp(12), dp(9))
                typeface = if (key.isEmpty()) palette.fontFamilyTypeface() else ConsoleThemePalette.resolveTypeface(key, userTf)
                layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(6)
                }
                setOnClickListener {
                    selectedStyle = key
                    refreshFontItems()
                }
            }
            itemViews.add(key to tv)
            listWrap.addView(tv)
        }
        refreshFontItems()
        scroll.addView(listWrap)
        root.addView(scroll)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("字体设置")
            .setView(root)
            .setPositiveButton("应用") { _, _ ->
                prefs.edit()
                    .putString(KEY_USER_FONT_STYLE, selectedStyle)
                    .putBoolean(KEY_USER_FONT_GLOBAL, swGlobal.isChecked)
                    .apply()
                onChanged()
            }
            .setNegativeButton("取消", null)
            .create()
        fontDlg = dlg
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showCustomColorsDialog(onChanged: () -> Unit) {
        if (isFinishing || isDestroyed) return
        activeSubConsoleDialog?.dismiss()
        val themedCtx = getThemedDialogContext()
        val density = resources.displayMetrics.density

        data class ColorSlot(val key: String, val label: String)
        val slots = listOf(
            ColorSlot("surfaceBase", "背景"),
            ColorSlot("surfaceTile", "卡片"),
            ColorSlot("surfaceTileActive", "卡片激活"),
            ColorSlot("surfacePill", "胶囊"),
            ColorSlot("surfacePillActive", "胶囊激活"),
            ColorSlot("surfaceInput", "输入底"),
            ColorSlot("borderSubtle", "边框"),
            ColorSlot("borderActive", "选中边框"),
            ColorSlot("divider", "分隔线"),
            ColorSlot("accent", "强调色"),
            ColorSlot("textPrimary", "主文字"),
            ColorSlot("textSecondary", "次文字"),
            ColorSlot("statusOn", "开启态"),
            ColorSlot("statusOff", "关闭态"),
            ColorSlot("btnPrimaryBg", "主按钮底"),
            ColorSlot("btnPrimaryText", "主按钮字")
        )

        fun valueForKey(pal: ConsoleThemePalette, key: String): Int = when (key) {
            "surfaceBase" -> pal.surfaceBase
            "surfaceTile" -> pal.surfaceTile
            "surfaceTileActive" -> pal.surfaceTileActive
            "surfacePill" -> pal.surfacePill
            "surfacePillActive" -> pal.surfacePillActive
            "surfaceInput" -> pal.surfaceInput
            "borderSubtle" -> pal.borderSubtle
            "borderActive" -> pal.borderActive
            "divider" -> pal.divider
            "accent" -> pal.accent
            "textPrimary" -> pal.textPrimary
            "textSecondary" -> pal.textSecondary
            "statusOn" -> pal.statusOn
            "statusOff" -> pal.statusOff
            "btnPrimaryBg" -> pal.btnPrimaryBg
            "btnPrimaryText" -> pal.btnPrimaryText
            else -> pal.accent
        }

        val currentPal = getCurrentConsolePalette()
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(6))
        }
        val scrollWrap = ScrollView(themedCtx).apply {
            isVerticalScrollBarEnabled = false
            addView(container)
        }

        var dirty = false
        val rowRefreshers = mutableListOf<() -> Unit>()
        for (slot in slots) {
            val row = LinearLayout(themedCtx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setPadding(dp(10), dp(9), dp(10), dp(9))
                background = currentPal.pillCard(
                    fillColor = currentPal.surfaceTile,
                    strokeColor = currentPal.borderSubtle,
                    strokePx = dp(1),
                    radiusPx = dpF(10),
                    density = density
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = dp(7)
                }
            }
            val swatch = View(themedCtx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(22), dp(22)).apply {
                    marginEnd = dp(10)
                }
            }
            val tvLabel = TextView(themedCtx).apply {
                text = slot.label
                textSize = 13.5f
                setTextColor(currentPal.textPrimary)
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val tvHex = TextView(themedCtx).apply {
                textSize = 12f
                typeface = Typeface.MONOSPACE
                setTextColor(currentPal.textSecondary)
            }
            val refreshRow = {
                val pNow = getCurrentConsolePalette()
                val c = valueForKey(pNow, slot.key)
                swatch.background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dpF(4)
                    setColor(c)
                    setStroke(dp(1), pNow.borderActive)
                }
                tvHex.text = ConsoleThemePalette.formatHexColor(c)
            }
            refreshRow()
            rowRefreshers.add(refreshRow)

            row.addView(swatch)
            row.addView(tvLabel)
            row.addView(tvHex)
            row.setOnClickListener {
                showSingleColorEditorDialog(slot.label, valueForKey(getCurrentConsolePalette(), slot.key)) { hex ->
                    val obj = getCustomColorsJson() ?: JSONObject()
                    obj.put(slot.key, hex)
                    prefs.edit().putString(KEY_CUSTOM_COLORS_JSON, obj.toString()).apply()
                    dirty = true
                    rowRefreshers.forEach { it() }
                }
            }
            container.addView(row)
        }

        val dlg = newThemedAlertDialogBuilder()
            .setTitle("颜色自定义")
            .setView(scrollWrap)
            .setNeutralButton("恢复默认") { _, _ ->
                prefs.edit().remove(KEY_CUSTOM_COLORS_JSON).apply()
                dirty = true
            }
            .setPositiveButton("完成", null)
            .create()
        dlg.setOnShowListener { styleDialogButtonsToPreventMisalignment(dlg) }
        dlg.setOnDismissListener {
            if (activeSubConsoleDialog === dlg) activeSubConsoleDialog = null
            if (dirty) onChanged()
        }
        activeSubConsoleDialog = dlg
        dlg.show()
    }

    private fun showSingleColorEditorDialog(
        label: String,
        currentColor: Int,
        onSaveHex: (String) -> Unit
    ) {
        if (isFinishing || isDestroyed) return
        val themedCtx = getThemedDialogContext()
        val presets = intArrayOf(
            0xFF14161A.toInt(), 0xFF20242C.toInt(), 0xFFF2ECE1.toInt(),
            0xFFDCE6F0.toInt(), 0xFF7E9BB0.toInt(), 0xFFA63D32.toInt(),
            0xFFE59F67.toInt(), 0xFF58A67D.toInt(), 0xFF8C7AE6.toInt(),
            0xFFE5E9EF.toInt()
        )
        val container = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), dp(6))
        }
        val topRow = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val preview = View(themedCtx).apply {
            layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply {
                marginEnd = dp(12)
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpF(6)
                setColor(currentColor)
                setStroke(dp(1), 0x66888888)
            }
        }
        val etHex = EditText(themedCtx).apply {
            setText(ConsoleThemePalette.formatHexColor(currentColor))
            hint = "#RRGGBB"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            maxLines = 1
            isSingleLine = true
            typeface = Typeface.MONOSPACE
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        topRow.addView(preview)
        topRow.addView(etHex)
        container.addView(topRow)

        val swatchRow1 = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, dp(4))
        }
        val swatchRow2 = LinearLayout(themedCtx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(4))
        }
        presets.forEachIndexed { idx, col ->
            val dot = View(themedCtx).apply {
                layoutParams = LinearLayout.LayoutParams(dp(28), dp(28)).apply {
                    marginEnd = dp(10)
                }
                isClickable = true
                isFocusable = true
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dpF(6)
                    setColor(col)
                    setStroke(dp(1), 0x55888888)
                }
                setOnClickListener {
                    etHex.setText(ConsoleThemePalette.formatHexColor(col))
                    etHex.setSelection(etHex.text.length)
                    preview.background = GradientDrawable().apply {
                        shape = GradientDrawable.RECTANGLE
                        cornerRadius = dpF(6)
                        setColor(col)
                        setStroke(dp(1), 0x66888888)
                    }
                }
            }
            if (idx < 5) swatchRow1.addView(dot) else swatchRow2.addView(dot)
        }
        container.addView(swatchRow1)
        container.addView(swatchRow2)

        val dlg = newThemedAlertDialogBuilder()
            .setTitle(label)
            .setView(container)
            .setNegativeButton("取消", null)
            .setPositiveButton("应用", null)
            .create()
        dlg.setOnShowListener {
            styleDialogButtonsToPreventMisalignment(dlg)
            dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = ConsoleThemePalette.parseHexColor(etHex.text?.toString())
                if (parsed == null) {
                    Toast.makeText(this, "请输入有效色值（如 #4A697D）", Toast.LENGTH_SHORT).show()
                } else {
                    onSaveHex(ConsoleThemePalette.formatHexColor(parsed))
                    dlg.dismiss()
                }
            }
        }
        dlg.show()
    }

    private fun setupPasteAssistBar() {
        pasteAssistBar.background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpF(17)
            setColor(0xE81C2027.toInt())
            setStroke(dp(1), 0x4DFFFFFF)
        }
        btnPasteToFocused.setOnClickListener {
            mainHandler.removeCallbacks(hidePasteBarRunnable)
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clipText = try {
                val clip = cm?.primaryClip
                if (clip != null && clip.itemCount > 0) {
                    clip.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
                } else {
                    ""
                }
            } catch (_: Exception) {
                ""
            }
            if (clipText.isEmpty()) {
                Toast.makeText(this, "剪贴板为空", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!mainWebViewDestroyed) {
                val quoted = JSONObject.quote(clipText)
                webView.evaluateJavascript(
                    "window.__stPasteIntoFocusedPassword && window.__stPasteIntoFocusedPassword($quoted);"
                ) { res ->
                    if (res == "true") {
                        Toast.makeText(this, "已粘贴", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "未找到已聚焦的输入框", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
        btnToggleNormalIme.setOnClickListener {
            mainHandler.removeCallbacks(hidePasteBarRunnable)
            if (!mainWebViewDestroyed) {
                webView.evaluateJavascript(
                    "window.__stToggleFocusedPasswordKeyboard && window.__stToggleFocusedPasswordKeyboard();"
                ) { res ->
                    val mode = res?.trim('"').orEmpty()
                    if (mode == "soft") {
                        btnToggleNormalIme.text = "原键盘"
                        Toast.makeText(this, "已切换为普通键盘（可正常粘贴）", Toast.LENGTH_SHORT).show()
                    } else if (mode == "native") {
                        btnToggleNormalIme.text = "普通键盘"
                    }
                }
            }
        }
    }

    /**
     * 供 WebView 聚焦 password 输入框时唤起原生粘贴与键盘切换辅助条
     */
    inner class PasteAssistBridge {
        @JavascriptInterface
        fun onPasswordFocus(isSoftMode: Boolean) {
            runOnUiThread {
                if (isFinishing || isDestroyed || isInPipModeNow()) return@runOnUiThread
                mainHandler.removeCallbacks(hidePasteBarRunnable)
                btnToggleNormalIme.text = if (isSoftMode) "原键盘" else "普通键盘"
                pasteAssistBar.visibility = View.VISIBLE
            }
        }

        @JavascriptInterface
        fun onPasswordBlur() {
            runOnUiThread {
                mainHandler.removeCallbacks(hidePasteBarRunnable)
                mainHandler.postDelayed(hidePasteBarRunnable, 220L)
            }
        }
    }

    private fun injectPasteAssistScript() {
        val js = """
            (function() {
                if (window.__stPasteAssistHooked) return;
                window.__stPasteAssistHooked = true;
                window.__stLastPwdEl = null;
                window.__stSwitchingPwdType = false;

                function isPwdInput(el) {
                    if (!el || el.tagName !== 'INPUT') return false;
                    var t = (el.type || '').toLowerCase();
                    return t === 'password' || el.getAttribute('data-st-soft-pwd') === '1';
                }

                function bindDocListeners(doc) {
                    if (!doc || doc.__stPasteDocBound) return;
                    doc.__stPasteDocBound = true;
                    doc.addEventListener('focusin', function(e) {
                        var el = e.target;
                        if (el && el.tagName === 'IFRAME') {
                            try { bindDocListeners(el.contentDocument); } catch (err) {}
                            return;
                        }
                        if (isPwdInput(el)) {
                            window.__stLastPwdEl = el;
                            var isSoft = el.getAttribute('data-st-soft-pwd') === '1';
                            try {
                                if (window.STPasteBridge) window.STPasteBridge.onPasswordFocus(isSoft);
                            } catch (err) {}
                        }
                    }, true);

                    doc.addEventListener('focusout', function(e) {
                        if (window.__stSwitchingPwdType) return;
                        if (isPwdInput(e.target)) {
                            try {
                                if (window.STPasteBridge) window.STPasteBridge.onPasswordBlur();
                            } catch (err) {}
                        }
                    }, true);

                    try {
                        var frames = doc.getElementsByTagName('iframe');
                        for (var i = 0; i < frames.length; i++) {
                            (function(f) {
                                try { bindDocListeners(f.contentDocument); } catch (err) {}
                                f.addEventListener('load', function() {
                                    try { bindDocListeners(f.contentDocument); } catch (err) {}
                                });
                            })(frames[i]);
                        }
                    } catch (err) {}
                }

                window.__stPasteIntoFocusedPassword = function(val) {
                    var el = window.__stLastPwdEl;
                    if (!el || !el.isConnected) {
                        if (isPwdInput(document.activeElement)) {
                            el = document.activeElement;
                            window.__stLastPwdEl = el;
                        } else {
                            return false;
                        }
                    }
                    try {
                        var win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                        var setter = Object.getOwnPropertyDescriptor(win.HTMLInputElement.prototype, 'value');
                        if (setter && setter.set) {
                            setter.set.call(el, String(val));
                        } else {
                            el.value = String(val);
                        }
                        el.dispatchEvent(new win.Event('input', { bubbles: true }));
                        el.dispatchEvent(new win.Event('change', { bubbles: true }));
                        el.focus();
                        return true;
                    } catch (e) {
                        return false;
                    }
                };

                window.__stToggleFocusedPasswordKeyboard = function() {
                    var el = window.__stLastPwdEl;
                    if (!el || !el.isConnected) return '';
                    var win = (el.ownerDocument && el.ownerDocument.defaultView) || window;
                    window.__stSwitchingPwdType = true;
                    var mode = '';
                    try {
                        if ((el.type || '').toLowerCase() === 'password') {
                            el.setAttribute('data-st-soft-pwd', '1');
                            el.setAttribute('autocomplete', 'off');
                            el.setAttribute('autocorrect', 'off');
                            el.setAttribute('autocapitalize', 'off');
                            el.spellcheck = false;
                            el.style.webkitTextSecurity = 'disc';
                            el.type = 'text';
                            mode = 'soft';
                        } else if (el.getAttribute('data-st-soft-pwd') === '1') {
                            el.removeAttribute('data-st-soft-pwd');
                            el.style.webkitTextSecurity = '';
                            el.type = 'password';
                            mode = 'native';
                        }
                        el.blur();
                        win.setTimeout(function() {
                            try { el.focus(); } catch (e) {}
                            window.__stSwitchingPwdType = false;
                        }, 60);
                    } catch (e) {
                        window.__stSwitchingPwdType = false;
                    }
                    return mode;
                };

                bindDocListeners(document);

                // 兼容动态插入的同源 iframe（如点击扩展图标后才挂载的弹窗）：首次点入时自动补绑
                window.addEventListener('blur', function() {
                    var ae = document.activeElement;
                    if (ae && ae.tagName === 'IFRAME') {
                        try {
                            var idoc = ae.contentDocument;
                            if (idoc && !idoc.__stPasteDocBound) {
                                bindDocListeners(idoc);
                                var iae = idoc.activeElement;
                                if (isPwdInput(iae)) {
                                    window.__stLastPwdEl = iae;
                                    if (window.STPasteBridge) {
                                        window.STPasteBridge.onPasswordFocus(iae.getAttribute('data-st-soft-pwd') === '1');
                                    }
                                }
                            }
                        } catch (err) {}
                    }
                });
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    private fun injectPerformanceModeScript(enabled: Boolean) {
        // 移除通配符 *、伪过渡与 content-visibility: auto（在 Android WebView 上会触发大规模样式重算与滚动抖动），
        // 仅精准剥离高耗 GPU 的 backdrop-filter 模糊、消息阴影与离屏历史消息动画。
        val css = """
            #top-bar, #send_form, #form_sheld, .drawer-content, .popup, .mes, .mes_block, #left-nav-panel, #right-nav-panel {
                backdrop-filter: none !important;
                -webkit-backdrop-filter: none !important;
            }
            #chat {
                overscroll-behavior-y: contain !important;
            }
            #chat > .mes {
                box-shadow: none !important;
                text-shadow: none !important;
            }
            #chat > .mes:not(:nth-last-child(-n+6)) * {
                animation: none !important;
            }
        """.trimIndent()
        val js = if (enabled) {
            val quotedCss = JSONObject.quote(css)
            """
                (function() {
                    var id = '__st_perf_mode_style';
                    var el = document.getElementById(id);
                    if (!el) {
                        el = document.createElement('style');
                        el.id = id;
                        (document.head || document.documentElement).appendChild(el);
                    }
                    var psEl = document.getElementById('__st_power_saver_style');
                    if (psEl && psEl.parentNode) psEl.parentNode.removeChild(psEl);
                    window.__stPowerSaverActive = false;
                    el.textContent = $quotedCss;
                    window.__stPerfModeActive = true;
                    if (!window.__stOptimizePerfImages) {
                        window.__stOptimizePerfImages = function() {
                            try {
                                var msgs = document.querySelectorAll('#chat > .mes');
                                var keep = window.__stPowerSaverActive ? 2 : 4;
                                var cutoff = Math.max(0, msgs.length - keep);
                                for (var i = 0; i < msgs.length; i++) {
                                    var imgs = msgs[i].getElementsByTagName('img');
                                    var isOld = i < cutoff;
                                    for (var j = 0; j < imgs.length; j++) {
                                        var img = imgs[j];
                                        if (img.decoding !== 'async') img.decoding = 'async';
                                        if (isOld && img.getAttribute('loading') !== 'lazy') {
                                            img.setAttribute('loading', 'lazy');
                                        }
                                    }
                                }
                            } catch (e) {}
                        };
                    }
                    window.__stOptimizePerfImages();
                })();
            """.trimIndent()
        } else {
            """
                (function() {
                    window.__stPerfModeActive = false;
                    var el = document.getElementById('__st_perf_mode_style');
                    if (el && el.parentNode) el.parentNode.removeChild(el);
                })();
            """.trimIndent()
        }
        try {
            webView.evaluateJavascript(js, null)
        } catch (_: Exception) {
        }
    }

    private fun injectPowerSaverModeScript(enabled: Boolean) {
        val css = """
            #top-bar, #send_form, #form_sheld, .drawer-content, .popup, .mes, .mes_block, #left-nav-panel, #right-nav-panel {
                backdrop-filter: none !important;
                -webkit-backdrop-filter: none !important;
            }
            #chat {
                overscroll-behavior-y: contain !important;
            }
            #chat > .mes {
                box-shadow: none !important;
                text-shadow: none !important;
            }
            #chat > .mes:not(:nth-last-child(-n+3)) * {
                animation: none !important;
                transition: none !important;
            }
            #bg1, #bg_custom, #movingDivs, .mes_avatar {
                animation-play-state: paused !important;
            }
        """.trimIndent()
        val js = if (enabled) {
            val quotedCss = JSONObject.quote(css)
            """
                (function() {
                    var perfEl = document.getElementById('__st_perf_mode_style');
                    if (perfEl && perfEl.parentNode) perfEl.parentNode.removeChild(perfEl);
                    window.__stPerfModeActive = false;
                    var id = '__st_power_saver_style';
                    var el = document.getElementById(id);
                    if (!el) {
                        el = document.createElement('style');
                        el.id = id;
                        (document.head || document.documentElement).appendChild(el);
                    }
                    el.textContent = $quotedCss;
                    window.__stPowerSaverActive = true;
                    if (!window.__stOptimizePerfImages) {
                        window.__stOptimizePerfImages = function() {
                            try {
                                var msgs = document.querySelectorAll('#chat > .mes');
                                var keep = window.__stPowerSaverActive ? 2 : 4;
                                var cutoff = Math.max(0, msgs.length - keep);
                                for (var i = 0; i < msgs.length; i++) {
                                    var imgs = msgs[i].getElementsByTagName('img');
                                    var isOld = i < cutoff;
                                    for (var j = 0; j < imgs.length; j++) {
                                        var img = imgs[j];
                                        if (img.decoding !== 'async') img.decoding = 'async';
                                        if (isOld && img.getAttribute('loading') !== 'lazy') {
                                            img.setAttribute('loading', 'lazy');
                                        }
                                    }
                                }
                            } catch (e) {}
                        };
                    }
                    window.__stOptimizePerfImages();
                })();
            """.trimIndent()
        } else {
            """
                (function() {
                    window.__stPowerSaverActive = false;
                    var el = document.getElementById('__st_power_saver_style');
                    if (el && el.parentNode) el.parentNode.removeChild(el);
                })();
            """.trimIndent()
        }
        try {
            webView.evaluateJavascript(js, null)
        } catch (_: Exception) {
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyDisplayRefreshRate()
    }

    private fun resolveChannelIdForMode(mode: Int, vibrate: Boolean): String {
        return when (mode) {
            NOTIFY_MODE_BANNER_SOUND -> if (vibrate) CHANNEL_REPLY_SOUND_VIB else CHANNEL_REPLY_SOUND_NOVIB
            NOTIFY_MODE_BANNER_SILENT -> if (vibrate) CHANNEL_REPLY_BANNER_VIB else CHANNEL_REPLY_BANNER_NOVIB
            else -> CHANNEL_REPLY_STATUS
        }
    }

    private fun ensureReplyNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val soundAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val defs = listOf(
                Triple(CHANNEL_REPLY_SOUND_VIB, "AI 回复完成 (横幅+提示音+震动)", NotificationManager.IMPORTANCE_HIGH),
                Triple(CHANNEL_REPLY_SOUND_NOVIB, "AI 回复完成 (横幅+提示音)", NotificationManager.IMPORTANCE_HIGH),
                Triple(CHANNEL_REPLY_BANNER_VIB, "AI 回复完成 (静音横幅+震动)", NotificationManager.IMPORTANCE_HIGH),
                Triple(CHANNEL_REPLY_BANNER_NOVIB, "AI 回复完成 (静音横幅)", NotificationManager.IMPORTANCE_HIGH),
                Triple(CHANNEL_REPLY_STATUS, "AI 回复完成 (状态栏静默)", NotificationManager.IMPORTANCE_LOW)
            )

            for ((id, name, importance) in defs) {
                val withSound = id == CHANNEL_REPLY_SOUND_VIB || id == CHANNEL_REPLY_SOUND_NOVIB
                val withVibrate = id == CHANNEL_REPLY_SOUND_VIB || id == CHANNEL_REPLY_BANNER_VIB
                val channel = NotificationChannel(id, name, importance).apply {
                    description = "切到后台时，酒馆 AI 消息生成完毕后的提醒方式"
                    if (withSound) {
                        setSound(defaultSound, soundAttrs)
                    } else {
                        setSound(null, null)
                    }
                    enableVibration(withVibrate)
                    if (withVibrate) {
                        vibrationPattern = REPLY_VIBRATE_PATTERN
                    } else {
                        vibrationPattern = longArrayOf(0L)
                    }
                    enableLights(importance == NotificationManager.IMPORTANCE_HIGH)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun triggerReplyVibration(isPreview: Boolean = false) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (isPreview) {
                    VibrationEffect.createOneShot(110L, VibrationEffect.DEFAULT_AMPLITUDE)
                } else {
                    VibrationEffect.createWaveform(REPLY_VIBRATE_PATTERN, -1)
                }
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                if (isPreview) {
                    vibrator.vibrate(110L)
                } else {
                    vibrator.vibrate(REPLY_VIBRATE_PATTERN, -1)
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * 按用户设置的提醒通知方式与震动开关推送后台 AI 回复完成提醒（不把聊天正文暴露在锁屏上，点击直接切回酒馆）
     */
    private fun showBackgroundReplyNotification(characterName: String?) {
        val mode = getReplyNotifyMode()
        val vibrate = isReplyVibrateEnabled()

        // 模式 3：仅震动提示，不向通知栏发任何消息（不依赖通知权限）
        if (mode == NOTIFY_MODE_VIBRATE_ONLY) {
            triggerReplyVibration(isPreview = false)
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                // 若未授予通知权限但开启了震动，至少仍通过震动提醒用户
                if (vibrate) {
                    triggerReplyVibration(isPreview = false)
                }
                return
            }
        }

        ensureReplyNotificationChannels()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = resolveChannelIdForMode(mode, vibrate)
        val channelBlocked = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE
        if (!manager.areNotificationsEnabled() || channelBlocked) {
            if (vibrate) {
                triggerReplyVibration(isPreview = false)
            }
            return
        }

        val openIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            REPLY_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val cleanName = characterName?.trim().orEmpty()
        val title = if (cleanName.isNotEmpty()) {
            "「$cleanName」已回复"
        } else {
            "SillyTavern AI 已回复"
        }

        val builder = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle(title)
            .setContentText("消息已生成完毕，点击返回酒馆查看")
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(
                if (mode == NOTIFY_MODE_STATUS_BAR) {
                    NotificationCompat.PRIORITY_LOW
                } else {
                    NotificationCompat.PRIORITY_HIGH
                }
            )

        if (mode == NOTIFY_MODE_BANNER_SOUND) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        } else {
            builder.setSound(null)
        }

        if (vibrate && mode != NOTIFY_MODE_STATUS_BAR) {
            builder.setVibrate(REPLY_VIBRATE_PATTERN)
        } else {
            builder.setVibrate(longArrayOf(0L))
        }

        try {
            manager.notify(REPLY_NOTIFICATION_ID, builder.build())
        } catch (_: Exception) {
        }

        // Android 8+ 对 IMPORTANCE_LOW（仅状态栏静默图标）渠道会屏蔽通知震动；若用户开启了震动，则手动补发震动
        if (vibrate && mode == NOTIFY_MODE_STATUS_BAR) {
            triggerReplyVibration(isPreview = false)
        }
    }

    private fun cancelBackgroundReplyNotification() {
        try {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.cancel(REPLY_NOTIFICATION_ID)
        } catch (_: Exception) {
        }
    }

    /**
     * 注入后台防冻结渲染垫片 + SillyTavern 原生事件与低开销生成状态监听器：
     * 1. 优先挂载 SillyTavern.getContext().eventSource（零 DOM 轮询开销，精确捕获新回复、重生成、续写与群聊）；
     * 2. 移除全局 document.body 属性监听与 getBoundingClientRect() 强制同步回流，彻底消除长对话打字/滑动卡顿；
     * 3. 后台完成时同步立即回调原生，不经会被 Chromium 节流的 JS setTimeout；并暴露 __stBgWatchdogCheck 供原生巡检兜底。
     */
    private fun injectReplyNotifyScript() {
        val initBgJs = if (isActivityResumed) "false" else "true"
        val js = """
            (function() {
                if (typeof window.__stInBackground === 'undefined') {
                    window.__stInBackground = $initBgJs;
                }

                // 1. 后台 requestAnimationFrame 保活垫片：防止切后台后流式渲染与状态结束被冻结到切回前台才执行
                if (!window.__stRafPatched && typeof window.requestAnimationFrame === 'function') {
                    window.__stRafPatched = true;
                    var origRaf = window.requestAnimationFrame.bind(window);
                    var origCancelRaf = (window.cancelAnimationFrame || function() {}).bind(window);
                    var pendingNativeRaf = {};
                    var pendingTimerRaf = {};
                    var migratedNativeTimers = {};
                    var nextSyntheticId = -1;

                    function isInBgNow() {
                        return !!(window.__stInBackground || document.hidden);
                    }

                    function flushPendingNativeRafToTimers() {
                        var keys = Object.keys(pendingNativeRaf);
                        for (var i = 0; i < keys.length; i++) {
                            (function(nativeId) {
                                var cb = pendingNativeRaf[nativeId];
                                if (!cb) return;
                                delete pendingNativeRaf[nativeId];
                                try { origCancelRaf(nativeId); } catch (e) {}
                                migratedNativeTimers[nativeId] = setTimeout(function() {
                                    delete migratedNativeTimers[nativeId];
                                    try { cb(Date.now()); } catch (err) {}
                                }, 16);
                            })(keys[i]);
                        }
                    }

                    window.__stEnterBackground = function() {
                        window.__stInBackground = true;
                        flushPendingNativeRafToTimers();
                        if (window.__stSyncBgTransition) window.__stSyncBgTransition();
                    };

                    window.__stEnterForeground = function() {
                        window.__stInBackground = false;
                    };

                    document.addEventListener('visibilitychange', function() {
                        if (document.hidden) {
                            window.__stEnterBackground();
                        } else {
                            window.__stEnterForeground();
                        }
                    }, true);

                    window.requestAnimationFrame = function(callback) {
                        if (typeof callback !== 'function') {
                            return origRaf(callback);
                        }
                        if (isInBgNow()) {
                            var sid = nextSyntheticId--;
                            pendingTimerRaf[sid] = setTimeout(function() {
                                delete pendingTimerRaf[sid];
                                try { callback(Date.now()); } catch (err) {}
                            }, 16);
                            return sid;
                        }
                        // 前台空闲时直接零开销透传原生 rAF，避免每帧分配闭包与写删哈希表导致卡顿
                        if (!window.__stTrackRaf) {
                            return origRaf(callback);
                        }
                        var nativeId = origRaf(function(ts) {
                            delete pendingNativeRaf[nativeId];
                            callback(ts);
                        });
                        pendingNativeRaf[nativeId] = callback;
                        return nativeId;
                    };

                    window.cancelAnimationFrame = function(id) {
                        if (typeof id === 'number' && id < 0) {
                            if (pendingTimerRaf[id]) {
                                clearTimeout(pendingTimerRaf[id]);
                                delete pendingTimerRaf[id];
                            }
                            return;
                        }
                        if (pendingNativeRaf[id]) {
                            delete pendingNativeRaf[id];
                        }
                        if (migratedNativeTimers[id]) {
                            clearTimeout(migratedNativeTimers[id]);
                            delete migratedNativeTimers[id];
                        }
                        try { origCancelRaf(id); } catch (e) {}
                    };

                    if (isInBgNow()) {
                        flushPendingNativeRafToTimers();
                    }
                }

                if (window.__stReplyNotifyHooked) return;
                window.__stReplyNotifyHooked = true;

                var bootTime = Date.now();
                var wasGenerating = false;
                var eventGenActive = false;
                var userAbortedAt = 0;
                var activeGenFetches = 0;
                var streamStartedAt = 0;
                var checkTimer = null;
                var lastNotifiedKey = '';
                var baselineInitialized = false;
                var lastGeneratingSent = null;
                var eventSourceHooked = false;
                var obsBound = false;
                var domCheckCount = 0;

                function isUserAbortedActive() {
                    if (!userAbortedAt) return false;
                    if (Date.now() - userAbortedAt > 4000) {
                        userAbortedAt = 0;
                        return false;
                    }
                    return true;
                }

                function inBackground() {
                    return !!(window.__stInBackground || document.hidden);
                }

                function notifyNativeGenerating(flag) {
                    window.__stTrackRaf = !!flag;
                    if (lastGeneratingSent === flag) return;
                    lastGeneratingSent = flag;
                    try {
                        if (window.STReplyNotifyBridge && window.STReplyNotifyBridge.onGenerationStateChanged) {
                            window.STReplyNotifyBridge.onGenerationStateChanged(!!flag);
                        }
                    } catch (e) {}
                }

                // 零回流可见性判断：严禁在热路径调用 getBoundingClientRect()；前台不调用 getComputedStyle() 避免强制重算
                function isStopButtonActive(stopBtn) {
                    if (!stopBtn) return false;
                    if (stopBtn.classList && stopBtn.classList.contains('displayNone')) return false;
                    var inlineDisplay = stopBtn.style ? stopBtn.style.display : '';
                    if (inlineDisplay === 'none') return false;
                    if (inlineDisplay && inlineDisplay !== 'none') return true;
                    if (!inBackground()) return false;
                    try {
                        var cs = window.getComputedStyle(stopBtn);
                        return !!(cs && cs.display !== 'none' && cs.visibility !== 'hidden');
                    } catch (e) {
                        return false;
                    }
                }

                function isGeneratingNow() {
                    if (eventGenActive) return true;
                    if (!document.getElementById('chat')) return false;
                    var stopBtn = document.getElementById('mes_stop');
                    if (stopBtn && isStopButtonActive(stopBtn)) return true;
                    if (document.body && document.body.classList.contains('generating')) return true;
                    var sendForm = document.getElementById('send_form');
                    if (sendForm && sendForm.classList.contains('generating')) return true;
                    var sendBtn = document.getElementById('send_but');
                    if (stopBtn && sendBtn && sendBtn.classList.contains('displayNone')) return true;
                    return false;
                }

                function getLastAiMessageInfo() {
                    var chat = document.getElementById('chat');
                    if (!chat) return null;
                    // O(1) 反向遍历末尾兄弟节点，替代 querySelectorAll 全楼扫描
                    var last = chat.lastElementChild;
                    var steps = 0;
                    while (last && steps < 25) {
                        if (last.getAttribute && last.getAttribute('is_user') === 'false' && last.classList && last.classList.contains('mes')) {
                            break;
                        }
                        last = last.previousElementSibling;
                        steps++;
                    }
                    if (!last || !last.getAttribute || last.getAttribute('is_user') !== 'false') return null;
                    var mesIdAttr = last.getAttribute('mesid');
                    var mesId = mesIdAttr !== null ? parseInt(mesIdAttr, 10) : -1;
                    var swipeId = last.getAttribute('swipeid') || '0';
                    var nameEl = last.querySelector('.name_text, .ch_name');
                    var chName = nameEl ? (nameEl.textContent || '').trim() : '';
                    var textEl = last.querySelector('.mes_text');
                    var textLen = textEl ? (textEl.textContent || '').length : 0;
                    return {
                        mesId: isNaN(mesId) ? -1 : mesId,
                        swipeId: swipeId,
                        chName: chName,
                        textLen: textLen,
                        sig: (isNaN(mesId) ? -1 : mesId) + '|' + swipeId + '|' + textLen
                    };
                }

                function syncBaselineFromDom() {
                    var chat = document.getElementById('chat');
                    if (!chat) return;
                    var info = getLastAiMessageInfo();
                    lastNotifiedKey = info ? info.sig : '';
                    baselineInitialized = true;
                }

                function emitReplyFinishedIfNeeded(forceFromEvent, fallbackName) {
                    if (!forceFromEvent && (isGeneratingNow() || activeGenFetches > 0)) return false;
                    if (isUserAbortedActive()) {
                        syncBaselineFromDom();
                        return false;
                    }
                    var info = getLastAiMessageInfo();
                    if (info && info.textLen > 0) {
                        if (!forceFromEvent && info.sig === lastNotifiedKey) return false;
                        if (forceFromEvent && info.sig === lastNotifiedKey && (Date.now() - bootTime < 3000)) return false;
                        lastNotifiedKey = info.sig;
                        baselineInitialized = true;
                        if (window.STReplyNotifyBridge) {
                            window.STReplyNotifyBridge.onReplyFinished(info.chName || fallbackName || '');
                        }
                        return true;
                    }
                    if (forceFromEvent && window.STReplyNotifyBridge) {
                        window.STReplyNotifyBridge.onReplyFinished(fallbackName || '');
                        return true;
                    }
                    return false;
                }

                function checkGenerationState(allowImmediateBgNotify) {
                    // SSE 流启动后 4s 若 DOM/eventSource 仍未接管，自动释放 activeGenFetches 防卡死
                    if (activeGenFetches > 0 && streamStartedAt > 0 && (Date.now() - streamStartedAt > 4000)) {
                        if (!isGeneratingNow()) {
                            activeGenFetches = 0;
                            streamStartedAt = 0;
                        }
                    }

                    var generating = isGeneratingNow() || activeGenFetches > 0;
                    notifyNativeGenerating(generating);

                    if (generating) {
                        if (!wasGenerating && userAbortedAt && (Date.now() - userAbortedAt > 600)) {
                            userAbortedAt = 0;
                        }
                        wasGenerating = true;
                        return;
                    }

                    if (wasGenerating && !generating) {
                        wasGenerating = false;
                        streamStartedAt = 0;
                        if (allowImmediateBgNotify || inBackground()) {
                            // 后台模式立即同步通知原生，绝不放在会被 Chromium 节流的 JS setTimeout 里
                            emitReplyFinishedIfNeeded(false, '');
                        } else {
                            syncBaselineFromDom();
                        }
                        userAbortedAt = 0;
                        return;
                    }

                    // 前台空闲时直接跳过全楼 DOM 基线计算，交由 MESSAGE_RECEIVED / CHAT_CHANGED / 切后台瞬间同步
                }

                function scheduleCheck() {
                    if (checkTimer) return;
                    if (inBackground() && wasGenerating) {
                        checkGenerationState(true);
                        return;
                    }
                    checkTimer = setTimeout(function() {
                        checkTimer = null;
                        checkGenerationState(false);
                    }, 180);
                }

                window.__stSyncBgTransition = function() {
                    tryHookSillyTavernEvents();
                    bindTargetedObservers();
                    var generating = isGeneratingNow() || activeGenFetches > 0;
                    if (generating) {
                        if (!userAbortedAt || Date.now() - userAbortedAt > 600) {
                            userAbortedAt = 0;
                        }
                        wasGenerating = true;
                    } else {
                        syncBaselineFromDom();
                    }
                    notifyNativeGenerating(generating);
                };

                // 供原生 Handler + WakeLock 定期唤醒调用，彻底突破 Chromium 后台定时器冻结
                window.__stBgWatchdogCheck = function() {
                    tryHookSillyTavernEvents();
                    bindTargetedObservers();
                    var generating = isGeneratingNow() || activeGenFetches > 0;
                    if (generating) {
                        if (!wasGenerating && userAbortedAt && (Date.now() - userAbortedAt > 600)) {
                            userAbortedAt = 0;
                        }
                        wasGenerating = true;
                        notifyNativeGenerating(true);
                        return;
                    }
                    notifyNativeGenerating(false);
                    if (wasGenerating) {
                        wasGenerating = false;
                        streamStartedAt = 0;
                        emitReplyFinishedIfNeeded(false, '');
                        userAbortedAt = 0;
                        return;
                    }
                    // 兜底：覆盖快速非流式回复、Swipe、重生成、续写（只要签名发生变化且非用户手动停止）
                    if (Date.now() - bootTime >= 3500 && !isUserAbortedActive()) {
                        if (!baselineInitialized) {
                            syncBaselineFromDom();
                        } else {
                            var info = getLastAiMessageInfo();
                            if (info && info.textLen > 0 && info.sig !== lastNotifiedKey) {
                                emitReplyFinishedIfNeeded(false, '');
                            }
                        }
                    }
                };

                // 2. 优先挂载 SillyTavern 原生 eventSource（精准、零 DOM 监听开销）
                function tryHookSillyTavernEvents() {
                    if (eventSourceHooked) return true;
                    try {
                        var st = window.SillyTavern;
                        if (!st || typeof st.getContext !== 'function') return false;
                        var ctx = st.getContext();
                        if (!ctx || !ctx.eventSource || !ctx.event_types) return false;
                        var es = ctx.eventSource;
                        var et = ctx.event_types;
                        eventSourceHooked = true;

                        if (et.GENERATION_STARTED) {
                            es.on(et.GENERATION_STARTED, function() {
                                userAbortedAt = 0;
                                eventGenActive = true;
                                wasGenerating = true;
                                notifyNativeGenerating(true);
                            });
                        }
                        if (et.GENERATION_STOPPED) {
                            es.on(et.GENERATION_STOPPED, function() {
                                userAbortedAt = Date.now();
                                eventGenActive = false;
                                activeGenFetches = 0;
                                wasGenerating = false;
                                notifyNativeGenerating(false);
                                syncBaselineFromDom();
                            });
                        }
                        if (et.GENERATION_ENDED) {
                            es.on(et.GENERATION_ENDED, function() {
                                eventGenActive = false;
                                activeGenFetches = 0;
                                wasGenerating = false;
                                notifyNativeGenerating(false);
                                if (inBackground()) {
                                    emitReplyFinishedIfNeeded(true, '');
                                } else {
                                    syncBaselineFromDom();
                                }
                                userAbortedAt = 0;
                            });
                        }
                        if (et.MESSAGE_RECEIVED) {
                            es.on(et.MESSAGE_RECEIVED, function() {
                                if (inBackground() && !isUserAbortedActive()) {
                                    emitReplyFinishedIfNeeded(false, '');
                                }
                            });
                        }
                        if (et.CHAT_CHANGED) {
                            es.on(et.CHAT_CHANGED, function() {
                                eventGenActive = false;
                                activeGenFetches = 0;
                                wasGenerating = false;
                                userAbortedAt = 0;
                                notifyNativeGenerating(false);
                                syncBaselineFromDom();
                            });
                        }
                        return true;
                    } catch (e) {
                        return false;
                    }
                }

                if (!tryHookSillyTavernEvents()) {
                    var hookRetries = 0;
                    var hookInterval = setInterval(function() {
                        hookRetries++;
                        if (tryHookSillyTavernEvents() || hookRetries >= 60) {
                            clearInterval(hookInterval);
                        }
                    }, 1000);
                }

                // 3. 轻量 fetch 生成请求兜底（正确区分 SSE 流式与非流式）
                if (!window.__stFetchNotifyPatched && typeof window.fetch === 'function') {
                    window.__stFetchNotifyPatched = true;
                    var origFetch = window.fetch.bind(window);
                    window.fetch = function(input, init) {
                        var urlStr = '';
                        try {
                            urlStr = typeof input === 'string' ? input : ((input && input.url) || '');
                        } catch (e) {}
                        var method = 'GET';
                        try {
                            method = ((init && init.method) || (input && input.method) || 'GET').toUpperCase();
                        } catch (e) {}

                        var isGenReq = method === 'POST' &&
                            document.getElementById('chat') &&
                            /\/generate\b|\/chat\/completions\b|\/completions\b|\/api\/backends\//i.test(urlStr);

                        if (!isGenReq) {
                            return origFetch.apply(window, arguments);
                        }

                        userAbortedAt = 0;
                        activeGenFetches++;
                        wasGenerating = true;
                        notifyNativeGenerating(true);

                        return origFetch.apply(window, arguments).then(function(res) {
                            var ct = '';
                            try { ct = (res && res.headers && res.headers.get('content-type')) || ''; } catch (e) {}
                            if (/event-stream/i.test(ct)) {
                                // SSE 流刚开始返回响应头，不要立刻判为生成结束，交由 eventSource/DOM/watchdog 跟进
                                streamStartedAt = Date.now();
                                if (activeGenFetches > 0) activeGenFetches--;
                            } else {
                                if (activeGenFetches > 0) activeGenFetches--;
                                scheduleCheck();
                            }
                            return res;
                        }, function(err) {
                            if (activeGenFetches > 0) activeGenFetches--;
                            scheduleCheck();
                            throw err;
                        });
                    };
                }

                syncBaselineFromDom();
                setTimeout(syncBaselineFromDom, 2500);

                // 4. 精准小范围 MutationObserver（彻底取消 document.body subtree attributes 监听，避免卡顿）
                function bindTargetedObservers() {
                    if (obsBound) return true;
                    var chat = document.getElementById('chat');
                    var stopBtn = document.getElementById('mes_stop');
                    if (!chat && !stopBtn) return false;
                    obsBound = true;

                    var targetObs = new MutationObserver(scheduleCheck);
                    if (stopBtn) {
                        targetObs.observe(stopBtn, { attributes: true, attributeFilter: ['style', 'class'] });
                    }
                    if (document.body) {
                        targetObs.observe(document.body, { attributes: true, attributeFilter: ['class'] });
                    }
                    var sendForm = document.getElementById('send_form');
                    if (sendForm) {
                        targetObs.observe(sendForm, { attributes: true, attributeFilter: ['class'] });
                    }
                    if (chat) {
                        var chatObs = new MutationObserver(function() {
                            if (inBackground() || wasGenerating || eventGenActive) {
                                scheduleCheck();
                            }
                        });
                        chatObs.observe(chat, { childList: true });
                    }
                    return true;
                }

                if (!bindTargetedObservers() && document.body) {
                    var bootObs = new MutationObserver(function() {
                        domCheckCount++;
                        if (bindTargetedObservers() || domCheckCount > 40) {
                            try { bootObs.disconnect(); } catch (e) {}
                        }
                    });
                    bootObs.observe(document.body, { childList: true, subtree: true });
                }
            })();
        """.trimIndent()
        webView.evaluateJavascript(js, null)
    }

    /**
     * 摇一摇手机触发设置弹窗（仅在开启“摇一摇手机呼出设置”开关时生效）
     */
    override fun onSensorChanged(event: SensorEvent?) {
        if (!isShakeEnabledCached || settingsDialog?.isShowing == true || isInPipModeNow()) return
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val g = SensorManager.GRAVITY_EARTH
        val gSq = (x * x + y * y + z * z) / (g * g)

        if (gSq > shakeThresholdSqCached) {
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

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val newNightMask = newConfig.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (newNightMask != lastUiNightModeMask) {
            lastUiNightModeMask = newNightMask
            // 确保在 configChanges 拦截 uiMode 不重建 Activity 的情况下，主题仍同步切换到对应日夜资源
            theme.applyStyle(R.style.Theme_SillyTavernViewer, true)
        }
    }

    override fun onResume() {
        super.onResume()
        isActivityResumed = true
        stopBgWatchdog()
        isGeneratingInWeb = false
        cancelBackgroundReplyNotification()
        if (prefs.getBoolean(KEY_KEEP_BG_ALIVE, true) || isPipKeepAliveEnabledCached) {
            KeepAliveService.start(this, powerSaver = isPowerSaverEnabledCached)
        }
        applyDisplayRefreshRate()
        updateGearModeVisual()
        updateAllEyeCareOverlays()
        activeConsoleAmbientFx?.start()
        activeConsoleGauge?.start()
        updatePictureInPictureParams()
        if (!mainWebViewDestroyed) {
            webView.resumeTimers()
            webView.evaluateJavascript(
                "window.__stEnterForeground ? window.__stEnterForeground() : (window.__stInBackground = false);",
                null
            )
        }
        hideSystemBars()
        updateShakeSensorRegistration()
        if (prefs.getBoolean(KEY_SHOW_BATTERY, true)) {
            registerBatteryReceiver()
        }
        if (prefs.getBoolean(KEY_SHOW_TIME, true)) {
            updateFloatingTimeText()
            registerTimeReceiver()
        }
        ensureFirstLaunchSettingsIfNeeded()
        if (settingsDialog?.isShowing == true) {
            refreshConsoleUiCallback?.invoke()
        }
        // 若用户刚从系统“允许安装未知应用”设置页授权返回，自动继续拉起 APK 安装
        val pendingApk = pendingInstallApkFile
        if (pendingApk != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.canRequestPackageInstalls()
        ) {
            installDownloadedApk(pendingApk)
        }
    }

    override fun onPause() {
        isActivityResumed = false
        if (!mainWebViewDestroyed) {
            webView.resumeTimers()
            webView.evaluateJavascript(
                "window.__stEnterBackground ? window.__stEnterBackground() : (window.__stInBackground = true);",
                null
            )
        }
        if (prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true)) {
            startBgWatchdog()
        }
        if (isInPipModeNow()) {
            updatePipStatusText()
        }
        mainHandler.removeCallbacks(hidePasteBarRunnable)
        pasteAssistBar.visibility = View.GONE
        stopGearPulse()
        activeConsoleAmbientFx?.stop()
        activeConsoleGauge?.stop()
        activeModeBurstView?.cancel()
        activeModeBurstView = null
        easterRotateRunnable?.let { mainHandler.removeCallbacks(it) }
        easterRotateRunnable = null
        resetVolumeComboState()
        unregisterBatteryReceiver()
        unregisterTimeReceiver()
        sensorManager?.unregisterListener(this)
        CookieManager.getInstance().flush()
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        if (!mainWebViewDestroyed &&
            (prefs.getBoolean(KEY_KEEP_BG_ALIVE, true) ||
                isPipKeepAliveEnabledCached ||
                prefs.getBoolean(KEY_BG_REPLY_NOTIFY, true))
        ) {
            webView.resumeTimers()
        }
    }

    override fun onDestroy() {
        isActivityDestroying = true
        stopBgWatchdog()
        stopGearPulse()
        easterRotateRunnable?.let { mainHandler.removeCallbacks(it) }
        easterRotateRunnable = null
        activeConsoleAmbientFx?.stop()
        activeConsoleGauge?.stop()
        activeModeBurstView?.cancel()
        activeModeBurstView = null
        eyeCareOverlays.clear()
        mainHandler.removeCallbacksAndMessages(null)
        unregisterBatteryReceiver()
        unregisterTimeReceiver()
        KeepAliveService.stop(this)

        pendingHttpAuthQueue.forEach { runCatching { it.handler.cancel() } }
        pendingHttpAuthQueue.clear()
        pendingSslQueue.forEach { runCatching { it.handler.cancel() } }
        pendingSslQueue.clear()

        settingsDialog?.dismiss()
        activeSubConsoleDialog?.dismiss()
        activeBookmarkManagerDialog?.dismiss()
        activeAddEditBookmarkDialog?.dismiss()
        updateProgressDialog?.dismiss()
        activeHttpAuthDialog?.dismiss()
        activeAccountManagerDialog?.dismiss()
        activeAddEditAccountDialog?.dismiss()
        activeUpdateAvailableDialog?.dismiss()
        activeUpdateErrorDialog?.dismiss()
        activeSslDialog?.dismiss()

        destroyOverlayWebView()

        if (!mainWebViewDestroyed) {
            mainWebViewDestroyed = true
            runCatching {
                (webView.parent as? ViewGroup)?.removeView(webView)
                webView.stopLoading()
                webView.destroy()
            }
        }
        super.onDestroy()
    }
}
