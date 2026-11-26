package com.omarea.gesture

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Build
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.app.NotificationCompat
import com.omarea.gesture.core.config.AppConfigRepository
import com.omarea.gesture.core.dispatcher.ActionDispatcher
import com.omarea.gesture.core.haptics.HapticsManager
import com.omarea.gesture.core.recents.RecentsTracker
import com.omarea.gesture.core.state.AppRuntimeState
import com.omarea.gesture.ui.gesture.ModernSideGestureBar
import com.omarea.gesture.ui.whitebar.ModernWhiteBar
import java.util.Collections

/**
 * 无障碍手势服务入口
 * 类名定为 ModernGestureService，避免以 "AccessibilityServiceGesture" 结尾导致系统/第三方误判。
 */
class ModernGestureService : AccessibilityService() {

    companion object {
        private const val TAG = "ModernGestureService"
        private const val CHANNEL_ID = "edge_gesture_keep_alive"
        private const val NOTIFICATION_ID = 9527

        @Volatile
        var isServiceRunning: Boolean = false
            private set
    }

    val recents = RecentsTracker()
    private lateinit var configRepository: AppConfigRepository
    private var modernWhiteBar: ModernWhiteBar? = null
    private var modernSideGestureBar: ModernSideGestureBar? = null
    private var screenStateReceiver: BroadcastReceiver? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceRunning = true
        configureServiceInfo()
        startKeepAliveForeground()

        configRepository = AppConfigRepository.getInstance(this)
        val dispatcher = ActionDispatcher(this, configRepository)
        val haptics = HapticsManager(this, configRepository)

        if (modernWhiteBar == null) {
            modernWhiteBar = ModernWhiteBar(this, configRepository, dispatcher, haptics)
        }
        if (modernSideGestureBar == null) {
            modernSideGestureBar = ModernSideGestureBar(this, configRepository, dispatcher, haptics)
        }

        Collections.addAll(recents.blackList, *resources.getStringArray(R.array.app_switch_black_list))
        registerScreenStateReceiver()
        refreshBarsTestMode()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return

        if (recents.inputMethods.isEmpty()) {
            recents.inputMethods.addAll(queryInputMethods())
            recents.launcherApps.addAll(queryLauncherApps())
        }

        val packageName = event.packageName?.toString() ?: return
        if (packageName == "com.omarea.filter") return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (AppRuntimeState.testMode && packageName != this.packageName) {
                AppRuntimeState.testMode = false
                refreshBarsTestMode()
            }
            handlePackageChanged(packageName)
        }
    }

    override fun onInterrupt() {
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        modernSideGestureBar?.onConfigurationChanged()
    }

    override fun onDestroy() {
        isServiceRunning = false
        modernWhiteBar?.onDestroy()
        modernWhiteBar = null
        modernSideGestureBar?.onDestroy()
        modernSideGestureBar = null
        screenStateReceiver?.let {
            try {
                unregisterReceiver(it)
            } catch (_: Exception) {
            }
        }
        screenStateReceiver = null
        super.onDestroy()
    }

    private fun handlePackageChanged(packageName: String) {
        if (packageName == this.packageName) return
        try {
            if (recents.launcherApps.contains(packageName)) {
                recents.addRecent(Intent.CATEGORY_HOME)
            } else {
                val userBlacklist = if (::configRepository.isInitialized) {
                    configRepository.otherConfig.value.appSwitchBlacklist
                } else {
                    emptySet()
                }
                if (!recents.inputMethods.contains(packageName) &&
                    canOpen(packageName) &&
                    !userBlacklist.contains(packageName)
                ) {
                    recents.addRecent(packageName)
                }
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Error handling package changed", t)
        }
    }

    private fun canOpen(packageName: String): Boolean {
        if (recents.blackList.contains(packageName)) return false
        if (recents.whiteList.contains(packageName)) return true
        return try {
            if (packageManager.getLaunchIntentForPackage(packageName) != null) {
                recents.whiteList.add(packageName)
                true
            } else {
                recents.blackList.add(packageName)
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun queryLauncherApps(): List<String> {
        val launcherApps = mutableListOf<String>()
        try {
            val resolveIntent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val list = packageManager.queryIntentActivities(resolveIntent, 0)
            for (info in list) {
                val pkg = info?.activityInfo?.packageName ?: continue
                if (pkg != "com.android.settings") {
                    launcherApps.add(pkg)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query launcher apps", e)
        }
        return launcherApps
    }

    private fun queryInputMethods(): List<String> {
        val inputMethods = mutableListOf<String>()
        try {
            val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.inputMethodList?.forEach { info ->
                info?.packageName?.let { inputMethods.add(it) }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to query input methods", e)
        }
        return inputMethods
    }

    private fun configureServiceInfo() {
        try {
            val info = serviceInfo ?: AccessibilityServiceInfo()
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
            info.notificationTimeout = 100
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = 0
            serviceInfo = info
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set service info", e)
        }
    }

    private fun registerScreenStateReceiver() {
        if (screenStateReceiver != null) return
        screenStateReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                if (action == Intent.ACTION_SCREEN_OFF) {
                    modernWhiteBar?.onScreenOff()
                } else if (action == Intent.ACTION_SCREEN_ON || action == Intent.ACTION_USER_PRESENT) {
                    modernWhiteBar?.onScreenOn()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                addAction(Intent.ACTION_USER_UNLOCKED)
            }
        }
        registerReceiver(screenStateReceiver, filter)
    }

    private fun refreshBarsTestMode() {
        modernWhiteBar?.refreshTestMode()
        modernSideGestureBar?.refreshTestMode()
    }

    private fun startKeepAliveForeground() {
        try {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "手势服务常驻保活",
                    NotificationManager.IMPORTANCE_MIN
                ).apply {
                    description = "保持无障碍手势服务常驻，防止系统休眠时被杀导致应用服务异常"
                    setShowBadge(false)
                    enableLights(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                notificationManager.createNotificationChannel(channel)
            }

            val intent = Intent(this, SettingsActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                } else {
                    PendingIntent.FLAG_UPDATE_CURRENT
                }
            )

            val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("EdgeGesture 手势服务运行中")
                .setContentText("轻触打开设置")
                .setContentIntent(pendingIntent)
                .setOngoing(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    0
                }
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            Log.d(TAG, "Foreground keep-alive service started successfully.")
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to start foreground service", e)
        }
    }
}
