package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import org.junit.Assert.assertEquals
import org.junit.Test
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.core.copy.*

class ClubErrorMappingTest {
    private val copy = ProductCopy.forTesting(mapOf(
        "clubBookFull" to ("clubBookFull" to "clubBookFull"),
        "clubBookAddFailed" to ("clubBookAddFailed" to "clubBookAddFailed"),
        "clubCreateFailed" to ("clubCreateFailed" to "clubCreateFailed"),
        "clubLimitReachedNotice" to ("clubLimitReachedNotice" to "clubLimitReachedNotice"),
        "apiErrorInternal" to ("apiErrorInternal" to "apiErrorInternal"),
    )).bookclubCopy(ProductLanguage.EnglishUS)
    @Test
    fun userClubLimitUsesNeutralLimitCopy() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 422,
                code = ApiErrorCode("USER_CLUB_LIMIT_REACHED"),
                serverMessage = "Club limit reached.",
            )
        )

        assertEquals("clubLimitReachedNotice", clubCreateErrorMessage(error, copy))
    }

    @Test
    fun internalFailureUsesItsSafeLocalizedMessage() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 500,
                code = ApiErrorCode("INTERNAL_SERVER_ERROR"),
                serverMessage = "Try again later.",
            )
        )

        assertEquals("apiErrorInternal", clubCreateErrorMessage(error, copy))
    }
}
