package com.bookclub.app.core.product

import android.icu.lang.UCharacter
import android.text.Html
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

@Serializable
data class CatalogBook(
    val id: String = "",
    val source: String = "",
    val externalId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val description: String? = null,
    val authors: List<String> = emptyList(),
    val pageCount: Int = 0,
    val publisher: String = "",
    val publishedDate: String? = null,
    val mainCategory: String? = null,
    val categories: List<String> = emptyList(),
    val coverImageUrl: String? = null,
    val language: String? = null,
    val averageRating: JsonElement? = null,
    val ratingsCount: Int? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    val communityRating: CommunityRating? = null,
) {
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher
    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    val normalizedCoverUrl: String? get() = coverImageUrl?.replaceFirst("http://", "https://")
    val averageRatingValue: Double?
        get() = when (val value = averageRating) {
            null, JsonNull -> null
            is JsonPrimitive -> value.doubleOrNull ?: value.content.toDoubleOrNull()
            else -> null
        }
}

@Serializable
data class UserBookAnnotation(
    val annotationId: String,
    val ownerUserBookId: String,
    val readingRecordId: String? = null,
    val text: String? = null,
    val reaction: String? = null,
    /** "note" or "review"; older payloads omit it, which reads as a note. */
    val kind: String = AnnotationKind.NOTE,
    val visibility: String = "all_clubs",
    val clubBookIds: List<String> = emptyList(),
    val page: Int? = null,
    val totalPagesSnapshot: Int? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** Older payloads omit it, which reads as not shared. Only meaningful for non-private notes. */
    val sharedWithCommunity: Boolean = false,
) {
    val isReview: Boolean get() = kind == AnnotationKind.REVIEW

    /** The switch is offered where the server accepts it: never for a private note. */
    val canShareWithCommunity: Boolean
        get() = UserBookAnnotationVisibility.fromWire(visibility).isSharableWithCommunity

    /** Returns a validated mutation audience when the server supplied a known shape. */
    val audience: UserBookAnnotationAudience?
        get() = runCatching {
            UserBookAnnotationAudience(
                visibility = UserBookAnnotationVisibility.fromWire(visibility),
                clubBookIds = clubBookIds,
            )
        }.getOrNull()
}

object AnnotationKind {
    const val NOTE = "note"
    const val REVIEW = "review"
    const val NOTE_MAX_CODE_POINTS = 200
    const val REVIEW_MAX_CODE_POINTS = 2_000
}

/** Note texts in server order; the one review per book is presented separately. */
fun List<UserBookAnnotation>.noteTexts(): List<String> =
    filterNot { it.isReview }.mapNotNull { it.text }

enum class UserBookAnnotationVisibility(val wireValue: String) {
    AllClubs("all_clubs"),
    Private("private"),
    Club("club"),
    Unknown("unknown"),
    ;

    val isSharableWithCommunity: Boolean get() = this == AllClubs || this == Club

    companion object {
        fun fromWire(value: String): UserBookAnnotationVisibility =
            entries.firstOrNull { it.wireValue == value } ?: Unknown
    }
}

/**
 * UI policy for the personal-book notes section. This is not a persisted
 * annotation audience; explicit ClubBook IDs remain on each `club` annotation.
 */
enum class UserBookNotePrivacyMode {
    AllClubs,
    AllPrivate,
    PerClub,
    ;

    /** Use a safe audience for a new note until explicit Club targets are chosen. */
    fun defaultNewNoteAudience(): UserBookAnnotationAudience = when (this) {
        AllClubs -> UserBookAnnotationAudience.AllClubs
        AllPrivate, PerClub -> UserBookAnnotationAudience.Private
    }

    /** "Share with community" is offered for a new note only when it lands in a shareable audience. */
    val offersCommunityShare: Boolean
        get() = defaultNewNoteAudience().visibility.isSharableWithCommunity
}

data class UserBookAnnotationAudience(
    val visibility: UserBookAnnotationVisibility,
    val clubBookIds: List<String> = emptyList(),
) {
    init {
        require(
            when (visibility) {
                UserBookAnnotationVisibility.AllClubs,
                UserBookAnnotationVisibility.Private -> clubBookIds.isEmpty()
                UserBookAnnotationVisibility.Club -> clubBookIds.isNotEmpty()
                UserBookAnnotationVisibility.Unknown -> false
            }
        ) { "Invalid annotation audience" }
    }

    val canonicalClubBookIds: List<String> get() = clubBookIds.distinct().sorted()
    val mutationKey: String get() = "${visibility.wireValue}:${canonicalClubBookIds.joinToString(",")}"

    companion object {
        val AllClubs = UserBookAnnotationAudience(UserBookAnnotationVisibility.AllClubs)
        val Private = UserBookAnnotationAudience(UserBookAnnotationVisibility.Private)
        fun selectedClubs(ids: List<String>): UserBookAnnotationAudience =
            UserBookAnnotationAudience(UserBookAnnotationVisibility.Club, ids.distinct().sorted())
    }
}

@Serializable
data class UserBook(
    val id: String,
    val origin: String = "personal",
    val rating: Double? = null,
    val notes: List<String>? = null,
    val annotations: List<UserBookAnnotation>? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val book: CatalogBook,
)

