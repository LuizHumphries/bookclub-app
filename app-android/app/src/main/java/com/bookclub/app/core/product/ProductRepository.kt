package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiBinaryResponse
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.network.executeEmpty
import com.bookclub.app.core.settings.ProgressHistorySort
import java.util.UUID
import java.util.LinkedHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** A malformed or runaway page chain is a visible load failure, never a partial success. */
class ProductPaginationException(message: String) : IllegalStateException(message)

class ProductRepository(private val client: ApiClient) {
    /** PageReaction transport stays typed in one service while the session owns UI projection. */
    private val pageReactionService: PageReactionService by lazy { PageReactionService(client) }
    /*
     * Club image references contain the server's updatedAt revision. Keeping a small
     * revision-keyed cache avoids downloading the same original for Home and Club detail,
     * while the bound prevents a few large originals from becoming an unbounded heap cache.
     */
    private val clubImageCache = object : LinkedHashMap<String, String>(CLUB_IMAGE_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > CLUB_IMAGE_CACHE_LIMIT
    }
    private val clubImageCacheLock = Any()
    private val clubImageLoadSemaphore = Semaphore(CLUB_IMAGE_MAX_CONCURRENCY)

    suspend fun getBadges(): BadgesResponse = client.executeDecoded(OperationId.GET_BADGES)

    suspend fun getReadingStats(): ReadingStats = client.executeDecoded(OperationId.GET_READING_STATS)

    /** Days with activity in [from, to] (inclusive, at most 62 days), in the reader's timezone. */
    suspend fun getReadingCalendar(from: java.time.LocalDate, to: java.time.LocalDate): ReadingCalendar =
        client.executeDecoded(
            OperationId.GET_READING_CALENDAR,
            queryParameters = listOf("from" to from.toString(), "to" to to.toString()),
        )

    suspend fun getEngagementSettings(): EngagementSettings =
        client.executeDecoded(OperationId.GET_ENGAGEMENT_SETTINGS)

