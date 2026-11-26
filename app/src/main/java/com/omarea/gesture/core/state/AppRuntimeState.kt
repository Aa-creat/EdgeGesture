package com.omarea.gesture.core.state

/**
 * 全局运行时状态（仅内存态）
 */
object AppRuntimeState {
    @Volatile
    var testMode: Boolean = false
}
