package com.bookclub.app.core.product

import org.junit.Assert.assertTrue
import org.junit.Test

class EngagementSettingsTest {
    @Test
    fun `new settings enable both notification categories by default`() {
        val settings = EngagementSettings()

        assertTrue(settings.streakReminderEnabled)
        assertTrue(settings.newClubBookNotificationsEnabled)
    }
}
