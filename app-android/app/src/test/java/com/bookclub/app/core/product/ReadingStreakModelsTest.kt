package com.bookclub.app.core.product

import com.bookclub.app.feature.badges.models.BadgeFamily
import com.bookclub.app.feature.streak.models.FlameTier
import com.bookclub.app.feature.streak.models.ReadingCalendarResponse
import com.bookclub.app.feature.streak.models.ReadingStreakStats
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReadingStreakModelsTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun `flame tier maps every wire value and falls back to none`() {
        val expected = mapOf(
            "none" to FlameTier.None, "ember" to FlameTier.Ember, "flame" to FlameTier.Flame,
            "blaze" to FlameTier.Blaze, "inferno" to FlameTier.Inferno, "legend" to FlameTier.Legend,
            "future_tier" to FlameTier.None,
        )
        expected.forEach { (wire, tier) ->
            val stats = json.decodeFromString<ReadingStreakStats>(
                """{"timeZone":"UTC","asOfDate":"2026-10-07","currentStreak":7,"flameTier":"$wire"}""",
            )
            assertEquals(wire, tier, stats.flameTier)
        }
    }

    @Test
    fun `calendar day counts books including moreCount`() {
        val calendar = json.decodeFromString<ReadingCalendarResponse>(
            """{"days":[{"date":"2026-10-06","books":[{"bookId":"b1","title":"One","coverUrl":"http://x/c.jpg"}],"moreCount":2,"pagesAdvanced":18}]}""",
        )
        val day = calendar.days.single()
        assertEquals(3, day.bookCount)
        assertEquals(18L, day.pagesAdvanced)
        assertEquals("http://x/c.jpg", day.books.single().coverUrl)
    }

    @Test
    fun `reading volume marker follows page thresholds`() {
        val expected = listOf(
            0 to null, 1 to BookclubReadingVolumeMarker.Some, 20 to BookclubReadingVolumeMarker.Some,
            21 to BookclubReadingVolumeMarker.Few, 50 to BookclubReadingVolumeMarker.Few,
            51 to BookclubReadingVolumeMarker.Lots, 400 to BookclubReadingVolumeMarker.Lots,
        )
        expected.forEach { (pages, marker) -> assertEquals(pages.toString(), marker, BookclubReadingVolumeMarker.forPages(pages.toLong())) }
    }

    @Test
    fun `streak milestones family is recognised`() {
        assertEquals(BadgeFamily.StreakMilestones, BadgeFamily.fromWire("streak_milestones"))
        assertEquals("streak_milestones", BadgeFamily.StreakMilestones.wireValue)
        assertNull(BadgeFamily.fromWire("streak_milestones").takeIf { it.wireValue != "streak_milestones" })
    }
}
