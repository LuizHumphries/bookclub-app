package com.bookclub.app.feature.clubs.state

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

internal interface ClubReadingsHost {
    fun closeAllSheets()
    fun loadProduct(force: Boolean = false)
    fun loadClub(clubId: String, force: Boolean = false): Unit
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit
    fun setClubMutation(active: Boolean): Unit
    fun setClubFailure(error: Throwable?, fallbackKey: String): Unit
    fun loadSharedReadingRounds(clubId: String, force: Boolean = false)
    fun refreshClubProjectionsAfterLibraryMutation(userBookId: String)
    fun insertUserBook(userBook: APIUserBook)
    var productHasLoaded: Boolean
}
