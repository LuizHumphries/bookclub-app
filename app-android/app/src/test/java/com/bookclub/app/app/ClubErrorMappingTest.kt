package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.clubs.Club
import org.junit.Assert.assertEquals
import org.junit.Test

class ClubErrorMappingTest {
    @Test
    fun userClubLimitIsRecognizedForInvitationSheet() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 422,
                code = ApiErrorCode("USER_CLUB_LIMIT_REACHED"),
                serverMessage = "Club limit reached.",
            )
        )

        assertEquals(true, isUserClubLimitReached(error))
    }

    @Test
    fun userClubLimitUsesNeutralLimitCopy() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 422,
                code = ApiErrorCode("USER_CLUB_LIMIT_REACHED"),
                serverMessage = "Club limit reached.",
            )
        )

        assertEquals("clubLimitReachedNotice", clubErrorKey(error, "clubCreateFailed"))
    }

    @Test
    fun unrelatedFailureKeepsRequestedFallback() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 500,
                code = ApiErrorCode("INTERNAL_SERVER_ERROR"),
                serverMessage = "Try again later.",
            )
        )

        assertEquals("clubCreateFailed", clubErrorKey(error, "clubCreateFailed"))
    }
}
