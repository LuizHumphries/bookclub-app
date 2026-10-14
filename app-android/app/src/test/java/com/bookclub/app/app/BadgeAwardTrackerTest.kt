package com.bookclub.app.app

import com.bookclub.app.core.product.badges.BadgeDefinition
import com.bookclub.app.core.product.badges.BadgeFamily
import org.junit.Assert.assertEquals
import org.junit.Test

class BadgeAwardTrackerTest {
    @Test
    fun firstProjectionIncludesEveryEarnedBadgeWithoutServerSeenAt() {
        val tracker = BadgeAwardTracker()

        assertEquals(
            listOf("already-earned"),
            tracker.unseenAwards(
                listOf(
                    badge("already-earned", earnedAt = "2026-09-01T00:00:00Z"),
                    badge("already-seen", earnedAt = "2026-09-01T00:00:00Z", seenAt = "2026-09-02T00:00:00Z"),
                    badge("locked"),
                )
            ).map(BadgeDefinition::id),
        )
    }

    @Test
    fun presentedIDsStaySuppressedAcrossRefreshesButNotSessions() {
        val tracker = BadgeAwardTracker()
        tracker.markPresented("history")

        assertEquals(
            listOf("new"),
            tracker.unseenAwards(
                listOf(
                    badge("history", earnedAt = "2026-09-01T00:00:00Z"),
                    badge("new", earnedAt = "2026-09-03T00:00:00Z"),
                    badge("new", earnedAt = "2026-09-02T00:00:00Z"),
                )
            ).map(BadgeDefinition::id),
        )

        tracker.clear()
        assertEquals(
            listOf("history"),
            tracker.unseenAwards(listOf(badge("history", earnedAt = "2026-09-01T00:00:00Z")))
                .map(BadgeDefinition::id),
        )
    }

    private fun badge(id: String, earnedAt: String? = null, seenAt: String? = null) = BadgeDefinition(
        id = id,
        family = BadgeFamily.FirstEvents,
        title = id,
        description = "Description",
        threshold = null,
        earnedAt = earnedAt,
        seenAt = seenAt,
    )
}
