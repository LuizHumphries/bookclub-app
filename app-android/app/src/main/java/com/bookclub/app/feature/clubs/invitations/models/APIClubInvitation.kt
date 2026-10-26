package com.bookclub.app.feature.clubs.invitations.models

import com.bookclub.app.core.copy.BookclubCopy
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.serialization.Serializable

@Serializable
data class APIClubInvitation(val id: String, val clubId: String, val creatorMembershipId: String,
    val acceptedMembershipId: String?, val expiresAt: String, val closedAt: String?, val closeReason: String?,
    val createdAt: String, val status: String) {
    companion object {}
}

@Serializable
data class APIIssuedClubInvitation(val invitation: APIClubInvitation, val token: String, val shareUrl: String?)