/** Confirmation retains the exact text snapshot and annotation ID it was opened for. */
data class BookNoteDeletion(val index: Int, val notes: List<String>, val annotationId: String? = null) {
    fun remainingNotes(currentNotes: List<String>): List<String>? {
        if (currentNotes != notes || index !in currentNotes.indices) return null
        return currentNotes.filterIndexed { noteIndex, _ -> noteIndex != index }
    }
}

enum class ReadingStatus(val wireValue: String) {
    Reading("reading"),
    Paused("paused"),
    Completed("completed"),
    Abandoned("abandoned"),
    Unknown("unknown");

    companion object {
        fun fromWire(value: String): ReadingStatus = entries.firstOrNull { it.wireValue == value } ?: Unknown
    }
}

@Serializable
data class ReadingRecord(
    val id: String,
    val userBookId: String,
    private val status: String = "unknown",
    val currentPage: Int = 0,
    val totalPagesSnapshot: Int = 0,
    val startedAt: String? = null,
    val pausedAt: String? = null,
    val completedAt: String? = null,
    val abandonedAt: String? = null,
    val declaredCompletionDate: String? = null,
    val declaredCompletionDatePrecision: String = "day",
    val entryMode: String? = null,
    val origin: String? = null,
    val confirmationPending: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
    val book: CatalogBook,
    /** Only the progress response carries the activity-day verdict; other record payloads omit it. */
    val activityDayCounted: Boolean? = null,
    private val activityDayReason: String? = null,
) {
    val readingStatus: ReadingStatus get() = ReadingStatus.fromWire(status)
    val pageCount: Int get() = totalPagesSnapshot.takeIf { it > 0 } ?: book.pageCount
    /** The API's verdict on a claimed past day; null when the response did not carry one. */
    val activityDayVerdict: ActivityDayReason? get() = activityDayReason?.let(ActivityDayReason::fromWire)
}

/**
 * The API's verdict on whether a claimed past day became an activity day
 * (`activityDayReason` on the progress response). Unknown future values degrade to [Unknown],
 * whose copy claims nothing about the streak.
 */
enum class ActivityDayReason(val wire: String) {
    Counted("counted"),
    NoAdvancement("no_advancement"),
    PartialDate("partial_date"),
    OutsideWindow("outside_window"),
    NotAdjacent("not_adjacent"),
    Unknown("unknown");

    companion object {
        fun fromWire(value: String?): ActivityDayReason = entries.firstOrNull { it.wire == value } ?: Unknown
    }
}

@Serializable
data class PagedResponse<T>(
    val items: List<T> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    /** Present only on endpoints that count their rows (community notes). */
    val total: Long? = null,
)

@Serializable
data class EngagementSettings(
    val timeZone: String = "UTC",
    val streakReminderEnabled: Boolean = true,
    val streakReminderLocalHour: Int = 20,
    val newClubBookNotificationsEnabled: Boolean = true,
    val milestoneNotificationEnabled: Boolean = true,
    val lastPresentedChangelogSequence: Int = 0,
)

/** Version bundled in the client and compared with the server's monotonic marker. */
object ChangelogPresentation {
    const val CurrentSequence = 3
}

/** Session-local modal lifecycle; the server marker remains the durable source of truth. */
data class ChangelogPresentationState(
    val accountId: String? = null,
    val isPresented: Boolean = false,
) {
    fun observe(
        accountId: String,
        lastPresentedSequence: Int,
        currentSequence: Int = ChangelogPresentation.CurrentSequence,
        isSuppressed: Boolean = false,
    ): ChangelogPresentationState {
        return copy(
            accountId = accountId,
            isPresented = !isSuppressed && lastPresentedSequence < currentSequence,
        )
    }

    fun acknowledged(): ChangelogPresentationState = copy(isPresented = false)

    fun retry(): ChangelogPresentationState = copy(isPresented = true)
}

/** Stable server family values with an additive unknown fallback. */
@Serializable(with = BadgeFamilySerializer::class)
data class BadgeFamily(val wireValue: String) {
    companion object {
        val FirstEvents = BadgeFamily("first_events")
        val Specials = BadgeFamily("specials")
        val LibraryMilestones = BadgeFamily("library_milestones")
        val ReadingMilestones = BadgeFamily("reading_milestones")
        val StreakMilestones = BadgeFamily("streak_milestones")
        val Duration = BadgeFamily("duration")
        fun fromWire(value: String): BadgeFamily = when (value.trim().lowercase(Locale.ROOT)) {
            "first_events" -> FirstEvents
            "special", "specials" -> Specials
            "library_milestones" -> LibraryMilestones
            "reading_milestones" -> ReadingMilestones
            "streak_milestones" -> StreakMilestones
            "duration" -> Duration
            else -> BadgeFamily(value)
        }
    }
}

/** Server-computed streak tier; the client only maps it to a presentation. */
@Serializable(with = FlameTierSerializer::class)
enum class FlameTier(val wireValue: String) {
    None("none"),
    Ember("ember"),
    Flame("flame"),
    Blaze("blaze"),
    Inferno("inferno"),
    Legend("legend");

