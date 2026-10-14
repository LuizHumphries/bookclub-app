package com.bookclub.app.feature.sharedreading.state

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*

internal interface SharedReadingHost {
    fun loadProduct(force: Boolean = false)
    fun markClubBookPastRead(clubId: String, clubBookId: String, pastReadAt: String?)
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState)
}
