package com.omarea.gesture

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.omarea.gesture.core.config.AppConfigRepository
import com.omarea.gesture.ui.settings.screens.MainSettingsScreen
import com.omarea.gesture.ui.settings.theme.EdgeGestureTheme

open class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val configRepository = AppConfigRepository.getInstance(this)

        setContent {
            EdgeGestureTheme {
                MainSettingsScreen(
                    configRepository = configRepository
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        com.omarea.gesture.core.state.AppRuntimeState.testMode = true
        com.omarea.gesture.ui.gesture.ModernSideGestureBar.instance?.refreshTestMode()
        com.omarea.gesture.ui.whitebar.ModernWhiteBar.instance?.refreshTestMode()
    }

    override fun onPause() {
        super.onPause()
        com.omarea.gesture.core.state.AppRuntimeState.testMode = false
        com.omarea.gesture.ui.gesture.ModernSideGestureBar.instance?.refreshTestMode()
        com.omarea.gesture.ui.whitebar.ModernWhiteBar.instance?.refreshTestMode()
    }
}
