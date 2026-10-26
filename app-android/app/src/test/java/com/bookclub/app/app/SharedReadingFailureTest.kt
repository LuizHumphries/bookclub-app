package com.bookclub.app.app

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.sharedreading.models.sharedReadingUpdateErrorMessage
import org.junit.Assert.assertEquals
import org.junit.Test

class SharedReadingFailureTest {
    private val copy = com.bookclub.app.core.copy.ProductCopy.forTesting(
        mapOf("apiErrorRoundGateOpen" to ("Finish the current reading." to "Conclua a leitura atual."))
    )

    @Test
    fun usesLocalizedCodeCopyForFinalizationFailure() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("SHARED_READING_ROUND_GATE_OPEN"),
                serverMessage = "Every remaining Club Reading must be Read or Abandoned before early finalization.",
            )
        )

        assertEquals(
            "Finish the current reading.",
            sharedReadingUpdateErrorMessage(
                error,
                copy.bookclubCopy(com.bookclub.app.core.copy.ProductLanguage.EnglishUS),
                "The round could not be updated.",
            ),
        )
    }

    @Test
    fun usesLocalizedCodeCopyWhenServerReasonIsBlank() {
        val error = ApiCallException(
            ApiFailure.UnexpectedStatus(
                status = 409,
                code = ApiErrorCode("SHARED_READING_ROUND_GATE_OPEN"),
                serverMessage = "  \n",
            )
        )

        assertEquals(
            "Conclua a leitura atual.",
            sharedReadingUpdateErrorMessage(
                error,
                copy.bookclubCopy(com.bookclub.app.core.copy.ProductLanguage.PortugueseBR),
                "The round could not be updated.",
            ),
        )
    }
}
