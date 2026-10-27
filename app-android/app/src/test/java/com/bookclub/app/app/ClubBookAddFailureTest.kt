package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import org.junit.Assert.assertEquals
import org.junit.Test
import com.bookclub.app.feature.clubs.books.models.*
import com.bookclub.app.core.copy.*

class ClubBookAddFailureTest {
    private val copy = ProductCopy.forTesting(mapOf(
        "clubBookFull" to ("clubBookFull" to "clubBookFull"),
        "clubBookAddFailed" to ("clubBookAddFailed" to "clubBookAddFailed"),
        "clubCreateFailed" to ("clubCreateFailed" to "clubCreateFailed"),
        "clubLimitReachedNotice" to ("clubLimitReachedNotice" to "clubLimitReachedNotice"),
        "apiErrorRequestAlreadyUsed" to ("apiErrorRequestAlreadyUsed" to "apiErrorRequestAlreadyUsed"),
    )).bookclubCopy(ProductLanguage.EnglishUS)
    @Test
    fun capacityConflictUsesFullMessage() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("CLUB_BOOK_LIMIT_REACHED"),
                serverMessage = "The Club has reached its available Book limit.",
            )
        )

        assertEquals("clubBookFull", clubBookAddErrorMessage(error, copy))
    }

    @Test
    fun unrelatedConflictUsesItsSafeLocalizedMessage() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("IDEMPOTENCY_KEY_REUSED"),
                serverMessage = "Mutation key was already used.",
            )
        )

        assertEquals("apiErrorRequestAlreadyUsed", clubBookAddErrorMessage(error, copy))
    }
}