    companion object {
        /** An unknown additive tier renders as no tier rather than failing the whole response. */
        fun fromWire(value: String): FlameTier =
            entries.firstOrNull { it.wireValue == value.trim().lowercase(Locale.ROOT) } ?: None
    }
}

private object FlameTierSerializer : KSerializer<FlameTier> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("FlameTier", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: FlameTier) = encoder.encodeString(value.wireValue)
    override fun deserialize(decoder: Decoder): FlameTier = FlameTier.fromWire(decoder.decodeString())
}

/** GET /v1/reading-stats. Streak math and the tier are server-owned. */
@Serializable
data class ReadingStats(
    val timeZone: String = "UTC",
    val asOfDate: String = "",
    val pagesAdvanced: Int = 0,
    val activeDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val flameTier: FlameTier = FlameTier.None,
    val completedBooks: Int = 0,
    val currentClubs: Int = 0,
)

@Serializable
data class ReadingCalendarBook(
    val bookId: String,
    val title: String,
    val coverUrl: String? = null,
) {
    val normalizedCoverUrl: String? get() = coverUrl?.replaceFirst("http://", "https://")
}

/** One reading-activity day: up to three books plus the count of further books. */
@Serializable
data class ReadingCalendarDay(
    val date: String,
    val books: List<ReadingCalendarBook> = emptyList(),
    val moreCount: Int = 0,
    /** Pages advanced that day (API `pagesAdvanced`, required, >= 0). */
    val pagesAdvanced: Int,
) {
    /** Every book that advanced that day, including those the API trimmed from `books`; an activity day is never empty (iOS parity). */
    val bookCount: Int get() = maxOf(books.size + moreCount, 1)
}

@Serializable
data class ReadingCalendar(val days: List<ReadingCalendarDay> = emptyList())

private object BadgeFamilySerializer : KSerializer<BadgeFamily> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("BadgeFamily", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: BadgeFamily) = encoder.encodeString(value.wireValue)
    override fun deserialize(decoder: Decoder): BadgeFamily = BadgeFamily.fromWire(decoder.decodeString())
}

@Serializable
data class BadgeDefinition(
    val id: String,
    val family: BadgeFamily,
    val title: String,
    val description: String,
    val threshold: Long?,
    val earnedAt: String?,
    /** Required nullable key in the GET /v1/badges projection. */
    val seenAt: String?,
)

@Serializable
data class BadgeSeenReceipt(
    val id: String,
    val seenAt: String,
)

@Serializable
data class BadgeFamilyProgress(
    val family: BadgeFamily,
    val current: Long?,
    val nextThreshold: Long?,
    val nextBadgeId: String?,
)

@Serializable
data class BadgesResponse(
    val items: List<BadgeDefinition>,
    val families: List<BadgeFamilyProgress>,
)

