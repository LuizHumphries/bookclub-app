package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotation
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotationAuthor
import com.bookclub.app.core.product.clubs.SharedClubBookAnnotationProfile
import com.bookclub.app.core.product.userbook.UserBookAnnotation
import com.bookclub.app.core.product.userbook.UserBookAnnotationAudience
import com.bookclub.app.core.product.userbook.UserBookAnnotationVisibility
import com.bookclub.app.core.product.userbook.AnnotationPatch
import com.bookclub.app.core.product.reactions.pageReactionCharacterCount
import com.bookclub.app.core.product.reactions.limitedPageReactionText
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.ReactionGroup
import com.bookclub.app.core.product.reactions.ReactionKind
import com.bookclub.app.core.product.reactions.ReactionProjection
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.core.product.reactions.ReactionsRoute
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.core.product.reactions.ReactionsSort
import com.bookclub.app.core.product.reactions.audienceAfterHidingFromClub
import com.bookclub.app.core.product.reactions.groupedReactions
import com.bookclub.app.core.product.reactions.hasAtMostCodePoints
import com.bookclub.app.core.product.reactions.hasClubReactionsChoice
import com.bookclub.app.core.product.reactions.mergedReactionSectionRows
import com.bookclub.app.core.product.reactions.mergedReactionSections
import com.bookclub.app.core.product.reactions.mergedReactionSectionsOnPage
import com.bookclub.app.core.product.reactions.pageReactionAudienceAfterHidingFromClub
import com.bookclub.app.core.product.reactions.pageReactionContainsPage
import com.bookclub.app.core.product.reactions.pageReactionRowsForPrivacy
import com.bookclub.app.core.product.reactions.reactionGroupsOnPage
import com.bookclub.app.core.product.reactions.reactionPreview
import com.bookclub.app.core.product.reactions.reactionProjections
import com.bookclub.app.core.product.reactions.reactionRemainingCount
import com.bookclub.app.core.product.reactions.semanticFingerprint
import com.bookclub.app.core.product.reactions.shouldCelebrateFirstReaction
import com.bookclub.app.core.product.reactions.takeCodePoints
import com.bookclub.app.core.product.reactions.APIUserBookPageReaction
import com.bookclub.app.core.product.reactions.PageReactionContent
import com.bookclub.app.core.product.reactions.PageReactionContentInput
import com.bookclub.app.core.product.reactions.PageReactionVisibility

