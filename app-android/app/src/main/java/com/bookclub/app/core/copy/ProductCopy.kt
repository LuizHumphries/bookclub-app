package com.bookclub.app.core.copy

import android.content.Context
import java.util.Locale
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class ProductLanguage(val tag: String) {
    EnglishUS("en-US"),
    PortugueseBR("pt-BR");

    val displayName: String
        get() = when (this) {
            EnglishUS -> "English"
            PortugueseBR -> "Português"
        }

    companion object {
        fun fromLocale(locale: Locale): ProductLanguage =
            if (locale.country.equals("BR", ignoreCase = true)) PortugueseBR else EnglishUS
    }
}

@Serializable
private data class CopyCatalogDocument(
    val schemaVersion: Int,
    val sourceOfTruth: String,
    val generatedFrom: String,
    val languages: List<String>,
    val count: Int,
    val entries: List<CopyEntry>,
)

@Serializable
private data class CopyEntry(
    val key: String,
    val member: String,
    val variant: Int,
    val section: String,
    @SerialName("enUS") val englishUS: String,
    @SerialName("ptBR") val portugueseBR: String,
    val sourceLine: Int,
)

class ProductCopy private constructor(
    entries: List<CopyEntry>,
) {
    private val byKey = entries.associateBy(CopyEntry::key)

    fun text(
        member: String,
        language: ProductLanguage,
        variant: Int = 1,
        parameters: Map<String, String> = emptyMap(),
    ): String {
        val direct = byKey[member]
        val entry = direct ?: byKey["$member.$variant"]
            ?: error("BookclubCopy member '$member' variant $variant is missing")
        val template = when (language) {
            ProductLanguage.EnglishUS -> entry.englishUS
            ProductLanguage.PortugueseBR -> entry.portugueseBR
        }
        return replaceParameters(template, parameters)
    }

    /**
     * Converts the stable API code to reader-facing copy. Server messages are retained
     * on the transport failure for diagnostics, but they are not language-safe UI text.
     * A missing code is an operation/transport failure and may use its caller's already
     * localized fallback; an unknown code gets a safe localized message of its own.
     */
    fun apiErrorMessage(
        code: String?,
        language: ProductLanguage,
        fallback: String,
    ): String {
        val key = when (code) {
            "BAD_GATEWAY" -> "apiErrorBadGateway"
            "BAD_REQUEST" -> "apiErrorBadRequest"
            "BOOK_EDITION_UNAVAILABLE" -> "searchEditionUnavailable"
            "BOOK_METADATA_INVALID" -> "searchMetadataInvalid"
            "BOOK_PROVIDER_UNAVAILABLE" -> "searchProviderDown"
            "CLUB_BOOK_IN_USE" -> "clubBookInUseBody"
            "CLUB_BOOK_LIMIT_REACHED" -> "clubBookFull"
            "CLUB_BOOK_NOT_AVAILABLE" -> "clubBookNotAddable"
            "CLUB_BOOK_NOT_FOUND" -> "apiErrorClubBookNotFound"
            "CLUB_BOOK_PAST_READ" -> "clubPastRead"
            "CLUB_BOOK_GRACE_ACTIVE" -> "clubBookGraceBody"
            "CLUB_BOOK_NOT_CURRENT", "CLUB_BOOK_NOT_FREE_CHOICE", "CLUB_BOOK_STATE_CONFLICT" -> "clubBookFinishBody"
            "CLUB_PAST_READ_MEMBER_INVALID" -> "apiErrorInvalidInput"
            "CLUB_CAPACITY_REACHED" -> "apiErrorClubCapacity"
            "CLUB_CLOSED" -> "clubClosedNotice"
            "CLUB_NOT_CLOSED" -> "apiErrorClubAlreadyOpen"
            "CLUB_OWNERSHIP_TRANSFER_REQUIRED" -> "deleteOwnsClub"
            "CLUB_READING_ALREADY_EXISTS" -> "apiErrorClubReadingAlreadyExists"
            "CLUB_READING_NOT_ACTIVE" -> "clubRemoveReadingNotActive"
            "CLUB_READING_NOT_FOUND" -> "clubRemoveReadingNotFound"
            "CLUB_READING_NOT_PENDING" -> "apiErrorReadingNotPending"
            "DATABASE_BAD_CONNECTION" -> "apiErrorDatabaseUnavailable"
            "EMAIL_ALREADY_VERIFIED" -> "apiErrorEmailAlreadyVerified"
            "ENTITLEMENT_OWNERSHIP_CONFLICT" -> "apiErrorBadRequest"
            "ENTITLEMENT_PROVIDER_EVENT_CONFLICT", "ENTITLEMENT_PROVIDER_UNAVAILABLE" -> "apiErrorBadGateway"
            "FORBIDDEN" -> "apiErrorForbidden"
            "IDEMPOTENCY_KEY_REUSED" -> "apiErrorRequestAlreadyUsed"
            "IMPORT_ROW_PROCESSING" -> "apiErrorImportRowProcessing"
            "INTERNAL_SERVER_ERROR" -> "apiErrorInternal"
            "INVALID_BODY", "INVALID_PARAMS", "INVALID_QUERY", "UNPROCESSABLE_ENTITY" ->
                "apiErrorInvalidInput"
            "INVALID_EMAIL_OR_PASSWORD" -> "invalidCredentials"
            "INVALID_PASSWORD" -> "invalidCredentials"
            "INVALID_READING_RECORD_TRANSITION" -> "apiErrorReadingTransition"
            "INVALID_TOKEN" -> "apiErrorInvalidToken"
            "INVITATION_ALREADY_ACCEPTED" -> "clubInvitationAlreadyAcceptedNotice"
            "INVITATION_EXPIRED" -> "clubInvitationExpiredNotice"
            "INVITATION_NOT_FOUND" -> "apiErrorInvalidInvite"
            "INVITATION_REVOKED" -> "apiErrorInviteRevoked"
            "MEMBERSHIP_ALREADY_EXISTS" -> "apiErrorAlreadyMember"
            "MEMBERSHIP_NOT_ACTIVE" -> "clubRemoveReadingMembershipInactive"
            "MEMBERSHIP_NOT_BLOCKED" -> "apiErrorMembershipNotBlocked"
            "MEMBERSHIP_NOT_FOUND" -> "apiErrorMembershipNotFound"
            "MEMBERSHIP_ROLE_CONFLICT" -> "apiErrorRoleChanged"
            "NOT_FOUND" -> "apiErrorNotFound"
            "OWNERSHIP_TRANSFER_REQUIRED" -> "deleteOwnsClub"
            "PAGE_COUNT_EXCEEDED" -> "apiErrorPageCountExceeded"
            "PAGE_REACTION_ALREADY_EXISTS" -> "apiErrorBadRequest"
            "REVIEW_ALREADY_EXISTS" -> "bookReviewExists"
            "PAGE_REACTION_LIMIT_REACHED" -> "apiErrorPageReactionLimit"
            "PAGE_REACTION_TOO_LONG" -> "apiErrorPageReactionTooLong"
            "NOTES_REMOVED" -> "apiErrorNotesRemoved"
            "GONE" -> "apiErrorGone"
            "PASSWORD_TOO_LONG" -> "apiErrorPasswordTooLong"
            "PASSWORD_TOO_SHORT" -> "passwordTooShort"
            "PAYLOAD_TOO_LARGE" -> "apiErrorPayloadTooLarge"
            "PERK_REQUIRED" -> "apiErrorPerkRequired"
            "READING_RECORD_CONNECTED" -> "apiErrorReadingConnected"
            "RETROSPECTIVA_LOCKED" -> "retrospectivaNotAvailable"
            "SERVICE_UNAVAILABLE" -> "apiErrorBadGateway"
            "SHARED_READING_DEADLINE" -> "apiErrorRoundDeadline"
            "SHARED_READING_DEADLINE_PASSED" -> "sharedReadingDeadlinePassed"
            "SHARED_READING_POLL_ALREADY_OPEN" -> "apiErrorPollAlreadyOpen"
            "SHARED_READING_POLL_BOOK_CONFLICT" -> "apiErrorPollBookConflict"
            "SHARED_READING_POLL_CLOSED" -> "apiErrorPollClosed"
            "SHARED_READING_POLL_NOT_FOUND" -> "apiErrorPollNotFound"
            "SHARED_READING_POLL_OPTION_NOT_FOUND" -> "apiErrorPollOptionNotFound"
            "SHARED_READING_ROUND_ACTIVE" -> "apiErrorRoundActive"
            "SHARED_READING_ROUND_BOOK_CONFLICT" -> "apiErrorRoundBookConflict"
            "SHARED_READING_ROUND_FINALIZED" -> "apiErrorRoundFinalized"
            "SHARED_READING_ROUND_GATE_OPEN" -> "apiErrorRoundGateOpen"
            "SHARED_READING_ROUND_MODE_CONFLICT" -> "apiErrorRoundModeConflict"
            "SHARED_READING_ROUND_NOT_FOUND" -> "apiErrorRoundNotFound"
            "SHARED_READING_ROUND_REQUIRED" -> "apiErrorRoundRequired"
            "SHARED_READING_ROUND_SCHEDULED" -> "apiErrorRoundScheduled"
            "AGE_UNDER_MINIMUM" -> "ageUnderBody"
            "AGE_REQUIRED" -> "apiErrorAgeRequired"
            "AGE_ALREADY_SET" -> "apiErrorAgeAlreadySet"
            "PURCHASE_AGE_UNVERIFIED", "PURCHASE_NOT_ADULT", "PURCHASE_STORE_SIGNAL_MINOR" -> "apiErrorPurchaseBlocked"
            "TOKEN_EXPIRED" -> "verificationLinkExpired"
            "TERMS_NOT_PUBLISHED" -> "termsUnavailable"
            "TERMS_VERSION_OUTDATED" -> "termsUpdated"
            "TOO_MANY_REQUESTS" -> "apiErrorTooManyRequests"
            "UNAUTHORIZED" -> "apiErrorUnauthorized"
            "UNSUPPORTED_MEDIA_TYPE" -> "apiErrorUnsupportedMedia"
            "USER_BOOK_CONNECTED" -> "apiErrorUserBookConnected"
            "READING_GOAL_YEAR_READ_ONLY" -> "apiErrorReadingGoalYearReadOnly"
            "PLANNED_YEAR_OUT_OF_RANGE" -> "apiErrorPlannedYearOutOfRange"
            "USER_BOOK_NOT_WANT_TO_READ" -> "apiErrorUserBookNotWantToRead"
            "USER_BOOK_LIMIT_REACHED" -> "apiErrorUserBookLimit"
            "USER_CLUB_LIMIT_REACHED" -> "clubLimitReachedNotice"
            "USER_ALREADY_EXISTS_USE_ANOTHER_EMAIL", "EMAIL_ALREADY_EXISTS", "EMAIL_TAKEN", "USER_ALREADY_EXISTS" ->
                "emailAlreadyRegistered"
            "EMAIL_NOT_VERIFIED" -> "emailNotVerified"
            else -> null
        }
        return when {
            key != null -> text(key, language)
            code == null -> fallback
            else -> text("apiErrorUnknown", language)
        }
    }

    /**
     * One localized subject path. Google Books returns English BISAC subject paths and no
     * request parameter localizes them, so the catalog carries one entry per subject *term*
     * and the key is derived from the raw API string: `libraryCategory` plus that term in
     * Pascal case with punctuation dropped. iOS authors the terms in `BookclubCopy`;
     * renaming one there silently unlocalizes it here. A term the catalog does not carry
     * passes through as the API sent it rather than disappearing, and terms keep the API's
     * `/` separator so a reader still sees where a genre sits inside its subject.
     */
    fun libraryCategoryLabel(category: String, language: ProductLanguage): String {
        val terms = category
            .split('/')
            .map(String::trim)
            .filter(String::isNotEmpty)
            .map { term ->
                val key = libraryCategoryKey(term)
                if (has(key)) text(key, language) else term
            }
        return if (terms.isEmpty()) category else terms.joinToString(" / ")
    }

    private fun libraryCategoryKey(term: String): String = term
        .split(Regex("[^A-Za-z0-9]+"))
        .filter(String::isNotEmpty)
        .joinToString("", prefix = "libraryCategory") { token ->
            token.substring(0, 1).uppercase(Locale.ROOT) + token.substring(1).lowercase(Locale.ROOT)
        }

    fun has(member: String, variant: Int = 1): Boolean =
        byKey.containsKey(member) || byKey.containsKey("$member.$variant")

    private fun replaceParameters(template: String, parameters: Map<String, String>): String {
        if (parameters.isEmpty()) return template
        val conditional = ConditionalCopyPattern.replace(template) { match ->
            val value = parameters[match.groupValues[1]]?.toIntOrNull()
            if (value == 1) match.groupValues[2] else match.groupValues[3]
        }
        return parameters.entries.fold(conditional) { value, (name, replacement) ->
            value.replace("{$name}", replacement)
        }
    }

    companion object {
        private val ConditionalCopyPattern = Regex("\\{([A-Za-z][A-Za-z0-9]*) == 1 \\? \"([^\"]*)\" : \"([^\"]*)\"\\}")
        private val json = Json {
            ignoreUnknownKeys = false
            explicitNulls = false
        }

        fun load(context: Context): ProductCopy {
            val document = context.assets.open("product/copy-catalog.json")
                .bufferedReader(Charsets.UTF_8)
                .use { reader -> json.decodeFromString<CopyCatalogDocument>(reader.readText()) }
            require(document.schemaVersion == 1) { "Unsupported copy catalog schema" }
            require(document.count == document.entries.size) { "Copy catalog count is stale" }
            require(document.sourceOfTruth.contains("BookclubCopy")) { "Copy catalog is not iOS-derived" }
            return ProductCopy(document.entries)
        }

        internal fun forTesting(entries: Map<String, Pair<String, String>>): ProductCopy =
            ProductCopy(
                entries.map { (key, value) ->
                    CopyEntry(
                        key = key,
                        member = key.substringBefore('.'),
                        variant = key.substringAfter('.', "1").toInt(),
                        section = "Test",
                        englishUS = value.first,
                        portugueseBR = value.second,
                        sourceLine = 0,
                    )
                }
            )
    }
}
