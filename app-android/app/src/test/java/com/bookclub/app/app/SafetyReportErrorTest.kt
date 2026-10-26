package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import org.junit.Assert.assertEquals
import org.junit.Test
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.vault.models.safetyReportSubmissionMessage

class SafetyReportErrorTest {
    private val copy = ProductCopy.forTesting(
        mapOf(
            "safetyReportBadRequest" to ("bad request" to "bad request pt"),
            "safetyReportForbidden" to ("forbidden" to "forbidden pt"),
            "safetyReportNotFound" to ("not found" to "not found pt"),
            "safetyReportConflict" to ("conflict" to "conflict pt"),
            "safetyReportRateLimited" to ("rate limited" to "rate limited pt"),
            "safetyReportFailed" to ("failed" to "failed pt"),
        )
    )

    @Test
    fun mapsDocumentedStatusesWithoutSurfacingServerText() {
        val expected = mapOf(
            400 to "bad request",
            403 to "forbidden",
            404 to "not found",
            409 to "conflict",
            429 to "rate limited",
            500 to "failed",
        )

        expected.forEach { (status, message) ->
            val error = ApiCallException(
                ApiFailure.UnexpectedStatus(
                    status = status,
                    code = null,
                    serverMessage = "internal server wording",
                )
            )
            assertEquals(message, safetyReportSubmissionMessage(error, copy.bookclubCopy(ProductLanguage.EnglishUS)))
        }
    }

    @Test
    fun transportAndMalformedBodyFailuresUseGenericCopyInPortuguese() {
        val error = ApiCallException(ApiFailure.UnexpectedBody("createSafetyReport", 200))
        assertEquals(
            "failed pt",
            safetyReportSubmissionMessage(error, copy.bookclubCopy(ProductLanguage.PortugueseBR)),
        )
    }
}