class ReactionsModelsTest {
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
        assertTrue(
            shouldCelebrateFirstReaction(
                hasPersonalBook = true,
                ownerAnnotationsLoaded = true,
                ownerPageReactionsLoaded = true,
                hasExistingReaction = false,
                alreadyCelebrated = false,
            )
        )
        assertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook = true,
                ownerAnnotationsLoaded = true,
                ownerPageReactionsLoaded = true,
                hasExistingReaction = true,
                alreadyCelebrated = false,
            )
        )
        assertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook = false,
                ownerAnnotationsLoaded = true,
                ownerPageReactionsLoaded = true,
                hasExistingReaction = false,
                alreadyCelebrated = false,
            )
        )
        assertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook = true,
                ownerAnnotationsLoaded = true,
                ownerPageReactionsLoaded = false,
                hasExistingReaction = false,
                alreadyCelebrated = false,
            )
        )
        assertFalse(
            shouldCelebrateFirstReaction(
                hasPersonalBook = true,
                ownerAnnotationsLoaded = true,
                ownerPageReactionsLoaded = true,
                hasExistingReaction = false,
                alreadyCelebrated = true,
            )
        )
    }

    @Test
    fun personalProjectionFiltersTextOnlyAndPrivacyFiltersLocally() {
        val annotations = listOf(
            annotation("a", reaction = "excited", text = "one", page = 0, visibility = "all_clubs"),
            annotation("b", reaction = "moved", text = "two", page = 12, visibility = "private"),
            annotation("c", reaction = null, text = "note", page = 1, visibility = "private"),
        )
        val rows = reactionProjections(annotations)
        assertEquals(listOf("a", "b"), rows.map { it.annotationId })
        assertEquals(1, rows.count { it.audience?.visibility == UserBookAnnotationVisibility.Private })
        assertEquals(1, rows.count { it.audience?.visibility == UserBookAnnotationVisibility.AllClubs })
    }

    @Test
    fun sparseGroupsKeepPageZeroAndWholeBookOrderingWithStableTies() {
        val rows = listOf(
            projection("whole", null, "2026-09-01T00:00:00Z"),
            projection("p12-late", 12, "2026-09-03T00:00:00Z"),
            projection("p0", 0, "2026-09-02T00:00:00Z"),
            projection("p12-early", 12, "2026-09-02T00:00:00Z"),
        )
        val groups = groupedReactions(rows, ReactionsSort.BookOrder)
        assertEquals(listOf(0, 12, null), groups.map { it.page })
        assertEquals(listOf("p12-early", "p12-late"), groups[1].rows.map { it.annotationId })
        assertEquals(listOf(12, 0, null), groupedReactions(rows, ReactionsSort.LatestFirst).map { it.page })
    }

    @Test
    fun previewCollapseAndViewMoreCountAreDeterministic() {
        val group = ReactionGroup(
            page = 300,
            rows = (1..5).map { projection("row-$it", 300, "2026-09-0${it}T00:00:00Z") },
        )
        assertEquals(2, reactionPreview(group, expanded = false).size)
        assertEquals(3, reactionRemainingCount(group, expanded = false))
        assertEquals(5, reactionPreview(group, expanded = true).size)
        assertEquals(0, reactionRemainingCount(group, expanded = true))
        assertTrue(reactionPreview(group, expanded = false, collapsed = true).isEmpty())
        assertEquals(0, reactionRemainingCount(group, expanded = true, collapsed = true))
        assertEquals(listOf(300), reactionGroupsOnPage(300, listOf(group)).map { it.page })
        assertTrue(reactionGroupsOnPage(301, listOf(group)).isEmpty())
    }

    @Test
    fun audienceHideTransformsClubAndAllClubsAndFailsClosed() {
        val explicit = UserBookAnnotationAudience.selectedClubs(listOf("club-a", "club-b"))
        assertEquals(
            listOf("club-b"),
            audienceAfterHidingFromClub(explicit, "club-a", listOf("club-a", "club-b"))?.canonicalClubBookIds,
        )
        assertEquals(
            listOf("club-a"),
            audienceAfterHidingFromClub(explicit, "club-b", listOf("club-a", "club-b"))?.canonicalClubBookIds,
        )
        assertEquals(
            listOf("club-b"),
            audienceAfterHidingFromClub(UserBookAnnotationAudience.AllClubs, "club-a", listOf("club-a", "club-b"))
                ?.canonicalClubBookIds,
        )
        assertNull(audienceAfterHidingFromClub(UserBookAnnotationAudience.Private, "club-a", listOf("club-a")))
        assertNull(audienceAfterHidingFromClub(UserBookAnnotationAudience.AllClubs, "club-x", listOf("club-a")))
    }

    @Test
    fun pageReactionHideUsesPrivateOwnerAudienceAndFailsClosedForUnknownTarget() {
        val reaction = APIUserBookPageReaction(
            reactionId = "reaction",
            bookPage = 12,
            visibility = PageReactionVisibility.AllClubs,
            clubBookIds = emptyList(),
            createdAt = "2026-09-01T00:00:00Z",
            updatedAt = "2026-09-01T00:00:00Z",
        )
        assertEquals(
            PageReactionVisibility.Club to listOf("club-b"),
            pageReactionAudienceAfterHidingFromClub(reaction, "club-a", listOf("club-a", "club-b")),
        )
        assertNull(
            pageReactionAudienceAfterHidingFromClub(reaction, "club-x", listOf("club-a", "club-b")),
        )
        assertNull(
            pageReactionAudienceAfterHidingFromClub(
                reaction.copy(visibility = PageReactionVisibility.Private),
                "club-a",
                listOf("club-a"),
            ),
        )
    }

    @Test
    fun clubProjectionSuppressesRestrictedRowsAndUsesCurrentViewerMembership() {
        val annotations = listOf(
            shared("viewer", "m-viewer", reaction = "excited", restricted = false),
            shared("other", "m-other", reaction = "sad", restricted = false),
            shared("masked", "m-viewer", reaction = "moved", restricted = true),
        )
        val personal = mapOf("viewer" to annotation("viewer", reaction = "excited", text = "mine", page = 2))
        val rows = reactionProjections(annotations, personal, viewerMembershipId = "m-viewer")
        assertEquals(listOf("viewer", "other"), rows.map { it.annotationId })
        assertTrue(rows.first().isViewer)
        assertFalse(rows[1].isViewer)
        assertFalse(reactionProjections(annotations, personal, viewerMembershipId = null).first().isViewer)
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
        assertFalse(
            hasClubReactionsChoice(
                hasExplicitClubRoute = true,
                validExplicitContext = false,
                hasSelectedTarget = false,
                validSelectedTarget = false,
                hasLoadedTarget = true,
            ),
        )
        assertTrue(
            hasClubReactionsChoice(
                hasExplicitClubRoute = true,
                validExplicitContext = true,
                hasSelectedTarget = false,
                validSelectedTarget = false,
                hasLoadedTarget = false,
            ),
        )
        assertTrue(
            hasClubReactionsChoice(
                hasExplicitClubRoute = false,
                validExplicitContext = false,
                hasSelectedTarget = false,
                validSelectedTarget = false,
                hasLoadedTarget = true,
            ),
        )
        assertFalse(
            hasClubReactionsChoice(
                hasExplicitClubRoute = false,
                validExplicitContext = false,
                hasSelectedTarget = true,
                validSelectedTarget = false,
                hasLoadedTarget = true,
            ),
        )
    }

    @Test
    fun patchOmitsUnchangedFieldsAndEncodesExplicitNull() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(MockResponse.Builder().code(200).body(annotationJson("a", reaction = null)).build())
            server.enqueue(MockResponse.Builder().code(200).body(annotationJson("a", reaction = null)).build())
            val repository = ProductRepository(
                ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()),
            )
            repository.updateUserBookAnnotation(
                userBookId = "book",
                annotationId = "a",
                text = AnnotationPatch.Omit,
                reaction = AnnotationPatch.Omit,
                mutationId = "omit",
            )
            repository.updateUserBookAnnotation(
                userBookId = "book",
                annotationId = "a",
                text = AnnotationPatch.Omit,
                reaction = AnnotationPatch.Null,
                mutationId = "null",
            )
            val omitted = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
            assertFalse("text" in omitted)
            assertFalse("reaction" in omitted)
            val nulled = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
            assertFalse("text" in nulled)
            assertTrue(nulled["reaction"]!!.toString() == "null")
        } finally {
            server.close()
        }
    }

    @Test
    fun createReactionUsesOnlyOpenApiFieldsAndRetainsPageZero() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            server.enqueue(MockResponse.Builder().code(201).body(annotationJson("new", reaction = "excited")).build())
            val repository = ProductRepository(
                ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()),
            )
            repository.createUserBookAnnotation(
                userBookId = "book",
                text = "  a note  ",
                reaction = " excited ",
                audience = UserBookAnnotationAudience.Private,
                page = 0,
                readingRecordId = "record",
                mutationId = "mutation",
            )
            val body = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
            assertEquals(
                setOf("text", "reaction", "visibility", "clubBookIds", "page", "readingRecordId", "clientMutationId"),
                body.keys,
            )
            assertEquals("a note", body["text"]!!.toString().trim('"'))
            assertEquals("excited", body["reaction"]!!.toString().trim('"'))
            assertEquals("0", body["page"]!!.toString())
            assertEquals("record", body["readingRecordId"]!!.toString().trim('"'))
            assertEquals("mutation", body["clientMutationId"]!!.toString().trim('"'))
        } finally {
            server.close()
        }
    }

    @Test
    fun createReactionRejectsUnknownOrMismatchedAnnotationInputsBeforeTransport() = runBlocking {
        val server = MockWebServer()
        server.start()
        try {
            val repository = ProductRepository(
                ApiClient(server.url("/"), OkHttpClient(), InMemoryCredentialStore()),
            )
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.createUserBookAnnotation(userBookId = "book", reaction = "future")
                }
            }
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking {
                    repository.createUserBookAnnotation(userBookId = "book", reaction = "excited", readingRecordId = "record")
                }
            }
            assertEquals(0, server.requestCount)
        } finally {
            server.close()
        }
    }

    @Test
    fun commentaryLimitCountsUnicodeScalarsAndTruncatesWithoutSplittingEmoji() {
        val emoji = "\uD83D\uDC9B"
        val atLimit = emoji.repeat(2_000)
        val overLimit = atLimit + emoji

        assertTrue(atLimit.hasAtMostCodePoints(2_000))
        assertFalse(overLimit.hasAtMostCodePoints(2_000))
        val truncated = overLimit.takeCodePoints(2_000)
        assertEquals(atLimit, truncated)
        assertEquals(2_000, truncated.codePointCount(0, truncated.length))
    }

    @Test
    fun pageReactionRangesIncludeBothBoundariesAndSinglePageDefaultsToStart() {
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
    fun mergedFeedKeepsLegacyAndPageRowsInOrderAndJumpIncludesContainingRange() {
        val legacy = ReactionGroup(
            page = 42,
            rows = listOf(projection("legacy-42", 42, "2026-09-02T00:00:00Z")),
        )
        val exactPage = pageRow("page-42", page = 42, endPage = null, createdAt = "2026-09-03T00:00:00Z")
        val range = pageRow("page-range", page = 12, endPage = 14, createdAt = "2026-09-01T00:00:00Z")

        val sections = mergedReactionSections(
            legacyGroups = listOf(legacy),
            pageRows = listOf(exactPage, range),
            sort = ReactionsSort.BookOrder,
        )

        assertEquals(listOf("page-range", "page-42"), sections.flatMap { it.pageRows }.map { it.reactionId })
        assertEquals(listOf("legacy-42"), sections.first { it.page == 42 }.legacyRows.map { it.annotationId })
        assertEquals(listOf("page-range"), mergedReactionSectionsOnPage(13, sections)
            .flatMap { it.pageRows }
            .map { it.reactionId })
        val mergedPage = sections.first { it.page == 42 }
        assertTrue(mergedReactionSectionRows(mergedPage, expanded = false).legacyRows.isEmpty())
        assertTrue(mergedReactionSectionRows(mergedPage, expanded = false).pageRows.isEmpty())
        assertEquals(listOf("legacy-42"), mergedReactionSectionRows(mergedPage, expanded = true).legacyRows.map { it.annotationId })
        assertEquals(listOf("page-42"), mergedReactionSectionRows(mergedPage, expanded = true).pageRows.map { it.reactionId })

        val explicitSingleSections = mergedReactionSections(
            legacyGroups = listOf(legacy),
            pageRows = listOf(pageRow("page-42-explicit-single", page = 42, endPage = 42)),
            sort = ReactionsSort.BookOrder,
        )
        assertEquals(1, explicitSingleSections.size)
        assertNull(explicitSingleSections.single().pageEnd)
    }

    @Test
    fun pageReactionPrivacyFilterExcludesPrivateRowsFromSharedProjection() {
        val private = pageRow("private", page = 1, endPage = null, visibility = PageReactionVisibility.Private)
        val shared = pageRow("shared", page = 2, endPage = null, visibility = PageReactionVisibility.AllClubs)

        assertEquals(
            listOf("shared"),
            pageReactionRowsForPrivacy(listOf(private, shared), ReactionsPrivacyFilter.Shared)
                .map { it.reactionId },
        )
        assertEquals(
            listOf("private"),
            pageReactionRowsForPrivacy(listOf(private, shared), ReactionsPrivacyFilter.Private)
                .map { it.reactionId },
        )
    }

    @Test
    fun emojiChangesSemanticFingerprintAndOmittedEmojiMatchesNone() {
        val text = { emoji: String? -> PageReactionContentInput.Text("hi", emoji) }

        assertTrue(text("\uD83D\uDD25").semanticFingerprint() != text("\uD83D\uDC4F").semanticFingerprint())
        assertTrue(text("\uD83D\uDD25").semanticFingerprint() != text(null).semanticFingerprint())
        assertEquals(text(null).semanticFingerprint(), text(null).semanticFingerprint())
    }

    @Test
    fun fingerprintSeparatesTextAndEmojiDelimiters() {
        val first = PageReactionContentInput.Text("a|b", emoji = "c")
        val second = PageReactionContentInput.Text("a", emoji = "b|c")

        assertTrue(first.semanticFingerprint() != second.semanticFingerprint())
    }

    @Test
    fun characterLimitCountsCodePointsOfTextAndEmoji() {
        val emoji = "\uD83D\uDE00"
        assertEquals(3, pageReactionCharacterCount("ab", emoji))
        assertEquals("a".repeat(199), limitedPageReactionText("a".repeat(250), emoji))
        assertEquals("a".repeat(200), limitedPageReactionText("a".repeat(250), null))
    }

    private fun annotation(
        id: String,
        reaction: String?,
        text: String?,
        page: Int?,
        visibility: String = "private",
    ) = UserBookAnnotation(
        annotationId = id,
        ownerUserBookId = "book",
        reaction = reaction,
        text = text,
        page = page,
        visibility = visibility,
        clubBookIds = if (visibility == "club") listOf("club-book") else emptyList(),
        createdAt = "2026-09-01T00:00:00Z",
        updatedAt = "2026-09-01T00:00:00Z",
    )

    private fun projection(id: String, page: Int?, createdAt: String) = ReactionProjection(
        annotationId = id,
        reaction = ReactionKind.Excited,
        text = null,
        page = page,
        totalPagesSnapshot = 300,
        audience = null,
        membershipId = null,
        authorName = null,
        authorAvatarPreset = null,
        isViewer = true,
        profileRestricted = false,
        notesRestricted = false,
        createdAt = createdAt,
        updatedAt = createdAt,
    )

    private fun pageRow(
        id: String,
        page: Int,
        endPage: Int?,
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

    private fun shared(id: String, membership: String, reaction: String, restricted: Boolean) =
        SharedClubBookAnnotation(
            annotationId = id,
            author = SharedClubBookAnnotationAuthor(
                membershipId = membership,
                profile = SharedClubBookAnnotationProfile("user-$membership", "Reader", null),
            ),
            reaction = reaction,
            notesRestricted = restricted,
            createdAt = "2026-09-01T00:00:00Z",
            updatedAt = "2026-09-01T00:00:00Z",
        )

    private fun annotationJson(id: String, reaction: String?): String =
        """{"annotationId":"$id","ownerUserBookId":"book","text":null,"reaction":${reaction?.let { "\"$it\"" } ?: "null"},"visibility":"private","clubBookIds":[],"page":null,"totalPagesSnapshot":null,"createdAt":"2026-09-01T00:00:00Z","updatedAt":"2026-09-01T00:00:00Z"}"""
}
