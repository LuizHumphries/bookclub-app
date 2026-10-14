package com.bookclub.app.feature.library

import com.bookclub.app.app.*
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

internal interface LibraryHost {
    fun onAuthenticatedMutationSucceeded(operation: OperationId)
    fun loadStreak(month: java.time.LocalDate? = null)
    fun closeAllSheets()
    fun loadSharedClubBook(clubId: String, clubBookId: String, force: Boolean = false)
    fun refreshClubProjectionsAfterLibraryMutation(userBookId: String)
}
