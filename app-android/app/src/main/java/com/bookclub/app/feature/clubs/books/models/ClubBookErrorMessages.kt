package com.bookclub.app.feature.clubs.books.models

import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure

internal fun clubBookAddErrorMessage(error: Throwable, copy: BookclubCopy): String = copy.apiErrorMessage(((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue, copy.text("clubBookAddFailed"))
internal fun clubCreateErrorMessage(error: Throwable, copy: BookclubCopy): String = copy.apiErrorMessage(((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue, copy.text("clubCreateFailed"))
fun isClubBookCapacityError(error: Throwable): Boolean = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue == "CLUB_BOOK_LIMIT_REACHED"
