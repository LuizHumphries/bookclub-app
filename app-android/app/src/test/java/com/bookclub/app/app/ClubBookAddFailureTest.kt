package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.clubs.Club
import org.junit.Assert.assertEquals
import org.junit.Test

class ClubBookAddFailureTest {
    @Test
    fun capacityConflictUsesFullMessage() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("CLUB_BOOK_LIMIT_REACHED"),
                serverMessage = "The Club has reached its available Book limit.",
            )
        )

        assertEquals("clubBookFull", clubBookAddErrorKey(error))
    }

    @Test
    fun unrelatedConflictKeepsGenericMessage() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("IDEMPOTENCY_KEY_REUSED"),
                serverMessage = "Mutation key was already used.",
            )
        )

        assertEquals("clubBookAddFailed", clubBookAddErrorKey(error))
    }
}