@Serializable
data class SearchBook(
    @SerialName("id") val bookId: String? = null,
    val source: String = "",
    val externalId: String? = null,
    val title: String = "",
    val subtitle: String? = null,
    val authors: List<String> = emptyList(),
    val pageCount: Int? = null,
    val publisher: String = "",
    val coverImageUrl: String? = null,
    val averageRating: JsonElement? = null,
    val ratingsCount: Int? = null,
    val description: String? = null,
    val publishedDate: String? = null,
    val mainCategory: String? = null,
    val categories: List<String> = emptyList(),
    val language: String? = null,
    val isbn10: String? = null,
    val isbn13: String? = null,
    val communityRating: CommunityRating? = null,
    /** Absent reads as unknown, not stored: community notes are only offered when true. */
    val existsLocally: Boolean? = null,
) {
    val id: String get() = bookId ?: externalId ?: title
    val authorLine: String get() = authors.takeIf(List<String>::isNotEmpty)?.joinToString(", ") ?: publisher
    fun matchesAuthor(author: String): Boolean {
        val expected = normalizedAuthor(author)
        return expected.isNotEmpty() && authors.any { normalizedAuthor(it) == expected }
    }
    val isAddable: Boolean get() = source == "google_books" && !externalId.isNullOrBlank()
    val publishedYear: String? get() = publishedDate?.takeIf { it.length >= 4 }?.take(4)
    val normalizedCoverUrl: String? get() = coverImageUrl?.replaceFirst("http://", "https://")
    val averageRatingValue: Double?
        get() = when (val value = averageRating) {
            null, JsonNull -> null
            is JsonPrimitive -> value.doubleOrNull ?: value.content.toDoubleOrNull()
            else -> null
        }
    val isbnLine: String? get() = listOfNotNull(isbn13, isbn10).filter(String::isNotBlank).joinToString(" / ").ifBlank { null }
    val readableDescription: String?
        get() {
            val raw = description?.trim()?.takeIf(String::isNotEmpty) ?: return null
            val decoded = Html.fromHtml(raw, Html.FROM_HTML_MODE_LEGACY).toString()
            return decoded
                .replace('\u00A0', ' ')
                .lineSequence()
                .map { it.replace(Regex("[\\t ]+"), " ").trim() }
                .filter(String::isNotEmpty)
                .joinToString("\n\n")
                .ifBlank { null }
        }

    private fun normalizedAuthor(author: String): String = Normalizer
        .normalize(author, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase(Locale.ROOT)
        .filter(Char::isLetterOrDigit)
}

@Serializable
data class ClubUser(
    val id: String = "",
    val name: String? = null,
    val image: String? = null,
    /** Restricted profiles remain visible in roster context but their content is withheld. */
    val isRestricted: Boolean = false,
) {
    /** The server's masked response retires any previously visible identity. */
    val visibleName: String? get() = name?.takeUnless { isRestricted }
    val visibleImage: String? get() = image?.takeUnless { isRestricted }
}

@Serializable
data class ClubMembership(
    val id: String,
    val role: String = "member",
    val state: String = "unknown",
    val joinedAt: String? = null,
    val blockedAt: String? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val user: ClubUser? = null,
    val availableActions: List<String>? = null,
)

@Serializable
data class Club(
    val id: String,
    val name: String,
    val description: String? = null,
    val image: String? = null,
    val state: String = "unknown",
    val allowsReadingImport: Boolean = true,
    val readingMode: String = "free_choice",
    val sharedReadingDurationDays: Int = 30,
    val lateJoinPolicy: String = "wait_for_next",
    val closedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val viewerMembership: ClubMembership? = null,
    val availableActions: List<String> = emptyList(),
    val isRestricted: Boolean = false,
) {
    val isOpen: Boolean get() = state == "open"
    val visibleName: String? get() = name.takeUnless { isRestricted }
    val visibleDescription: String? get() = description.takeUnless { isRestricted }
    val visibleImage: String? get() = image.takeUnless { isRestricted }
    val canManage: Boolean
        get() = viewerMembership?.state == "active" && viewerMembership.role in setOf("owner", "admin")
}

@Serializable
data class ClubImageResponse(val image: String)

/** A list-only projection. It is intentionally not a [ClubSnapshot]: collection details
 * are loaded authoritatively when the reader enters a Club. */
data class ClubSummary(
    val club: Club,
    val memberCount: Int,
    val bookCount: Int,
    val bookConnections: List<ClubBookConnection> = emptyList(),
    val viewerReading: ClubViewerReadingSummary? = null,
)

@Serializable
data class ClubBookConnection(
    val bookId: String,
    val externalId: String? = null,
    val hasViewerReading: Boolean = false,
)

@Serializable
data class ClubViewerReadingSummary(
    val clubBookId: String,
    val book: CatalogBook,
    val trackedPages: Int = 0,
    val readerCount: Int = 0,
)

/** Wire shape for listClubs. Club identity remains separate from the aggregate payload. */
@Serializable
data class ClubListItemResponse(
    val id: String,
    val name: String,
    val description: String? = null,
    val image: String? = null,
    val state: String = "unknown",
    val allowsReadingImport: Boolean = true,
    val readingMode: String = "free_choice",
    val sharedReadingDurationDays: Int = 30,
    val lateJoinPolicy: String = "wait_for_next",
    val closedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val viewerMembership: ClubMembership? = null,
    val availableActions: List<String> = emptyList(),
    val isRestricted: Boolean = false,
    val summary: ClubListSummaryResponse,
) {
    fun toSummary(): ClubSummary = ClubSummary(
        club = Club(
            id = id,
            name = name,
            description = description,
            image = image,
            state = state,
            allowsReadingImport = allowsReadingImport,
            readingMode = readingMode,
            sharedReadingDurationDays = sharedReadingDurationDays,
            lateJoinPolicy = lateJoinPolicy,
            closedAt = closedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
            viewerMembership = viewerMembership,
            availableActions = availableActions,
            isRestricted = isRestricted,
        ),
        memberCount = summary.memberCount.coerceAtLeast(0),
        bookCount = summary.bookCount.coerceAtLeast(0),
        bookConnections = summary.bookConnections,
        viewerReading = summary.viewerReading,
    )
}

@Serializable
data class ClubListSummaryResponse(
    val memberCount: Int = 0,
    val bookCount: Int = 0,
    val bookConnections: List<ClubBookConnection> = emptyList(),
    val viewerReading: ClubViewerReadingSummary? = null,
)

@Serializable
data class ClubMembershipPolicy(
    val maxMembershipsPerClub: Int? = null,
    val totalMemberships: Int? = null,
)

@Serializable
data class ClubMembershipsResponse(
    val memberships: List<ClubMembership> = emptyList(),
    val policy: ClubMembershipPolicy? = null,
)

@Serializable
data class ClubBook(
    val id: String,
    val clubId: String,
    val state: String = "unknown",
    val registeredAt: String? = null,
    val archivedAt: String? = null,
    val pastReadAt: String? = null,
    val readOn: String? = null,
    val readOnPrecision: String = "day",
    val pastReadMembers: List<PastReadMember> = emptyList(),
    val shelfGraceEndsAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val book: CatalogBook,
)

@Serializable
data class PastReadMember(
    val membershipId: String,
    val outcome: String,
)

/** The explicit member completion choice required when a manager adds a Past Read. */
data class PastReadImportDraft(
    val memberCompletionSelection: String = "all_read",
    val notReadMembershipIds: List<String> = emptyList(),
    val readOn: PartialDate? = null,
    val rereadMembershipIds: List<String> = emptyList(),
) {
    init {
        require(memberCompletionSelection in setOf("all_read", "some_not_read"))
        if (memberCompletionSelection == "some_not_read") {
            require(notReadMembershipIds.isNotEmpty())
        }
    }
}

@Serializable
data class PastReadReview(
    val clubBookId: String,
    val membershipId: String,
    val outcome: String,
    val pendingReview: Boolean,
    val readingRecordId: String? = null,
    val readOn: String? = null,
    val readOnPrecision: String = "day",
    val pastReadAt: String,
    val book: CatalogBook,
) {
    val isPending: Boolean get() = pendingReview
    val isRead: Boolean get() = outcome == "read"
}

@Serializable
data class PastReadReviewsResponse(
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    val reviews: List<PastReadReview> = emptyList(),
)

/** A concrete, currently writable ClubBook target for an annotation audience. */
data class ClubBookAudienceOption(
    val clubId: String,
    val clubName: String,
    val clubBookId: String,
    val bookId: String,
)

@Serializable
data class ClubBookPolicy(
    val maxAvailableClubBooks: Int? = null,
    val availableClubBooks: Int? = null,
) {
    /** A partial policy keeps the server-enforced fallback for older responses. */
    val isAtCapacity: Boolean
        get() = maxAvailableClubBooks != null &&
            availableClubBooks != null &&
            availableClubBooks >= maxAvailableClubBooks
}

@Serializable
data class ClubBooksResponse(
    val clubBooks: List<ClubBook> = emptyList(),
    val policy: ClubBookPolicy? = null,
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)

@Serializable
data class ClubReading(
    val id: String,
    val clubMembershipId: String,
    val clubBookId: String,
    val sharedReadingRoundId: String? = null,
    val lifecycle: String = "active",
    val trackedPages: Int? = null,
    val outcome: String? = null,
    val startedAt: String? = null,
    val resolvedAt: String? = null,
) {
    val isOpen: Boolean get() = lifecycle == "active" && outcome == null
    val isPending: Boolean get() = lifecycle == "pending"
    val isSuspended: Boolean get() = lifecycle == "suspended"
}

@Serializable
data class ClubReadingsResponse(val readings: List<ClubReading> = emptyList())

@Serializable
data class SharedClubBookAnnotationProfile(
    val userId: String,
    val displayName: String,
    val image: String? = null,
)

@Serializable
data class SharedClubBookAnnotationAuthor(
    val membershipId: String,
    val profile: SharedClubBookAnnotationProfile? = null,
)

@Serializable
data class SharedClubBookAnnotation(
    val annotationId: String,
    val author: SharedClubBookAnnotationAuthor,
    val text: String? = null,
    val reaction: String? = null,
    val kind: String = AnnotationKind.NOTE,
    val page: Int? = null,
    val totalPagesSnapshot: Int? = null,
    val createdAt: String = "",
    val updatedAt: String = "",
    val visibility: String = "club",
    val notesRestricted: Boolean = false,
    val profileRestricted: Boolean = false,
) {
    val membershipId: String get() = author.membershipId
    val isReview: Boolean get() = kind == AnnotationKind.REVIEW

    val user: ClubUser
        get() {
            val profile = author.profile
            if (profileRestricted || profile == null) {
                return ClubUser(
                    id = profile?.userId ?: "restricted-$membershipId",
                    name = null,
                    image = null,
                    isRestricted = true,
                )
            }
            return ClubUser(
                id = profile.userId,
                name = profile.displayName,
                image = profile.image,
            )
        }
}

/** Joined ClubBook metadata and every annotation authorized by the ClubBook endpoint.
 * Shared metadata omits the viewer's rating/progress, but its annotation projection may
 * include the viewer's explicitly Club-visible notes.
 */
@Serializable
data class SharedClubBookEntry(
    val membershipId: String,
    val user: ClubUser,
    val rating: Double? = null,
    val notes: List<String> = emptyList(),
    val trackedPages: Int? = null,
    val notesRestricted: Boolean = false,
    val annotations: List<SharedClubBookAnnotation> = emptyList(),
) {
    val visibleAnnotations: List<SharedClubBookAnnotation>
        get() = annotations.filter { !it.notesRestricted && it.text != null }

    val visibleNotes: List<String>
        get() = if (annotations.isNotEmpty()) {
            visibleAnnotations.mapNotNull { it.text }
        } else if (notesRestricted) {
            emptyList()
        } else {
            notes
        }
}

@Serializable
data class ClubLeaderboardEntry(
    val rank: Int,
    val membershipId: String,
    val user: ClubUser,
    val trackedPages: Int = 0,
    val activeDays: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val completedBooks: Int = 0,
)

@Serializable
data class ClubLeaderboard(
    val metric: String,
    val entries: List<ClubLeaderboardEntry> = emptyList(),
)

@Serializable
data class SafetyReportReceipt(
    val reportId: String,
    val status: String,
    val submittedAt: String,
    /** Required nullable field: null is valid, omission is a malformed receipt. */
    val closedAt: String?,
    val expiresAt: String,
)

/** Mean of Bookclub readers' ratings (0 to 5) and how many gave one; `count` is at least 1. */
@Serializable
data class CommunityRating(val average: Double, val count: Int) {
    init {
        require(average in 0.0..5.0 && count >= 1) { "Community rating out of range" }
    }
}

/** Anonymous by design: no author, avatar or club. `text` is null when the note is restricted. */
@Serializable
data class CommunityNote(
    val noteId: String,
    val text: String? = null,
    val restricted: Boolean = false,
    val createdAt: String = "",
    val updatedAt: String = "",
    /** `note` or `review`: they share one list, newest first, and the kind only drives a label. */
    val kind: String = "note",
)

sealed interface SafetyReportTarget {
    val type: String
    val clubId: String?

    /** Addressed by book and opaque note id only, so reporting cannot reveal the author. */
    data class CommunityNote(
        val bookId: String,
        val noteId: String,
    ) : SafetyReportTarget {
        override val type: String = "community_note"
        override val clubId: String? = null
    }

    data class SharedNote(
        override val clubId: String,
        val clubBookId: String,
        val membershipId: String,
        val annotationId: String,
    ) : SafetyReportTarget {
        override val type: String = "shared_note"
    }

    data class PageReaction(
        override val clubId: String,
        val clubBookId: String,
        val membershipId: String,
        val reactionId: String,
    ) : SafetyReportTarget {
        override val type: String = "page_reaction"
    }

    data class MemberProfile(
        override val clubId: String,
        val membershipId: String,
    ) : SafetyReportTarget {
        override val type: String = "member_profile"
    }

    data class ClubDetails(
        override val clubId: String,
    ) : SafetyReportTarget {
        override val type: String = "club_details"
    }
}

enum class SafetyReportReason(val wireValue: String) {
    Harassment("harassment"),
    Hate("hate"),
    SexualContent("sexual_content"),
    Threats("threats"),
    Privacy("privacy"),
    Spam("spam"),
    Other("other"),
}

data class SafetyReportSubmission(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason,
    val explanation: String?,
    val mutationId: String,
)

data class SafetyReportDraft(
    val target: SafetyReportTarget,
    val reason: SafetyReportReason? = null,
    val explanation: String = "",
    val mutationId: String = UUID.randomUUID().toString(),
    val phase: Phase = Phase.Editing,
) {
    enum class Phase { Editing, Submitting, Failed, Sent, Cancelled }

    fun setReason(value: SafetyReportReason?): SafetyReportDraft {
        if (phase != Phase.Editing && phase != Phase.Failed) return this
        return copy(reason = value).resetAfterPayloadEdit()
    }

    fun setExplanation(value: String): SafetyReportDraft {
        if (phase != Phase.Editing && phase != Phase.Failed) return this
        return copy(explanation = value.take(1000)).resetAfterPayloadEdit()
    }

    fun beginSubmission(): Pair<SafetyReportDraft, SafetyReportSubmission?> {
        val selectedReason = reason ?: return this to null
        if (phase != Phase.Editing) return this to null
        return copy(phase = Phase.Submitting) to submission(selectedReason)
    }

    fun retry(): Pair<SafetyReportDraft, SafetyReportSubmission?> {
        val selectedReason = reason ?: return this to null
        if (phase != Phase.Failed) return this to null
        return copy(phase = Phase.Submitting) to submission(selectedReason)
    }

    fun markSent(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Sent) else this

    fun markFailed(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Failed) else this

    fun markCancelled(): SafetyReportDraft =
        if (phase == Phase.Submitting) copy(phase = Phase.Failed) else this

    fun cancel(): SafetyReportDraft? =
        if (phase == Phase.Submitting) null else copy(phase = Phase.Cancelled)

    private fun submission(selectedReason: SafetyReportReason): SafetyReportSubmission =
        SafetyReportSubmission(
            target = target,
            reason = selectedReason,
            explanation = explanation.trim().takeIf(String::isNotEmpty),
            mutationId = mutationId,
        )

    private fun resetAfterPayloadEdit(): SafetyReportDraft =
        if (phase == Phase.Failed) {
            copy(mutationId = UUID.randomUUID().toString(), phase = Phase.Editing)
        } else {
            this
        }
}

@Serializable
data class ClubInvitation(
    val id: String,
    val clubId: String = "",
    val creatorMembershipId: String = "",
    val status: String = "unknown",
    val closeReason: String? = null,
    val acceptedMembershipId: String? = null,
    val createdAt: String = "",
    val expiresAt: String = "",
    val closedAt: String? = null,
) {
    val isOpen: Boolean get() = status == "open"
}

@Serializable
data class ClubInvitationsResponse(
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
    val invitations: List<ClubInvitation> = emptyList(),
)

@Serializable
data class IssuedClubInvitation(
    val invitation: ClubInvitation,
    val token: String,
    val shareUrl: String,
)

@Serializable
data class OwnershipTransferPolicy(
    val maxOpenOwnedClubs: Int = 0,
    val openOwnedClubs: Int = 0,
    val openOwnedClubsAfterTransfer: Int = 0,
)

@Serializable
data class OwnershipTransferPreview(
    val candidateMembershipId: String,
    val eligible: Boolean,
    val rejectionReason: String? = null,
    val policy: OwnershipTransferPolicy? = null,
)

@Serializable
data class OwnershipTransferResult(
    val club: Club,
    val newOwnerMembership: ClubMembership,
    val previousOwnerMembership: ClubMembership,
)

data class LibraryEntry(
    val userBook: UserBook,
    val currentRecord: ReadingRecord?,
    val history: List<ReadingRecord>,
    val notesLoadFailed: Boolean = false,
) {
    val noteAnnotations: List<UserBookAnnotation> get() = userBook.annotations.orEmpty()
    /** The reader's single review for this book, if any; excluded from [notes]. */
    val reviewAnnotation: UserBookAnnotation? get() = noteAnnotations.firstOrNull { it.isReview }
    val notes: List<String> get() = userBook.annotations?.noteTexts() ?: userBook.notes.orEmpty()
    val notesLoaded: Boolean get() = userBook.annotations != null || userBook.notes != null
    val id: String get() = userBook.id
    val book: CatalogBook get() = userBook.book
    val status: ReadingStatus? get() = currentRecord?.readingStatus
    val currentPage: Int get() = currentRecord?.currentPage ?: 0
    val pageCount: Int get() = currentRecord?.pageCount ?: book.pageCount
    val fraction: Float
        get() = if (pageCount <= 0) 0f else (currentPage.toFloat() / pageCount.toFloat()).coerceIn(0f, 1f)
    val isWantToRead: Boolean get() = currentRecord == null
    val isFinished: Boolean get() = status == ReadingStatus.Completed
    val isOpen: Boolean get() = status == null || status in setOf(ReadingStatus.Reading, ReadingStatus.Paused, ReadingStatus.Unknown)
    val categoryKeys: Set<String>
        get() = book.categories.mapNotNull { it.trim().takeIf(String::isNotEmpty)?.let(::normalizeLibraryKey) }.toSet()
    /**
     * The filter's genre list for this book. The key stays the normalized English subject
     * the API sent, because it is what a saved filter and a book's own categories are
     * matched on; only the label is localized.
     */
    fun categoryOptions(localizedLabel: (String) -> String): List<LibraryCategoryOption> =
        book.categories
            .map(String::trim)
            .filter(String::isNotEmpty)
            .groupBy(::normalizeLibraryKey)
            .mapNotNull { (key, values) ->
                values.minOrNull()?.let { LibraryCategoryOption(key, localizedLabel(it)) }
            }
            .sortedWith(compareBy<LibraryCategoryOption> { it.label }.thenBy { it.key })
    val selectedLibraryDate: Instant?
        get() = if (status == ReadingStatus.Completed) {
            currentRecord?.completedAt?.let(::parseLibraryInstant)
        } else {
            parseLibraryInstant(userBook.createdAt)
        }
    val previousReadings: List<ReadingRecord>
        get() = history
            .filterNot { it.id == currentRecord?.id }
            .sortedByDescending { record ->
                runCatching { Instant.parse(record.updatedAt) }.getOrNull() ?: Instant.MIN
            }
    val lastActivity: Instant?
        get() = (listOf(userBook.updatedAt) + history.map { it.updatedAt } + listOfNotNull(currentRecord?.updatedAt))
            .mapNotNull(::parseLibraryInstant)
            .maxOrNull()
}

/** Declaration order is the chip order. [matches] is the one status predicate: the Library list,
 * the Home stat counts and the initial-filter choice all read it, so a tile can never promise a
 * different number of books than the filter it opens shows. */
enum class LibraryFilter {
    Reading,
    Paused,
    OnTheGo,
    WantToRead,
    Finished,
    All;

    fun matches(entry: LibraryEntry): Boolean = when (this) {
        All -> true
        Reading -> entry.status == ReadingStatus.Reading || entry.status == ReadingStatus.Unknown
        Paused -> entry.status == ReadingStatus.Paused
        OnTheGo -> Reading.matches(entry) || Paused.matches(entry)
        WantToRead -> entry.isWantToRead
        Finished -> entry.isFinished
    }
}

enum class LibrarySortOption {
    LatestActivity,
    DateAdded,
    TitleAz,
    TitleZa,
}

data class LibraryCategoryOption(val key: String, val label: String)

sealed interface LibraryGenreFilter {
    data object All : LibraryGenreFilter
    data object Unknown : LibraryGenreFilter
    data class Category(val key: String) : LibraryGenreFilter
}

sealed interface LibraryDateFilter {
    data object All : LibraryDateFilter
    data class Year(val year: Int) : LibraryDateFilter
    data class Custom(val start: LocalDate, val end: LocalDate) : LibraryDateFilter
}

data class LibraryQuery(
    val sort: LibrarySortOption = LibrarySortOption.LatestActivity,
    val genre: LibraryGenreFilter = LibraryGenreFilter.All,
    val date: LibraryDateFilter = LibraryDateFilter.All,
) {
    /** Sorting changes order only; genre and date determine whether results exist. */
    val hasContentFilters: Boolean
        get() = genre != LibraryGenreFilter.All || date != LibraryDateFilter.All

    val withoutContentFilters: LibraryQuery
        get() = copy(genre = LibraryGenreFilter.All, date = LibraryDateFilter.All)

    fun applyTo(
        entries: List<LibraryEntry>,
        filter: LibraryFilter,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): List<LibraryEntry> = entries
        .asSequence()
        .filter(filter::matches)
        .filter { entry ->
            when (val selected = genre) {
                LibraryGenreFilter.All -> true
                LibraryGenreFilter.Unknown -> entry.categoryKeys.isEmpty()
                is LibraryGenreFilter.Category -> selected.key in entry.categoryKeys
            }
        }
        .filter { date.matches(it.selectedLibraryDate, zoneId) }
        .sortedWith(Comparator { left, right -> compareEntries(left, right) })
        .toList()

    private fun compareEntries(left: LibraryEntry, right: LibraryEntry): Int {
        val result = when (sort) {
            LibrarySortOption.LatestActivity -> compareInstants(left.lastActivity, right.lastActivity, descending = true)
            LibrarySortOption.DateAdded -> compareInstants(
                parseLibraryInstant(left.userBook.createdAt),
                parseLibraryInstant(right.userBook.createdAt),
                descending = true,
            )
            LibrarySortOption.TitleAz -> compareValues(normalizeLibraryKey(left.book.title), normalizeLibraryKey(right.book.title))
            LibrarySortOption.TitleZa -> compareValues(normalizeLibraryKey(right.book.title), normalizeLibraryKey(left.book.title))
        }
        return if (result != 0) result else left.id.compareTo(right.id)
    }

    private fun compareInstants(left: Instant?, right: Instant?, descending: Boolean): Int {
        if (left == null && right == null) return 0
        if (left == null) return 1
        if (right == null) return -1
        return if (descending) right.compareTo(left) else left.compareTo(right)
    }
}

private fun LibraryDateFilter.matches(instant: Instant?, zoneId: ZoneId): Boolean {
    if (this is LibraryDateFilter.All) return true
    val localDate = instant?.atZone(zoneId)?.toLocalDate() ?: return false
    return when (this) {
        LibraryDateFilter.All -> true
        is LibraryDateFilter.Year -> localDate.year == year
        is LibraryDateFilter.Custom -> !localDate.isBefore(start) && !localDate.isAfter(end)
    }
}

private fun parseLibraryInstant(value: String?): Instant? = value?.let { runCatching { Instant.parse(it) }.getOrNull() }

private fun normalizeLibraryKey(value: String): String {
    val decomposed = Normalizer
        .normalize(value.trim(), Normalizer.Form.NFKD)
        .replace(Regex("\\p{M}+"), "")
    val folded = runCatching { UCharacter.foldCase(decomposed, true) }
        .getOrNull()
        // Android unit tests run against framework stubs. Keep their fallback
        // deterministic while real devices use ICU's full Unicode mapping.
        ?: decomposed.uppercase(Locale.ROOT).lowercase(Locale.ROOT)
    val result = StringBuilder()
    var pendingWhitespace = false
    for (character in folded) {
        if (character.isWhitespace()) {
            pendingWhitespace = result.isNotEmpty()
        } else {
            if (pendingWhitespace) result.append(' ')
            result.append(character)
            pendingWhitespace = false
        }
    }
    return result.toString()
}

data class ClubSnapshot(
    val club: Club,
    val memberships: List<ClubMembership>,
    val membershipPolicy: ClubMembershipPolicy?,
    val books: List<ClubBook>,
    val bookPolicy: ClubBookPolicy?,
    val readings: List<ClubReading>,
    val sharedReadingRounds: List<SharedReadingRound> = emptyList(),
)

@Serializable
data class SharedReadingRound(
    val id: String,
    val clubId: String,
    val clubBookId: String,
    val state: String,
    val startsAt: String,
    val deadlineAt: String,
    val durationDays: Int,
    val lateJoinPolicySnapshot: String? = null,
    val startedAt: String? = null,
    val finalizedAt: String? = null,
    val readings: List<ClubReading> = emptyList(),
)

@Serializable
data class SharedReadingRoundsResponse(
    val rounds: List<SharedReadingRound> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)

@Serializable
data class SharedReadingPollOption(
    val clubBookId: String,
    val voteCount: Int,
)

@Serializable
data class SharedReadingPoll(
    val id: String,
    val clubId: String,
    val state: String,
    val selectedClubBookId: String? = null,
    val options: List<SharedReadingPollOption>,
    val totalVotes: Int,
    val viewerVoteClubBookId: String? = null,
    val createdAt: String,
    val closedAt: String? = null,
)

@Serializable
data class SharedReadingPollsResponse(
    val polls: List<SharedReadingPoll> = emptyList(),
    val page: Int = 1,
    val limit: Int = 0,
    val hasNextPage: Boolean = false,
)
