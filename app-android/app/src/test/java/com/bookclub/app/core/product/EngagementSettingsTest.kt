package com.bookclub.app.core.product

import com.bookclub.app.core.product.changelog.EngagementSettings
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EngagementSettingsTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `new settings enable every notification category by default`() {
        val settings = EngagementSettings()

        assertTrue(settings.streakReminderEnabled)
        assertTrue(settings.newClubBookNotificationsEnabled)
        assertTrue(settings.milestoneNotificationEnabled)
    }

    @Test
    fun `milestone toggle decodes from the wire`() {
        val settings = json.decodeFromString<EngagementSettings>(
            """{"timeZone":"UTC","streakReminderEnabled":true,"streakReminderLocalHour":20,""" +
                """"newClubBookNotificationsEnabled":true,"milestoneNotificationEnabled":false,""" +
                """"lastPresentedChangelogSequence":1}""",
        )
        assertEquals(false, settings.milestoneNotificationEnabled)
    }
}
