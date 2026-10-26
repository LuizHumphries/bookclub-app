package com.bookclub.app.ui.theme

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookclubToastCenterTests {
    @Test
    fun aNewResultReplacesTheOldResultAndEachIsAnnouncedOnce() = runTest {
        val announcements = mutableListOf<String>()
        val center = BookclubToastCenter(AccessibilityAnnouncing { announcements += it }, backgroundScope)
        center.show("Saved")
        runCurrent()
        advanceTimeBy(1_500)
        center.show("Could not save", isError = true)
        runCurrent()
        advanceTimeBy(701)
        runCurrent()
        assertEquals("Could not save", center.message)
        assertTrue(center.isError)
        assertEquals(listOf("Saved", "Could not save"), announcements)
        advanceTimeBy(1_500)
        runCurrent()
        assertNull(center.message)
    }
}
