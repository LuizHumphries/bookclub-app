package com.bookclub.app.feature.reactions.models

import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionVisibility
import com.bookclub.app.core.product.reactions.ReactionKind
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.hasClubReactionsChoice
import com.bookclub.app.core.product.reactions.pageReactionAudienceAfterHidingFromClub
import com.bookclub.app.core.product.reactions.pageReactionCharacterCount
import com.bookclub.app.core.product.reactions.pageReactionContainsPage
import com.bookclub.app.core.product.reactions.pageReactionRowsForPrivacy
import com.bookclub.app.core.product.reactions.limitedPageReactionText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReactionsModelsTests {
    @Test
    fun knownReactionValuesAndUnknownFallbackRemainReadable() {
        assertEquals(ReactionKind.Excited, ReactionKind.fromWire("excited"))
        assertEquals(ReactionKind.Moved, ReactionKind.fromWire("moved"))
        assertEquals(ReactionKind.Surprised, ReactionKind.fromWire("surprised"))
        assertEquals(ReactionKind.Confused, ReactionKind.fromWire("confused"))
        assertEquals(ReactionKind.Sad, ReactionKind.fromWire("sad"))
        assertEquals(ReactionKind.Unknown("future"), ReactionKind.fromWire("future"))
    }

    @Test
    fun firstReactionCelebrationRequiresLoadedPersonalFeedsAndIsOneShot() {
        assertTrue(shouldCelebrateFirstReaction(true, true, true, false, false))
        assertFalse(shouldCelebrateFirstReaction(true, true, true, true, false))
        assertFalse(shouldCelebrateFirstReaction(false, true, true, false, false))
        assertFalse(shouldCelebrateFirstReaction(true, true, false, false, false))
        assertFalse(shouldCelebrateFirstReaction(true, true, true, false, true))
    }

    @Test
    fun routeRequiresOnlyIdentifiersForItsInitialScope() {
        assertTrue(ReactionsRoute(userBookId = "book", initialScope = ReactionsScope.Yours).isValid)
        assertTrue(ReactionsRoute(clubId = "club", clubBookId = "book", initialScope = ReactionsScope.Club).isValid)
        assertFalse(ReactionsRoute(initialScope = ReactionsScope.Yours).isValid)
        assertFalse(ReactionsRoute(clubId = "club", initialScope = ReactionsScope.Club).isValid)
    }

    @Test
    fun explicitClubRouteCannotBeRescuedByUnrelatedAudienceOptions() {
        assertFalse(hasClubReactionsChoice(true, false, false, false, true))
        assertTrue(hasClubReactionsChoice(true, true, false, false, false))
        assertTrue(hasClubReactionsChoice(false, false, false, false, true))
        assertFalse(hasClubReactionsChoice(false, false, true, false, true))
    }

    @Test
    fun pageReactionHideUpdatesOnlyAnEligibleClubAudience() {
        val allClubs = apiReaction("all", page = 3, endPage = null, visibility = PageReactionVisibility.AllClubs)
        assertEquals(
            PageReactionVisibility.Club to listOf("club-b"),
            pageReactionAudienceAfterHidingFromClub(allClubs, "club-a", listOf("club-a", "club-b")),
        )
        assertNull(pageReactionAudienceAfterHidingFromClub(allClubs, "club-x", listOf("club-a", "club-b")))
        assertNull(
            pageReactionAudienceAfterHidingFromClub(
                allClubs.copy(visibility = PageReactionVisibility.Private),
                "club-a",
                listOf("club-a"),
            ),
        )
    }

    @Test
    fun pageRangesIncludeBothBoundariesAndSinglePages() {
        val range = pageRow("range", page = 12, endPage = 14)
        val single = pageRow("single", page = 20, endPage = null)
        assertFalse(pageReactionContainsPage(range, 11))
        assertTrue(pageReactionContainsPage(range, 12))
        assertTrue(pageReactionContainsPage(range, 14))
        assertFalse(pageReactionContainsPage(range, 15))
        assertTrue(pageReactionContainsPage(single, 20))
        assertFalse(pageReactionContainsPage(single, 21))
    }

    @Test
    fun feedGroupsOnlyPageReactionsAndJumpFindsAContainingRange() {
        val reactions = listOf(
            pageRow("page-42", page = 42, endPage = null, createdAt = "2026-09-03T00:00:00Z"),
            pageRow("range", page = 12, endPage = 14, createdAt = "2026-09-01T00:00:00Z"),
            pageRow("page-42-old", page = 42, endPage = null, createdAt = "2026-09-02T00:00:00Z"),
        )
        val sections = orderedReactionsFeedSections(
            pageReactions = reactions,
            scope = ReactionsScope.Yours,
            sort = ReactionsSort.BookOrder,
        )
        assertEquals(listOf(12L, 42L), sections.map { it.page })
        assertEquals(listOf("range"), sections.first().pageRows.map { it.reactionId })
        assertEquals(listOf("page-42-old", "page-42"), sections.last().pageRows.map { it.reactionId })
        assertEquals(listOf("range"), sections.filter { it.contains(13) }.flatMap { it.pageRows }.map { it.reactionId })

        val latest = orderedReactionsFeedSections(
            pageReactions = reactions,
            scope = ReactionsScope.Yours,
            sort = ReactionsSort.LatestFirst,
        )
        assertEquals(listOf(42L, 12L), latest.map { it.page })
    }

    @Test
    fun privateRowsAreExcludedFromSharedProjection() {
        val private = pageRow("private", page = 1, endPage = null, visibility = PageReactionVisibility.Private)
        val shared = pageRow("shared", page = 2, endPage = null, visibility = PageReactionVisibility.AllClubs)
        assertEquals(listOf("shared"), pageReactionRowsForPrivacy(listOf(private, shared), ReactionsPrivacyFilter.Shared).map { it.reactionId })
        assertEquals(listOf("private"), pageReactionRowsForPrivacy(listOf(private, shared), ReactionsPrivacyFilter.Private).map { it.reactionId })
    }

    @Test
    fun characterLimitCountsCodePointsOfTextAndEmoji() {
        val emoji = "\uD83D\uDE00"
        assertEquals(3, pageReactionCharacterCount("ab", emoji))
        assertEquals("a".repeat(199), limitedPageReactionText("a".repeat(250), emoji))
        assertEquals("a".repeat(200), limitedPageReactionText("a".repeat(250), null))
    }

    private fun pageRow(
        id: String,
        page: Long,
        endPage: Long?,
        createdAt: String = "2026-09-01T00:00:00Z",
        visibility: PageReactionVisibility = PageReactionVisibility.AllClubs,
    ) = PageReactionRow(
        reactionId = id,
        bookPage = page,
        bookPageEnd = endPage,
        content = PageReactionContent.Text("$id content"),
        visibility = visibility,
        clubBookIds = emptyList(),
        createdAt = createdAt,
        updatedAt = createdAt,
        authorName = null,
        authorAvatarPreset = null,
        isViewer = true,
        profileRestricted = false,
        contentRestricted = false,
    )

    private fun apiReaction(
        id: String,
        page: Long,
        endPage: Long?,
        visibility: PageReactionVisibility,
    ) = APIPageReaction(
        reactionId = id,
        ownerUserBookId = "book-1",
        bookPage = page,
        bookPageEnd = endPage,
        content = PageReactionContent.Text("$id content"),
        visibility = visibility,
        clubBookIds = if (visibility == PageReactionVisibility.AllClubs) emptyList() else listOf("club-a", "club-b"),
        createdAt = "2026-09-01T00:00:00Z",
        updatedAt = "2026-09-01T00:00:00Z",
    )
}
