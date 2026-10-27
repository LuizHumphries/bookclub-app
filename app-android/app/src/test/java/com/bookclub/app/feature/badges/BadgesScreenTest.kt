package com.bookclub.app.feature.badges

import com.bookclub.app.feature.badges.models.*
import com.bookclub.app.feature.badges.components.streakBadgeDays

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamily
import org.junit.Assert.assertEquals
import org.junit.Test

class BadgesScreenTest {
    @Test
    fun familyTitlesKeepFirstMilestonesDistinctFromSpecials() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "badgeFamilyTitle.1" to ("First milestones" to "Primeiras conquistas"),
                "badgeSpecialsTitle" to ("Specials" to "Especiais"),
            ),
        )

        assertEquals(
            "First milestones",
            badgeFamilyTitle(copy, ProductLanguage.EnglishUS, BadgeFamily.FirstEvents),
        )
        assertEquals(
            "Specials",
            badgeFamilyTitle(copy, ProductLanguage.EnglishUS, BadgeFamily.fromWire("special")),
        )
        assertEquals(
            "Especiais",
            badgeFamilyTitle(copy, ProductLanguage.PortugueseBR, BadgeFamily.fromWire("specials")),
        )
    }

    @Test
    fun groupsAliasesInCanonicalOrderAndLeavesUnknownFamiliesAfterKnownGroups() {
        val groups = listOf(
            badge("duration", BadgeFamily.Duration),
            badge("special", BadgeFamily.fromWire("special")),
            badge("first", BadgeFamily.FirstEvents),
            badge("specials", BadgeFamily.fromWire("specials")),
            badge("library", BadgeFamily.LibraryMilestones),
            badge("future", BadgeFamily("future_family")),
            badge("reading", BadgeFamily.ReadingMilestones),
        ).groupedByFamily()

        assertEquals(
            listOf(
                BadgeFamily.FirstEvents,
                BadgeFamily.Specials,
                BadgeFamily.LibraryMilestones,
                BadgeFamily.ReadingMilestones,
                BadgeFamily.Duration,
                BadgeFamily("future_family"),
            ),
            groups.map { it.first },
        )
        assertEquals(listOf("special", "specials"), groups[1].second.map(BadgeDefinition::id))
    }

    @Test
    fun streakFamilySortsAfterDurationAndBeforeUnknown() {
        val groups = listOf(
            badge("x", BadgeFamily("future")),
            badge("streak_days_3", BadgeFamily.StreakMilestones),
            badge("duration_under_1_day", BadgeFamily.Duration),
        ).groupedByFamily()
        assertEquals(listOf("duration", "streak_milestones", "future"), groups.map { it.first.wireValue })
    }

    @Test
    fun streakBadgeIdsParseTheirDayCount() {
        assertEquals(365, streakBadgeDays("streak_days_365"))
        assertEquals(null, streakBadgeDays("reading_books_5"))
    }

    private fun badge(id: String, family: BadgeFamily) = BadgeDefinition(
        id = id,
        family = family,
        title = id,
        description = "Description",
        threshold = null,
        earnedAt = null,
        seenAt = null,
    )

    @Test
    fun lockedAndInProgressArtShareOneTreatment() {
        assertEquals(0f to 0.64f, badgeArtTreatment(BadgeDisplayState.Locked))
        assertEquals(0.30f to 0.80f, badgeArtTreatment(BadgeDisplayState.InProgress))
        assertEquals(1f to 1f, badgeArtTreatment(BadgeDisplayState.Earned))
    }
}