    suspend fun updateEngagementSettings(
        timeZone: String? = null,
        streakReminderEnabled: Boolean? = null,
        streakReminderLocalHour: Int? = null,
        newClubBookNotificationsEnabled: Boolean? = null,
        milestoneNotificationEnabled: Boolean? = null,
        lastPresentedChangelogSequence: Int? = null,
        mutationId: String = mutationId(),
    ): EngagementSettings = client.executeDecoded(
        operation = OperationId.UPDATE_ENGAGEMENT_SETTINGS,
        jsonBody = buildJsonObject {
            timeZone?.let { put("timeZone", it) }
            streakReminderEnabled?.let { put("streakReminderEnabled", it) }
            streakReminderLocalHour?.let { put("streakReminderLocalHour", it) }
            newClubBookNotificationsEnabled?.let { put("newClubBookNotificationsEnabled", it) }
            milestoneNotificationEnabled?.let { put("milestoneNotificationEnabled", it) }
            lastPresentedChangelogSequence?.let { put("lastPresentedChangelogSequence", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun markBadgeSeen(badgeId: String, mutationId: String): BadgeSeenReceipt =
        client.executeDecoded(
            operation = OperationId.MARK_BADGE_SEEN,
            pathParameters = mapOf("badgeId" to badgeId),
            jsonBody = mutationBody(mutationId),
        )

    suspend fun listUserBooks(pageLimit: Int = MAX_PAGES): List<UserBook> = allPages(
        operation = OperationId.LIST_USER_BOOKS,
        pageLimit = pageLimit,
        itemIdentity = UserBook::id,
    )

    suspend fun listReadingRecords(pageLimit: Int = MAX_PAGES): List<ReadingRecord> = allPages(
        operation = OperationId.LIST_READING_RECORDS,
        pageLimit = pageLimit,
        itemIdentity = ReadingRecord::id,
    )

    suspend fun listPastReadReviews(
        clubId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<PastReadReview> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val reviews = mutableListOf<PastReadReview>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: PastReadReviewsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_PAST_READ_REVIEWS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listPastReadReviews returned page ${response.page}; expected $page")
            }
            validatePageProgress(
                "listPastReadReviews",
                page,
                response.reviews,
                seenItemIdentities,
            ) { review -> "${review.clubBookId}:${review.membershipId}" }
            reviews += response.reviews
            if (response.hasNextPage && response.reviews.isEmpty()) {
                throw ProductPaginationException("listPastReadReviews returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listPastReadReviews exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return reviews
    }

    private suspend inline fun <reified T> allPages(
        operation: OperationId,
        pathParameters: Map<String, String> = emptyMap(),
        pageLimit: Int,
        noinline itemIdentity: (T) -> String,
    ): List<T> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val result = mutableListOf<T>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        while (page <= maximumPages) {
            val response: PagedResponse<T> = client.executeDecoded(
                operation = operation,
                pathParameters = pathParameters,
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException(
                    "${operation.wireName} returned page ${response.page}; expected $page"
                )
            }
            validatePageProgress(operation.wireName, page, response.items, seenItemIdentities, itemIdentity)
            result += response.items
            if (!response.hasNextPage) break
            if (response.items.isEmpty()) {
                throw ProductPaginationException(
                    "${operation.wireName} returned an empty page with hasNextPage=true"
                )
            }
            if (page == maximumPages) {
                throw ProductPaginationException(
                    "${operation.wireName} exceeded the $MAX_PAGES page safety limit"
                )
            }
            page += 1
        }
        return result
    }

    /**
     * A truthful page number is not enough: a broken cursor can repeat page contents forever.
     * Every paginated product response must make identity progress across pages.
     */
    private fun <T> validatePageProgress(
        operation: String,
        page: Int,
        items: List<T>,
        seenItemIdentities: MutableSet<String>,
        itemIdentity: (T) -> String,
    ) {
        val identities = items.map(itemIdentity)
        if (identities.any(String::isBlank)) {
            throw ProductPaginationException("$operation returned an item without a stable identity on page $page")
        }
        if (identities.size != identities.toSet().size) {
            throw ProductPaginationException("$operation returned duplicate item identities on page $page")
        }
        if (identities.any(seenItemIdentities::contains)) {
            throw ProductPaginationException("$operation returned an item from an earlier page on page $page")
        }
        seenItemIdentities += identities
    }

    suspend fun getUserBook(id: String): UserBook = client.executeDecoded(
        OperationId.GET_USER_BOOK,
        pathParameters = mapOf("userBookId" to id),
    )

    suspend fun listUserBookAnnotations(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<UserBookAnnotation> = allPages(
        operation = OperationId.LIST_USER_BOOK_ANNOTATIONS,
        pathParameters = mapOf("userBookId" to userBookId),
        pageLimit = pageLimit,
        itemIdentity = UserBookAnnotation::annotationId,
    )

    suspend fun listUserBookPageReactions(
        userBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIUserBookPageReaction> = pageReactionService.listUserBookReactions(userBookId, pageLimit)

    suspend fun listClubBookPageReactions(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<APIClubBookPageReaction> = pageReactionService.listClubBookReactions(clubId, clubBookId, pageLimit)

    suspend fun getUserBookPageReactionMedia(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
    ): ApiBinaryResponse = pageReactionService.getMedia(userBookId, bookPage, reactionId)

    suspend fun getClubBookPageReactionMedia(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
    ): ApiBinaryResponse = pageReactionService.getMedia(clubId, clubBookId, bookPage, reactionId)

    suspend fun createUserBookPageReaction(
        userBookId: String,
        bookPage: Int,
        bookPageEnd: Int? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIUserBookPageReaction = pageReactionService.createOwner(
        userBookId = userBookId,
        bookPage = bookPage,
        bookPageEnd = bookPageEnd,
        content = content,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    suspend fun createClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        bookPageEnd: Int? = null,
        content: PageReactionContentInput,
        visibility: PageReactionVisibility = PageReactionVisibility.Club,
        clubBookIds: List<String>? = null,
        mutationId: String,
    ): APIClubBookPageReaction = pageReactionService.createClub(
        clubId = clubId,
        clubBookId = clubBookId,
        bookPage = bookPage,
        bookPageEnd = bookPageEnd,
        content = content,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    suspend fun updateUserBookPageReactionAudience(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIUserBookPageReaction = pageReactionService.updateOwner(
        userBookId = userBookId,
        bookPage = bookPage,
        reactionId = reactionId,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    suspend fun updateClubBookPageReactionAudience(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
        visibility: PageReactionVisibility,
        clubBookIds: List<String> = emptyList(),
        mutationId: String,
    ): APIClubBookPageReaction = pageReactionService.updateClub(
        clubId = clubId,
        clubBookId = clubBookId,
        bookPage = bookPage,
        reactionId = reactionId,
        visibility = visibility,
        clubBookIds = clubBookIds,
        clientMutationId = mutationId,
    )

    suspend fun deleteUserBookPageReaction(
        userBookId: String,
        bookPage: Int,
        reactionId: String,
        mutationId: String,
    ) = pageReactionService.deleteOwner(userBookId, bookPage, reactionId, mutationId)

    suspend fun deleteClubBookPageReaction(
        clubId: String,
        clubBookId: String,
        bookPage: Int,
        reactionId: String,
        mutationId: String,
    ) = pageReactionService.deleteClub(clubId, clubBookId, bookPage, reactionId, mutationId)

    suspend fun createUserBookAnnotation(
        userBookId: String,
        text: String? = null,
        reaction: String? = null,
        audience: UserBookAnnotationAudience = UserBookAnnotationAudience.AllClubs,
        page: Int? = null,
        readingRecordId: String? = null,
        sharedWithCommunity: Boolean = false,
        kind: String = AnnotationKind.NOTE,
        mutationId: String = mutationId(),
    ): UserBookAnnotation {
        require(kind == AnnotationKind.NOTE || kind == AnnotationKind.REVIEW) { "annotation kind is unknown" }
        val trimmedText = text?.trim()?.takeIf(String::isNotEmpty)
        val normalizedReaction = reaction?.trim()?.takeIf(String::isNotEmpty)
        require(trimmedText != null || normalizedReaction != null) { "annotation needs text or reaction" }
        val isReview = kind == AnnotationKind.REVIEW
        require(!isReview || trimmedText != null) { "a review needs text" }
        require(
            trimmedText == null ||
                trimmedText.hasAtMostCodePoints(
                    if (isReview) AnnotationKind.REVIEW_MAX_CODE_POINTS else AnnotationKind.NOTE_MAX_CODE_POINTS,
                ),
        ) { "annotation text is too long" }
        require(normalizedReaction == null || normalizedReaction in setOf("excited", "moved", "surprised", "confused", "sad")) {
            "annotation reaction is not supported"
        }
        require(audience.visibility != UserBookAnnotationVisibility.Unknown) { "annotation audience is unknown" }
        require(page == null || page >= 0) { "annotation page must be non-negative" }
        require(page != null || readingRecordId == null) { "whole-book annotation cannot include a reading record" }
        require(page == null || !readingRecordId.isNullOrBlank()) { "page annotation needs a reading record" }
        require(!sharedWithCommunity || audience.visibility != UserBookAnnotationVisibility.Private) {
            "a private note cannot be shared with the community"
        }
        return client.executeDecoded(
            operation = OperationId.CREATE_USER_BOOK_ANNOTATION,
            pathParameters = mapOf("userBookId" to userBookId),
            jsonBody = buildJsonObject {
                trimmedText?.let { put("text", it) }
                normalizedReaction?.let { put("reaction", it) }
                if (isReview) put("kind", kind)
                put("visibility", audience.visibility.wireValue)
                put("clubBookIds", JsonArray(audience.canonicalClubBookIds.map(::JsonPrimitive)))
                page?.let { put("page", it) }
                readingRecordId?.let { put("readingRecordId", it) }
                if (sharedWithCommunity) put("sharedWithCommunity", true)
                put("clientMutationId", mutationId)
            }.toString(),
        )
    }

    suspend fun createPrivateUserBookAnnotation(
        userBookId: String,
        text: String,
        mutationId: String = mutationId(),
    ): UserBookAnnotation = createUserBookAnnotation(
        userBookId = userBookId,
        text = text,
        audience = UserBookAnnotationAudience.Private,
        mutationId = mutationId,
    )

    suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: String,
        audience: UserBookAnnotationAudience? = null,
        mutationId: String = mutationId(),
    ): UserBookAnnotation = updateUserBookAnnotation(
        userBookId = userBookId,
        annotationId = annotationId,
        text = AnnotationPatch.Value(text),
        audience = audience,
        mutationId = mutationId,
    )

    /**
     * PATCH accepts omission, an explicit null, or a replacement for both optional
     * annotation fields. Keeping this at the repository boundary avoids placeholder
     * text and lets reaction deletion preserve attached commentary.
     */
    suspend fun updateUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        text: AnnotationPatch = AnnotationPatch.Omit,
        reaction: AnnotationPatch = AnnotationPatch.Omit,
        audience: UserBookAnnotationAudience? = null,
        sharedWithCommunity: Boolean? = null,
        mutationId: String = mutationId(),
    ): UserBookAnnotation = client.executeDecoded(
        operation = OperationId.UPDATE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = buildJsonObject {
            when (text) {
                AnnotationPatch.Omit -> Unit
                AnnotationPatch.Null -> put("text", JsonNull)
                is AnnotationPatch.Value -> put("text", text.value)
            }
            when (reaction) {
                AnnotationPatch.Omit -> Unit
                AnnotationPatch.Null -> put("reaction", JsonNull)
                is AnnotationPatch.Value -> put("reaction", reaction.value)
            }
            audience?.let {
                put("visibility", it.visibility.wireValue)
                put("clubBookIds", JsonArray(it.canonicalClubBookIds.map(::JsonPrimitive)))
            }
            sharedWithCommunity?.let { put("sharedWithCommunity", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun deleteUserBookAnnotation(
        userBookId: String,
        annotationId: String,
        mutationId: String = mutationId(),
    ) = client.executeEmpty(
        operation = OperationId.DELETE_USER_BOOK_ANNOTATION,
        pathParameters = mapOf("userBookId" to userBookId, "annotationId" to annotationId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun searchBooks(query: String, page: Int, limit: Int = 20): PagedResponse<SearchBook> =
        client.executeDecoded(
            OperationId.SEARCH_BOOKS,
            queryParameters = listOf(
                "query" to query,
                "page" to page.toString(),
                "limit" to limit.toString(),
            ),
        )

    suspend fun listBookCommunityNotes(
        bookId: String,
        page: Int,
        limit: Int = 20,
        kind: String? = null,
    ): PagedResponse<CommunityNote> =
        client.executeDecoded(
            OperationId.LIST_BOOK_COMMUNITY_NOTES,
            pathParameters = mapOf("id" to bookId),
            queryParameters = listOf("page" to page.toString(), "limit" to limit.toString()) +
                listOfNotNull(kind?.let { "kind" to it }),
        )

    suspend fun addUserBook(externalId: String, mutationId: String = mutationId()): UserBook =
        client.executeDecoded(
            OperationId.CREATE_USER_BOOK,
            jsonBody = body(
                "source" to JsonPrimitive("google_books"),
                "externalId" to JsonPrimitive(externalId),
                "clientMutationId" to JsonPrimitive(mutationId),
            ),
        )

    suspend fun updateUserBook(
        id: String,
        rating: Double? = null,
        includeRating: Boolean = false,
        mutationId: String = mutationId(),
    ): UserBook {
        val request = buildJsonObject {
            put("clientMutationId", mutationId)
            if (includeRating) put("rating", rating?.let(::JsonPrimitive) ?: JsonNull)
        }
        return client.executeDecoded(
            OperationId.UPDATE_USER_BOOK,
            pathParameters = mapOf("userBookId" to id),
            jsonBody = request.toString(),
        )
    }

    suspend fun deleteUserBook(id: String, mutationId: String = mutationId()) = client.executeEmpty(
        OperationId.DELETE_USER_BOOK,
        pathParameters = mapOf("userBookId" to id),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun createReadingRecord(id: String, mutationId: String = mutationId()): ReadingRecord =
        client.executeDecoded(
            OperationId.CREATE_READING_RECORD,
            pathParameters = mapOf("userBookId" to id),
            jsonBody = body(
                "entryMode" to JsonPrimitive("live"),
                "clientMutationId" to JsonPrimitive(mutationId),
            ),
        )

    suspend fun recordProgress(
        recordId: String,
        page: Int,
        mutationId: String = mutationId(),
        readAt: PartialDate? = null,
        // The reader's today for the future-date check; callers working in the profile time zone
        // pass their own so the device-local default cannot reject a valid profile-local day.
        today: java.time.LocalDate = PartialDate.todayLocal(),
    ): ReadingRecord = client.executeDecoded(
        OperationId.RECORD_READING_PROGRESS,
        pathParameters = mapOf("readingRecordId" to recordId),
        jsonBody = buildJsonObject {
            put("page", page)
            readAt?.let {
                require(it.isSelectable(today)) { "readAt cannot be in the future" }
                put("readAt", it.wireValue)
                put("readAtPrecision", it.precision.wireValue)
            }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun progressHistory(
        recordId: String,
        order: ProgressHistorySort,
        page: Int,
        limit: Int = ProgressHistoryPageSize,
    ): ProgressHistory = client.executeDecoded(
        OperationId.GET_READING_RECORD,
        pathParameters = mapOf("readingRecordId" to recordId),
        queryParameters = listOf(
            "page" to page.toString(),
            "limit" to limit.toString(),
            "order" to order.wireValue,
        ),
    )

    suspend fun transitionReading(
        recordId: String,
        transition: ReadingTransition,
        mutationId: String = mutationId(),
    ): ReadingRecord = client.executeDecoded(
        transition.operation,
        pathParameters = mapOf("readingRecordId" to recordId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun deleteReadingRecord(recordId: String, mutationId: String = mutationId()) =
        client.executeEmpty(
            OperationId.DELETE_READING_RECORD,
            pathParameters = mapOf("readingRecordId" to recordId),
            jsonBody = mutationBody(mutationId),
        )

    suspend fun confirmImportedReadingRecord(
        readingRecordId: String,
        mutationId: String = mutationId(),
    ): ReadingRecord = client.executeDecoded(
        OperationId.CONFIRM_IMPORTED_READING_RECORD,
        pathParameters = mapOf("readingRecordId" to readingRecordId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun listClubSummaries(): List<ClubSummary> {
        val summaries = client
            .executeDecoded<List<ClubListItemResponse>>(OperationId.LIST_CLUBS)
            .map(ClubListItemResponse::toSummary)
        // Home renders the summary's Club mark, so hydrate this response shape too.
        return hydrateClubSummaries(summaries)
    }

    /** Compatibility projection for callers that only need the Club identity. */
    suspend fun listClubs(): List<Club> = listClubSummaries().map(ClubSummary::club)

    suspend fun getClub(id: String): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.GET_CLUB,
            pathParameters = mapOf("clubId" to id),
        )
    )

    suspend fun getClubImage(clubId: String, revision: String? = null): ClubImageResponse =
        client.executeDecoded(
            operation = OperationId.GET_CLUB_IMAGE,
            pathParameters = mapOf("clubId" to clubId),
            queryParameters = revision?.let { listOf("v" to it) }.orEmpty(),
        )

    suspend fun getClubLeaderboard(
        clubId: String,
        metric: String = "tracked_pages",
    ): ClubLeaderboard = client.executeDecoded(
        OperationId.GET_CLUB_LEADERBOARD,
        pathParameters = mapOf("clubId" to clubId),
        queryParameters = listOf("metric" to metric),
    )

    suspend fun submitSafetyReport(
        target: SafetyReportTarget,
        reason: SafetyReportReason,
        explanation: String? = null,
        mutationId: String,
    ): SafetyReportReceipt {
        require(target.clubId?.isNotBlank() != false)
        return client.executeDecoded(
            OperationId.CREATE_SAFETY_REPORT,
            jsonBody = buildJsonObject {
                put("target", buildJsonObject {
                    put("type", target.type)
                    target.clubId?.let { put("clubId", it) }
                    when (target) {
                        is SafetyReportTarget.CommunityNote -> {
                            put("bookId", target.bookId)
                            put("noteId", target.noteId)
                        }
                        is SafetyReportTarget.SharedNote -> {
                            put("clubBookId", target.clubBookId)
                            put("membershipId", target.membershipId)
                            put("annotationId", target.annotationId)
                        }
                        is SafetyReportTarget.PageReaction -> {
                            put("clubBookId", target.clubBookId)
                            put("membershipId", target.membershipId)
                            put("reactionId", target.reactionId)
                        }
                        is SafetyReportTarget.MemberProfile -> put("membershipId", target.membershipId)
                        is SafetyReportTarget.ClubDetails -> Unit
                    }
                })
                put("reason", reason.wireValue)
                explanation?.let { put("explanation", it) }
                put("clientMutationId", mutationId)
            }.toString(),
            requiredResponseFields = setOf("closedAt"),
        )
    }

    suspend fun getSafetyReport(reportId: String): SafetyReportReceipt = client.executeDecoded(
        OperationId.GET_SAFETY_REPORT,
        pathParameters = mapOf("reportId" to reportId),
        requiredResponseFields = setOf("closedAt"),
    )

    suspend fun getClubSnapshot(id: String): ClubSnapshot = coroutineScope {
        val club = async { getClub(id) }
        val memberships = async { listClubMemberships(id) }
        val books = async { listClubBooks(id) }
        val readings = async { listClubReadings(id) }
        val membershipResult = memberships.await()
        val bookResult = books.await()
        ClubSnapshot(
            club = club.await(),
            memberships = membershipResult.memberships,
            membershipPolicy = membershipResult.policy,
            books = bookResult.clubBooks,
            bookPolicy = bookResult.policy,
            readings = readings.await(),
        )
    }

    /**
     * Mirrors the iOS club-list fan-out: the list response remains useful even when one
     * of its supporting member/book/reading requests fails. Detail refreshes stay strict
     * through [getClubSnapshot].
     */
    suspend fun getClubSummarySnapshot(club: Club): ClubSnapshot = coroutineScope {
        val hydratedClub = hydrateClubImage(club)
        val memberships = async { runCatching { listClubMemberships(club.id) } }
        val books = async { runCatching { listClubBooks(club.id) } }
        val readings = async { runCatching { listClubReadings(club.id) } }
        val membershipResult = memberships.await().getOrNull()
        val bookResult = books.await().getOrNull()
        ClubSnapshot(
            club = hydratedClub,
            memberships = membershipResult?.memberships.orEmpty(),
            membershipPolicy = membershipResult?.policy,
            books = bookResult?.clubBooks.orEmpty(),
            bookPolicy = bookResult?.policy,
            readings = readings.await().getOrDefault(emptyList()),
        )
    }

    suspend fun createClub(
        name: String,
        description: String?,
        image: String?,
        readingMode: String = "free_choice",
        sharedReadingDurationDays: Int = 30,
        lateJoinPolicy: String = "wait_for_next",
        allowsReadingImport: Boolean = true,
        mutationId: String = mutationId(),
    ): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.CREATE_CLUB,
            jsonBody = buildJsonObject {
                put("name", name)
                description?.let { put("description", it) }
                image?.let { put("image", it) }
                put("clientMutationId", mutationId)
                put("readingMode", readingMode)
                if (readingMode == "shared_reading") {
                    put("sharedReadingDurationDays", sharedReadingDurationDays)
                    put("lateJoinPolicy", lateJoinPolicy)
                }
                put("allowsReadingImport", allowsReadingImport)
            }.toString(),
        )
    )

    suspend fun updateClub(
        id: String,
        name: String? = null,
        description: String? = null,
        image: String? = null,
        includeDescription: Boolean = false,
        includeImage: Boolean = false,
        allowsReadingImport: Boolean? = null,
        readingMode: String? = null,
        sharedReadingDurationDays: Int? = null,
        lateJoinPolicy: String? = null,
        mutationId: String = mutationId(),
    ): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.UPDATE_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = buildJsonObject {
                name?.let { put("name", it) }
                if (includeDescription) put("description", description?.let(::JsonPrimitive) ?: JsonNull)
                if (includeImage) put("image", image?.let(::JsonPrimitive) ?: JsonNull)
                allowsReadingImport?.let { put("allowsReadingImport", it) }
                readingMode?.let { put("readingMode", it) }
                sharedReadingDurationDays?.let { put("sharedReadingDurationDays", it) }
                lateJoinPolicy?.let { put("lateJoinPolicy", it) }
                put("clientMutationId", mutationId)
            }.toString(),
        )
    )

    suspend fun deleteClub(id: String, mutationId: String = mutationId()) = client.executeEmpty(
        OperationId.DELETE_CLUB,
        pathParameters = mapOf("clubId" to id),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun closeClub(id: String, mutationId: String): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.CLOSE_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = mutationBody(mutationId),
        )
    )

    suspend fun reopenClub(id: String, mutationId: String): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.REOPEN_CLUB,
            pathParameters = mapOf("clubId" to id),
            jsonBody = mutationBody(mutationId),
        )
    )

    suspend fun leaveClub(id: String, mutationId: String) = client.executeEmpty(
        OperationId.LEAVE_CLUB,
        pathParameters = mapOf("clubId" to id),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun listClubMemberships(id: String): ClubMembershipsResponse = client.executeDecoded(
        OperationId.LIST_CLUB_MEMBERSHIPS,
        pathParameters = mapOf("clubId" to id),
    )

    suspend fun changeMembership(
        clubId: String,
        membershipId: String,
        action: MembershipMutation,
        mutationId: String = mutationId(),
    ): ClubMembership = client.executeDecoded(
        action.operation,
        pathParameters = mapOf("clubId" to clubId, "membershipId" to membershipId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun removeMembership(
        clubId: String,
        membershipId: String,
        mutationId: String = mutationId(),
    ) = client.executeEmpty(
        OperationId.REMOVE_CLUB_MEMBERSHIP,
        pathParameters = mapOf("clubId" to clubId, "membershipId" to membershipId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun listClubBooks(id: String, pageLimit: Int = MAX_PAGES): ClubBooksResponse {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val books = mutableListOf<ClubBook>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: ClubBooksResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_CLUB_BOOKS,
                pathParameters = mapOf("clubId" to id),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listClubBooks returned page ${response.page}; expected $page")
            }
            validatePageProgress("listClubBooks", page, response.clubBooks, seenItemIdentities, ClubBook::id)
            books += response.clubBooks
            if (response.hasNextPage && response.clubBooks.isEmpty()) {
                throw ProductPaginationException("listClubBooks returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listClubBooks exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return response.copy(clubBooks = books, page = 1, hasNextPage = false)
    }

    suspend fun createClubBook(
        clubId: String,
        externalId: String,
        mutationId: String = mutationId(),
    ): ClubBook = client.executeDecoded(
        OperationId.CREATE_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = body(
            "source" to JsonPrimitive("google_books"),
            "externalId" to JsonPrimitive(externalId),
            "clientMutationId" to JsonPrimitive(mutationId),
        ),
    )

    suspend fun createPastReadClubBook(
        clubId: String,
        externalId: String,
        mutationId: String = mutationId(),
        memberCompletionSelection: String = "all_read",
        notReadMembershipIds: List<String> = emptyList(),
        readOn: PartialDate? = null,
        rereadMembershipIds: List<String> = emptyList(),
    ): ClubBook = client.executeDecoded(
        OperationId.CREATE_PAST_READ_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            require(memberCompletionSelection in setOf("all_read", "some_not_read")) {
                "unsupported member completion selection"
            }
            if (memberCompletionSelection == "some_not_read") {
                require(notReadMembershipIds.isNotEmpty()) { "some_not_read requires members" }
            }
            readOn?.let {
                require(it.isSelectable()) { "readOn cannot be in the future" }
                put("readOn", it.wireValue)
                put("readOnPrecision", it.precision.wireValue)
            }
            put("source", "google_books")
            put("externalId", externalId)
            put("memberCompletion", buildJsonObject {
                put("selection", memberCompletionSelection)
                if (memberCompletionSelection == "some_not_read") {
                    put("notReadMembershipIds", JsonArray(notReadMembershipIds.distinct().map(::JsonPrimitive)))
                }
            })
            if (rereadMembershipIds.isNotEmpty()) {
                put("rereadMembershipIds", JsonArray(rereadMembershipIds.distinct().map(::JsonPrimitive)))
            }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun resolvePastReadReview(
        clubId: String,
        clubBookId: String,
        outcome: String,
        mutationId: String = mutationId(),
    ): PastReadReview = client.executeDecoded(
        OperationId.RESOLVE_PAST_READ_REVIEW,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = buildJsonObject {
            require(outcome in setOf("read", "not_read")) { "unsupported Past Read outcome" }
            put("outcome", outcome)
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun finishClubBook(
        clubId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): ClubBook = client.executeDecoded(
        OperationId.FINISH_CLUB_BOOK,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun extendClubBookGrace(
        clubId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): ClubBook = client.executeDecoded(
        OperationId.EXTEND_CLUB_BOOK_GRACE,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun mutateClubBook(
        clubId: String,
        clubBookId: String,
        mutation: ClubBookMutation,
        mutationId: String,
    ): ClubBook = client.executeDecoded(
        mutation.operation,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun deleteClubBook(clubId: String, clubBookId: String, mutationId: String) =
        client.executeEmpty(
            OperationId.DELETE_CLUB_BOOK,
            pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
            jsonBody = mutationBody(mutationId),
        )

    suspend fun sharedClubBook(
        clubId: String,
        clubBookId: String,
    ): List<SharedClubBookEntry> {
        val shared = client.executeDecoded<List<SharedClubBookEntry>>(
            OperationId.LIST_CLUB_BOOK_SHARED,
            pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        )
        val annotations = listClubBookAnnotations(clubId, clubBookId)
        val annotationsByMembership = annotations.groupBy(SharedClubBookAnnotation::membershipId)
        val sharedMemberships = shared.mapTo(mutableSetOf(), SharedClubBookEntry::membershipId)

        val merged = shared.map { member ->
            val memberAnnotations = annotationsByMembership[member.membershipId].orEmpty()
            val profile = memberAnnotations.firstOrNull { it.profileRestricted }?.user
                ?: memberAnnotations.firstOrNull()?.user
            val notesRestricted = member.notesRestricted || memberAnnotations.any { it.notesRestricted }
            member.copy(
                user = profile ?: member.user,
                notes = memberAnnotations.filter { !it.notesRestricted }.mapNotNull { it.text },
                notesRestricted = notesRestricted,
                annotations = memberAnnotations,
            )
        }.toMutableList()

        // An annotation author can be absent from shared metadata (for example, a
        // restricted member with no active ClubReading). Preserve the note and identity
        // while leaving rating and progress unknown instead of inventing values.
        val unknownMemberships = annotations
            .asSequence()
            .map(SharedClubBookAnnotation::membershipId)
            .filterNot(sharedMemberships::contains)
            .distinct()
        unknownMemberships.forEach { membershipId ->
            val memberAnnotations = annotationsByMembership[membershipId].orEmpty()
            val first = memberAnnotations.firstOrNull() ?: return@forEach
            merged += SharedClubBookEntry(
                membershipId = membershipId,
                user = memberAnnotations.firstOrNull { it.profileRestricted }?.user ?: first.user,
                rating = null,
                notes = memberAnnotations.filter { !it.notesRestricted }.mapNotNull { it.text },
                trackedPages = null,
                notesRestricted = memberAnnotations.any { it.notesRestricted },
                annotations = memberAnnotations,
            )
        }

        return merged
    }

    suspend fun listClubBookAnnotations(
        clubId: String,
        clubBookId: String,
        pageLimit: Int = MAX_PAGES,
    ): List<SharedClubBookAnnotation> = allPages(
        operation = OperationId.LIST_CLUB_BOOK_ANNOTATIONS,
        pathParameters = mapOf("clubId" to clubId, "clubBookId" to clubBookId),
        pageLimit = pageLimit,
        itemIdentity = SharedClubBookAnnotation::annotationId,
    )

    suspend fun listClubReadings(id: String): List<ClubReading> =
        client.executeDecoded<ClubReadingsResponse>(
            OperationId.LIST_CLUB_READINGS,
            pathParameters = mapOf("clubId" to id),
        ).readings

    suspend fun createClubReading(
        clubId: String,
        clubBookId: String,
        selection: String,
        readingRecordId: String?,
        mutationId: String = mutationId(),
    ): ClubReading = client.executeDecoded(
        OperationId.CREATE_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            put("selection", selection)
            put("clubBookId", clubBookId)
            readingRecordId?.let { put("readingRecordId", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun selectPendingClubReading(
        clubId: String,
        readingId: String,
        selection: String,
        readingRecordId: String? = null,
        mutationId: String = mutationId(),
    ): ClubReading = client.executeDecoded(
        OperationId.SELECT_PENDING_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = buildJsonObject {
            put("selection", selection)
            readingRecordId?.let { put("readingRecordId", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun activateClubReading(
        clubId: String,
        readingId: String,
        mutationId: String = mutationId(),
    ): ClubReading = client.executeDecoded(
        OperationId.ACTIVATE_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun listSharedReadingRounds(clubId: String, pageLimit: Int = MAX_PAGES): List<SharedReadingRound> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val rounds = mutableListOf<SharedReadingRound>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: SharedReadingRoundsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_SHARED_READING_ROUNDS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listSharedReadingRounds returned page ${response.page}; expected $page")
            }
            validatePageProgress(
                "listSharedReadingRounds",
                page,
                response.rounds,
                seenItemIdentities,
                SharedReadingRound::id,
            )
            rounds += response.rounds
            if (response.hasNextPage && response.rounds.isEmpty()) {
                throw ProductPaginationException("listSharedReadingRounds returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listSharedReadingRounds exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return rounds
    }

    suspend fun listSharedReadingPolls(clubId: String, pageLimit: Int = MAX_PAGES): List<SharedReadingPoll> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val polls = mutableListOf<SharedReadingPoll>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: SharedReadingPollsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_SHARED_READING_POLLS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listSharedReadingPolls returned page ${response.page}; expected $page")
            }
            validatePageProgress("listSharedReadingPolls", page, response.polls, seenItemIdentities, SharedReadingPoll::id)
            polls += response.polls
            if (response.hasNextPage && response.polls.isEmpty()) {
                throw ProductPaginationException("listSharedReadingPolls returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listSharedReadingPolls exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return polls
    }

    suspend fun getSharedReadingPoll(clubId: String, pollId: String): SharedReadingPoll =
        client.executeDecoded(
            OperationId.GET_SHARED_READING_POLL,
            pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        )

    suspend fun createSharedReadingPoll(
        clubId: String,
        clubBookIds: List<String>,
        mutationId: String = mutationId(),
    ): SharedReadingPoll {
        require(clubBookIds.size in 2..4 && clubBookIds.distinct().size == clubBookIds.size)
        return client.executeDecoded(
            OperationId.CREATE_SHARED_READING_POLL,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = buildJsonObject {
                put("clubBookIds", kotlinx.serialization.json.JsonArray(clubBookIds.map(::JsonPrimitive)))
                put("clientMutationId", mutationId)
            }.toString(),
        )
    }

    suspend fun castSharedReadingPollVote(
        clubId: String,
        pollId: String,
        clubBookId: String,
        mutationId: String = mutationId(),
    ): SharedReadingPoll = client.executeDecoded(
        OperationId.CAST_SHARED_READING_POLL_VOTE,
        pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        jsonBody = buildJsonObject {
            put("clubBookId", clubBookId)
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun cancelSharedReadingPoll(
        clubId: String,
        pollId: String,
        mutationId: String = mutationId(),
    ) = client.executeEmpty(
        OperationId.CANCEL_SHARED_READING_POLL,
        pathParameters = mapOf("clubId" to clubId, "pollId" to pollId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun createSharedReadingRound(
        clubId: String,
        clubBookId: String,
        startsAt: String? = null,
        durationDays: Int? = null,
        mutationId: String = mutationId(),
    ): SharedReadingRound = client.executeDecoded(
        OperationId.CREATE_SHARED_READING_ROUND,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = buildJsonObject {
            put("clubBookId", clubBookId)
            startsAt?.let { put("startsAt", it) }
            durationDays?.let { put("durationDays", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun getSharedReadingRound(clubId: String, roundId: String): SharedReadingRound =
        client.executeDecoded(
            OperationId.GET_SHARED_READING_ROUND,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        )

    suspend fun patchSharedReadingRound(
        clubId: String,
        roundId: String,
        clubBookId: String? = null,
        startsAt: String? = null,
        durationDays: Int? = null,
        mutationId: String = mutationId(),
    ): SharedReadingRound = client.executeDecoded(
        OperationId.PATCH_SHARED_READING_ROUND,
        pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        jsonBody = buildJsonObject {
            clubBookId?.let { put("clubBookId", it) }
            startsAt?.let { put("startsAt", it) }
            durationDays?.let { put("durationDays", it) }
            put("clientMutationId", mutationId)
        }.toString(),
    )

    suspend fun mutateSharedReadingRound(
        clubId: String,
        roundId: String,
        operation: OperationId,
        mutationId: String = mutationId(),
    ): SharedReadingRound = client.executeDecoded(
        operation,
        pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun cancelSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()) =
        client.executeEmpty(
            OperationId.CANCEL_SHARED_READING_ROUND,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
            jsonBody = mutationBody(mutationId),
        )

    suspend fun startSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()) =
        mutateSharedReadingRound(clubId, roundId, OperationId.START_SHARED_READING_ROUND, mutationId)

    suspend fun finalizeSharedReadingRound(clubId: String, roundId: String, mutationId: String = mutationId()) =
        mutateSharedReadingRound(clubId, roundId, OperationId.FINALIZE_SHARED_READING_ROUND, mutationId)

    suspend fun extendSharedReadingRound(clubId: String, roundId: String, days: Int, mutationId: String = mutationId()) =
        mutateSharedReadingRoundWithDays(clubId, roundId, OperationId.EXTEND_SHARED_READING_ROUND, days, mutationId)

    private suspend fun mutateSharedReadingRoundWithDays(clubId: String, roundId: String, operation: OperationId, days: Int, mutationId: String) =
        client.executeDecoded<SharedReadingRound>(
            operation,
            pathParameters = mapOf("clubId" to clubId, "roundId" to roundId),
            jsonBody = buildJsonObject { put("days", days); put("clientMutationId", mutationId) }.toString(),
        )

    suspend fun withdrawClubReading(
        clubId: String,
        readingId: String,
        mutationId: String,
    ): ClubReading = client.executeDecoded(
        OperationId.WITHDRAW_CLUB_READING,
        pathParameters = mapOf("clubId" to clubId, "readingId" to readingId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun createInvitation(clubId: String, mutationId: String): IssuedClubInvitation =
        client.executeDecoded(
            OperationId.CREATE_CLUB_INVITATION,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = mutationBody(mutationId),
        )

    suspend fun listInvitations(clubId: String, pageLimit: Int = MAX_PAGES): List<ClubInvitation> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val invitations = mutableListOf<ClubInvitation>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        var response: ClubInvitationsResponse
        do {
            response = client.executeDecoded(
                OperationId.LIST_CLUB_INVITATIONS,
                pathParameters = mapOf("clubId" to clubId),
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException("listClubInvitations returned page ${response.page}; expected $page")
            }
            validatePageProgress(
                "listClubInvitations",
                page,
                response.invitations,
                seenItemIdentities,
                ClubInvitation::id,
            )
            invitations += response.invitations
            if (response.hasNextPage && response.invitations.isEmpty()) {
                throw ProductPaginationException("listClubInvitations returned an empty page with hasNextPage=true")
            }
            if (response.hasNextPage && page == maximumPages) {
                throw ProductPaginationException("listClubInvitations exceeded the $MAX_PAGES page safety limit")
            }
            page += 1
        } while (response.hasNextPage && page <= maximumPages)
        return invitations
    }

    suspend fun revokeInvitation(
        clubId: String,
        invitationId: String,
        mutationId: String,
    ): ClubInvitation = client.executeDecoded(
        OperationId.REVOKE_CLUB_INVITATION,
        pathParameters = mapOf("clubId" to clubId, "invitationId" to invitationId),
        jsonBody = mutationBody(mutationId),
    )

    suspend fun acceptInvitation(token: String, mutationId: String): Club = hydrateClubImage(
        client.executeDecoded(
            OperationId.ACCEPT_CLUB_INVITATION,
            pathParameters = mapOf("token" to token),
            jsonBody = mutationBody(mutationId),
        )
    )

    suspend fun previewOwnershipTransfer(clubId: String, candidateId: String): OwnershipTransferPreview =
        client.executeDecoded(
            OperationId.PREVIEW_CLUB_OWNERSHIP_TRANSFER,
            pathParameters = mapOf("clubId" to clubId),
            jsonBody = body("candidateMembershipId" to JsonPrimitive(candidateId)),
        )

    suspend fun transferOwnership(
        clubId: String,
        candidateId: String,
        mutationId: String,
    ): OwnershipTransferResult = client.executeDecoded<OwnershipTransferResult>(
        OperationId.TRANSFER_CLUB_OWNERSHIP,
        pathParameters = mapOf("clubId" to clubId),
        jsonBody = body(
            "candidateMembershipId" to JsonPrimitive(candidateId),
            "clientMutationId" to JsonPrimitive(mutationId),
        ),
    ).let { result -> result.copy(club = hydrateClubImage(result.club)) }

    /**
     * Hydrates only the API's own versioned Club image route. External image URLs and
     * data URLs remain untouched, so this boundary never sends a bearer token to an
     * arbitrary host. A failed optional image request leaves the Club usable and stores
     * the compact reference in the Club projection so the UI renders its normal placeholder
     * while a later authoritative reload can try the current revision again.
     */
    private suspend fun hydrateClubImage(club: Club): Club {
        if (club.isRestricted) return club.copy(image = null)
        val reference = club.image?.takeIf { it.isManagedClubImageReference(club.id) } ?: return club
        val cached = synchronized(clubImageCacheLock) { clubImageCache[reference] }
        if (cached != null) return club.copy(image = cached)

        val image = try {
            clubImageLoadSemaphore.withPermit {
                getClubImage(club.id).image
            }
        } catch (_: CancellationException) {
            // Artwork is optional after the authoritative Club response has landed. A
            // request invalidated during this second stage must leave the compact route
            // available for the normal placeholder/reload path.
            return club
        } catch (_: Throwable) {
            return club
        }
        synchronized(clubImageCacheLock) { clubImageCache[reference] = image }
        return club.copy(image = image)
    }

    private suspend fun hydrateClubSummaries(summaries: List<ClubSummary>): List<ClubSummary> = coroutineScope {
        summaries.map { summary ->
            async { summary.copy(club = hydrateClubImage(summary.club)) }
        }.awaitAll()
    }

    private fun String.isManagedClubImageReference(clubId: String): Boolean {
        val prefix = "/v1/clubs/$clubId/image"
        return this == prefix || (startsWith("$prefix?v=") && substringAfter("?v=").isNotEmpty() &&
            !substringAfter("?v=").contains('&') && !substringAfter("?v=").contains('#'))
    }

    companion object {
        const val MAX_PAGES = 1_000
        const val ProgressHistoryPageSize = 20
        private const val CLUB_IMAGE_CACHE_LIMIT = 4
        private const val CLUB_IMAGE_MAX_CONCURRENCY = 4
        fun mutationId(): String = UUID.randomUUID().toString()

        private fun mutationBody(id: String): String = body("clientMutationId" to JsonPrimitive(id))

        private fun body(vararg values: Pair<String, JsonElement>): String =
            JsonObject(values.toMap()).toString()
    }
}

enum class ReadingTransition(val operation: OperationId) {
    Complete(OperationId.COMPLETE_READING_RECORD),
    Pause(OperationId.PAUSE_READING_RECORD),
    Resume(OperationId.RESUME_READING_RECORD),
    Abandon(OperationId.ABANDON_READING_RECORD),
    Reset(OperationId.RESET_READING_RECORD),
}

enum class MembershipMutation(val operation: OperationId) {
    Promote(OperationId.PROMOTE_CLUB_MEMBERSHIP),
    Demote(OperationId.DEMOTE_CLUB_MEMBERSHIP),
    Block(OperationId.BLOCK_CLUB_MEMBERSHIP),
    Unblock(OperationId.UNBLOCK_CLUB_MEMBERSHIP),
}

enum class ClubBookMutation(val operation: OperationId) {
    Archive(OperationId.ARCHIVE_CLUB_BOOK),
    Unarchive(OperationId.UNARCHIVE_CLUB_BOOK),
}
