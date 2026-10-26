package com.bookclub.app.feature.clubs.invitations.models

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.contract.InvitationStatus
import com.bookclub.app.ui.components.BookclubStatusBadgeTone
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

enum class ClubInvitationBadgeTone {
    Neutral, Primary, Progress, Error;
    val bookclubTone: BookclubStatusBadgeTone get() = when (this) {
        Neutral -> BookclubStatusBadgeTone.Neutral
        Primary -> BookclubStatusBadgeTone.Primary
        Progress -> BookclubStatusBadgeTone.Progress
        Error -> BookclubStatusBadgeTone.Error
    }
}

data class ClubInvitationStatusPresentation(val label: String, val tone: ClubInvitationBadgeTone, val explanation: String?) {
    companion object {
        internal fun make(status: InvitationStatus, copy: BookclubCopy): ClubInvitationStatusPresentation {
            val key = when (status) {
                InvitationStatus.Open -> "Open"; InvitationStatus.Accepted -> "Accepted"; InvitationStatus.Revoked -> "Revoked"
                InvitationStatus.CapacityRejected -> "CapacityRejected"; InvitationStatus.CreatorBlocked -> "CreatorBlocked"
                InvitationStatus.Expired -> "Expired"; else -> "Unavailable"
            }
            val tone = when (status) {
                InvitationStatus.Open -> ClubInvitationBadgeTone.Primary
                InvitationStatus.Revoked, InvitationStatus.CapacityRejected, InvitationStatus.CreatorBlocked, InvitationStatus.Expired -> ClubInvitationBadgeTone.Error
                else -> ClubInvitationBadgeTone.Neutral
            }
            return ClubInvitationStatusPresentation(copy.text("clubInvitationStatus$key"), tone,
                if (key in setOf("Open", "Unavailable")) null else copy.text("clubInvitationStatus${key}Explanation"))
        }
    }
}

val APIClubInvitation.createdDate: Instant? get() = runCatching { Instant.parse(createdAt) }.getOrNull()
val APIClubInvitation.expiryDate: Instant? get() = runCatching { Instant.parse(expiresAt) }.getOrNull()
internal fun APIClubInvitation.localizedCreatedDate(copy: BookclubCopy): String = localizedDate(createdDate, copy)
internal fun APIClubInvitation.localizedExpiryDate(copy: BookclubCopy): String = localizedDate(expiryDate, copy)
private fun localizedDate(value: Instant?, copy: BookclubCopy): String = value?.let {
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.forLanguageTag(copy.language.tag))
        .withZone(ZoneId.systemDefault()).format(it)
} ?: copy.text("clubInvitationDateUnavailable")

fun APIClubInvitation.Companion.newestFirst(invitations: List<APIClubInvitation>): List<APIClubInvitation> = invitations.sortedWith(
    compareByDescending<APIClubInvitation> { it.createdDate ?: Instant.MIN }.thenByDescending { it.id }).distinctBy { it.id }
