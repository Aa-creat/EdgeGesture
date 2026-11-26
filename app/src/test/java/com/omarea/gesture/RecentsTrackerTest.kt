package com.omarea.gesture

import com.omarea.gesture.core.recents.RecentsTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecentsTrackerTest {

    @Test
    fun emptyTracker_returnsNull() {
        val tracker = RecentsTracker(homeIdentifier = "HOME")
        assertNull(tracker.movePrevious())
        assertNull(tracker.moveNext())
    }

    @Test
    fun switchBetweenRecentApps_cyclesExcludingHome() {
        val tracker = RecentsTracker(homeIdentifier = "HOME")
        tracker.addRecent("com.app.one")
        tracker.addRecent("com.app.two")
        tracker.addRecent("HOME")

        assertEquals("com.app.two", tracker.movePrevious())
        assertEquals("com.app.one", tracker.movePrevious())
        assertEquals("com.app.two", tracker.moveNext())
    }

    @Test
    fun duplicateAndBlankPackages_areIgnored() {
        val tracker = RecentsTracker(homeIdentifier = "HOME")
        tracker.addRecent(null)
        tracker.addRecent("")
        tracker.addRecent("com.app.one")
        tracker.addRecent("com.app.one")

        assertEquals("com.app.one", tracker.movePrevious())
        tracker.clear()
        assertNull(tracker.movePrevious())
    }
}
