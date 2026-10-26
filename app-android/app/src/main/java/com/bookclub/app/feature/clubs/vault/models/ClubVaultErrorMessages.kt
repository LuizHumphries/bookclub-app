package com.bookclub.app.feature.clubs.vault.models

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.copy.BookclubCopy
import java.io.IOException

fun isRetryableShelfMutationError(error: Throwable): Boolean = error is IOException || (error as? ApiCallException)?.failure is ApiFailure.Transport
internal fun safetyReportSubmissionMessage(error: Throwable, copy: BookclubCopy): String {
    val status = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.status
    return copy.text(when (status) { 400 -> "safetyReportBadRequest"; 403 -> "safetyReportForbidden"; 404 -> "safetyReportNotFound"; 409 -> "safetyReportConflict"; 429 -> "safetyReportRateLimited"; else -> "safetyReportFailed" })
}
