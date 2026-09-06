package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedReadingFailureTest {
    @Test
    fun preservesServerReasonForFinalizationFailure() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("SHARED_READING_ROUND_GATE_OPEN"),
                serverMessage = "Every remaining Club Reading must be Read or Abandoned before early finalization.",
            )
        )

        assertEquals(
            "Every remaining Club Reading must be Read or Abandoned before early finalization.",
            sharedReadingUpdateErrorMessage(error, "The round could not be updated."),
        )
    }

    @Test
    fun fallsBackWhenServerReasonIsBlank() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("SHARED_READING_ROUND_GATE_OPEN"),
                serverMessage = "  \n",
            )
        )

        assertEquals(
            "The round could not be updated.",
            sharedReadingUpdateErrorMessage(error, "The round could not be updated."),
        )
    }
}
