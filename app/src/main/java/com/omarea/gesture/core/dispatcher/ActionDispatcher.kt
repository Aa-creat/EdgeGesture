package com.omarea.gesture.core.dispatcher

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import com.omarea.gesture.ModernGestureService
import com.omarea.gesture.core.config.AppConfigRepository
import com.omarea.gesture.core.model.Action

/**
 * 动作调度分发中枢
 * 负责将手势触发的 Action 路由至无障碍全局操作或应用启动
 */
class ActionDispatcher @JvmOverloads constructor(
    private val context: Context,
    private val configRepository: AppConfigRepository = AppConfigRepository.getInstance(context)
) {

    fun dispatch(action: Action, accessibilityService: ModernGestureService? = null) {
        when (action) {
            is Action.None -> {
                // 无操作
            }
            is Action.Back -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_BACK)
            }
            is Action.Home -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_HOME)
            }
            is Action.Recents -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_RECENTS)
            }
            is Action.Notifications -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }
            is Action.QuickSettings -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            }
            is Action.PowerDialog -> {
                performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
            }
            is Action.LockScreen -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
            is Action.Screenshot -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                }
            }
            is Action.SplitScreen -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    performGlobalAction(accessibilityService, AccessibilityService.GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
                }
            }
            is Action.SwitchPreviousApp -> {
                switchPreviousApp(accessibilityService)
            }
            is Action.LaunchApp -> {
                launchApp(action.packageName, action.activityName, accessibilityService)
            }
            is Action.RunShell -> {
                runShellCommand(action.command)
            }
        }
    }

    private fun performGlobalAction(service: ModernGestureService?, globalActionId: Int) {
        if (service != null) {
            service.performGlobalAction(globalActionId)
        } else {
            Toast.makeText(context, "请先在系统设置中启用 EdgeGesture 无障碍服务", Toast.LENGTH_SHORT).show()
        }
    }

    private fun launchApp(packageName: String, activityName: String?, service: ModernGestureService?) {
        standardLaunchApp(packageName, activityName, service)
    }

    private fun standardLaunchApp(packageName: String, activityName: String?, service: ModernGestureService?) {
        try {
            val pm: PackageManager = context.packageManager
            val intent: Intent? = if (!activityName.isNullOrBlank()) {
                Intent().apply {
                    setClassName(packageName, activityName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
                }
            } else {
                pm.getLaunchIntentForPackage(packageName)?.apply {
                    flags = (flags and Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED.inv()) or
                            Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_NO_ANIMATION or
                            Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY
                    `package` = null
                }
            }

            if (intent != null) {
                // 关键：优先使用无障碍服务 Context 启动，彻底突破 Android 10+ 后台启动限制（BAL）
                if (service != null) {
                    service.startActivity(intent)
                } else {
                    context.startActivity(intent)
                }
            } else {
                Toast.makeText(context, "无法启动应用: $packageName", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "启动应用失败: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun switchPreviousApp(service: ModernGestureService?) {
        val prevPkg = service?.recents?.movePrevious()
        if (prevPkg != null) {
            if (prevPkg == Intent.CATEGORY_HOME) {
                service.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            } else {
                launchApp(prevPkg, null, service)
            }
        } else {
            // 回退到多任务键
            performGlobalAction(service, AccessibilityService.GLOBAL_ACTION_RECENTS)
        }
    }

    private fun runShellCommand(command: String) {
        Toast.makeText(context, "出于安全考虑，已移除 Shell 脚本执行功能", Toast.LENGTH_SHORT).show()
    }
}
