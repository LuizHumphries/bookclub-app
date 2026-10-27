package com.bookclub.app.core.copy

import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure

internal fun localizedAPIErrorMessage(error: Throwable, copy: BookclubCopy, fallback: String): String {
    val failure = (error as? ApiCallException)?.failure ?: return fallback
    return copy.apiErrorMessage((failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue, fallback)
}
