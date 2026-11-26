package com.omarea.gesture

import com.omarea.gesture.core.model.Action
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ActionTest {

    @Test
    fun presetActions_roundTripCorrectly() {
        val presets = listOf(
            Action.None,
            Action.Back,
            Action.Home,
            Action.Recents,
            Action.Notifications,
            Action.QuickSettings,
            Action.PowerDialog,
            Action.LockScreen,
            Action.Screenshot,
            Action.SplitScreen,
            Action.SwitchPreviousApp
        )
        for (action in presets) {
            val encoded = Action.toString(action)
            val decoded = Action.fromString(encoded)
            assertEquals(action, decoded)
        }
    }

    @Test
    fun launchApp_roundTripPreservesPackageNameAppNameAndActivity() {
        val action = Action.LaunchApp(
            packageName = "com.example.app",
            appName = "Example",
            activityName = "com.example.app.MainActivity"
        )
        val encoded = Action.toString(action)
        val decoded = Action.fromString(encoded)
        assertTrue(decoded is Action.LaunchApp)
        assertEquals(action, decoded)
    }

    @Test
    fun launchApp_withoutActivity_roundTripPreservesEmptyActivity() {
        val action = Action.LaunchApp(
            packageName = "com.example.app",
            appName = "Example",
            activityName = null
        )
        val decoded = Action.fromString(Action.toString(action)) as Action.LaunchApp
        assertEquals("com.example.app", decoded.packageName)
        assertEquals("Example", decoded.appName)
        assertEquals("", decoded.activityName)
    }

    @Test
    fun blankOrUnknownAction_fallsBackToNone() {
        assertEquals(Action.None, Action.fromString(""))
        assertEquals(Action.None, Action.fromString("   "))
        assertEquals(Action.None, Action.fromString("unknown_action"))
    }
}
