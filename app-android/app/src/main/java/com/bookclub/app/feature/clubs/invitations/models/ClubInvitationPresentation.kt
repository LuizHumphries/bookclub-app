package com.bookclub.app.feature.clubs.invitations.models

import androidx.compose.ui.semantics.role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

internal fun invitationStatusLabel(status: String, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (status) {
        "open" -> "clubInvitationStatusOpen"
        "accepted" -> "clubInvitationStatusAccepted"
        "revoked" -> "clubInvitationStatusRevoked"
        "capacity_rejected" -> "clubInvitationStatusCapacityRejected"
        "creator_blocked" -> "clubInvitationStatusCreatorBlocked"
        "expired" -> "clubInvitationStatusExpired"
        else -> "clubInvitationStatusUnavailable"
    },
    language,
)

internal fun invitationStatusTone(status: String): BookclubStatusBadgeTone = when (status) {
    "open" -> BookclubStatusBadgeTone.Primary
    "revoked", "capacity_rejected", "creator_blocked", "expired" -> BookclubStatusBadgeTone.Error
    else -> BookclubStatusBadgeTone.Neutral
}

internal fun invitationStatusExplanation(status: String): String? = when (status) {
    "accepted" -> "clubInvitationStatusAcceptedExplanation"
    "revoked" -> "clubInvitationStatusRevokedExplanation"
    "capacity_rejected" -> "clubInvitationStatusCapacityRejectedExplanation"
    "creator_blocked" -> "clubInvitationStatusCreatorBlockedExplanation"
    "expired" -> "clubInvitationStatusExpiredExplanation"
    else -> null
}

internal fun localizedDate(value: String, language: ProductLanguage, copy: ProductCopy): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return copy.text("clubInvitationDateUnavailable", language)
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

internal fun transferRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubTransferRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; "member" -> 3; else -> 4 },
)

internal fun transferState(copy: ProductCopy, language: ProductLanguage, state: String): String = copy.text(
    "clubTransferState",
    language,
    variant = when (state) { "active" -> 1; "blocked" -> 2; else -> 3 },
)

internal fun memberCount(copy: ProductCopy, language: ProductLanguage, count: Int): String = copy.text(
    "clubMemberCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

internal fun formatClubRating(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else String.format("%.1f", value)
