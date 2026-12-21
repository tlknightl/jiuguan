package com.sillytavern.viewer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

/**
 * 后台保活前台服务（由设置弹窗里的「后台保活」开关控制）
 *
 * 作用：
 * 1. 以「前台服务」形式常驻，切屏（离开 App 去别的应用）后不会被系统当成普通后台进程回收；
 * 2. 持有 PARTIAL_WAKE_LOCK，息屏后 CPU 不休眠，酒馆的流式回复不会中途断掉；
 * 3. 通知栏常驻一条低优先级通知「酒馆后台保活中」，点击可回到酒馆页面。
 *
 * 注意：受各家 ROM 后台策略限制，前台服务不能 100% 保证不被杀，
 * 若仍被杀需要在系统设置里把本 App 的后台策略改成「无限制 / 允许后台活动」。
 */
class KeepAliveService : Service() {

    companion object {
        private const val CHANNEL_ID = "st_keep_alive"
        private const val NOTIFICATION_ID = 1001
        private const val WAKE_LOCK_TAG = "SillyTavernViewer::KeepAlive"
        private const val EXTRA_POWER_SAVER = "power_saver"

        @Volatile
        private var powerSaverCached: Boolean = false
        private var activeInstance: KeepAliveService? = null

        fun setPowerSaver(enabled: Boolean) {
            powerSaverCached = enabled
            activeInstance?.syncWifiLock()
        }

        fun start(context: Context, powerSaver: Boolean? = null) {
            if (powerSaver != null) {
                powerSaverCached = powerSaver
            }
            val intent = Intent(context, KeepAliveService::class.java).apply {
                if (powerSaver != null) {
                    putExtra(EXTRA_POWER_SAVER, powerSaver)
                }
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
                // 后台启动受限等情况忽略，下次进入前台会再次尝试
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, KeepAliveService::class.java))
            } catch (_: Exception) {
            }
        }
    }

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        powerSaverCached = if (intent != null && intent.hasExtra(EXTRA_POWER_SAVER)) {
            intent.getBooleanExtra(EXTRA_POWER_SAVER, false)
        } else {
            getSharedPreferences("silly_tavern_prefs", Context.MODE_PRIVATE)
                .getBoolean("power_saver_mode", false)
        }
        val notification = buildNotification()
        val started = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceCompat.startForeground(
                    this,
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: Exception) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                try {
                    startForeground(NOTIFICATION_ID, notification)
                    true
                } catch (_: Exception) {
                    false
                }
            } else {
                false
            }
        }

        if (!started) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        syncWifiLock()
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "后台保活",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "保持酒馆连接不被系统回收"
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val contentIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notify)
            .setContentTitle("酒馆后台保活中")
            .setContentText("切屏或息屏时保持连接，避免回复中断")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld != true) {
            try {
                val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
                wakeLock = powerManager
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
                    .apply {
                        setReferenceCounted(false)
                        acquire()
                    }
            } catch (_: Exception) {
                wakeLock = null
            }
        }
    }

    private fun syncWifiLock() {
        if (powerSaverCached) {
            try {
                wifiLock?.let { if (it.isHeld) it.release() }
            } catch (_: Exception) {
            }
            wifiLock = null
            return
        }
        if (wifiLock?.isHeld != true) {
            try {
                val wifiManager = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                if (wifiManager != null) {
                    val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                    } else {
                        @Suppress("DEPRECATION")
                        WifiManager.WIFI_MODE_FULL_HIGH_PERF
                    }
                    wifiLock = wifiManager.createWifiLock(mode, WAKE_LOCK_TAG).apply {
                        setReferenceCounted(false)
                        acquire()
                    }
                }
            } catch (_: Exception) {
                wifiLock = null
            }
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        try {
            wifiLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
        wifiLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
