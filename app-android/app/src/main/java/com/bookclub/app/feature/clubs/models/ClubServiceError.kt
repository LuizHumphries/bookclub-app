package com.bookclub.app.feature.clubs.models

/** Errors shared by the Club service and the screens that coordinate its operations. */
sealed class ClubServiceError(message: String) : IllegalStateException(message) {
    data object emptyInvitationToken : ClubServiceError("Invitation token is invalid")
    data object withdrawalTargetUnavailable : ClubServiceError("Club reading is unavailable")
    data object withdrawalResponseMismatch : ClubServiceError("Club reading identity mismatch")
    data object clubBookResponseMismatch : ClubServiceError("Club book identity mismatch")
    data class malformedAnnotationsPage(val expected: Int, val received: Int) : ClubServiceError("Unexpected annotation page")
    data object nonProgressingAnnotationsPage : ClubServiceError("Annotation page did not progress")
    data object annotationPaginationLimitExceeded : ClubServiceError("Annotation page safety limit exceeded")
    data object unavailable : ClubServiceError("Club service is unavailable")
}
