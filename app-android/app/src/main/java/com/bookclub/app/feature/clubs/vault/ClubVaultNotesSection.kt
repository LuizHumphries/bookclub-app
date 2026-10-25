package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.LibraryEntry
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultNotesSection(
    shared: List<SharedClubBookEntry>?,
    sharedError: String?,
    local: LibraryEntry?,
    allEntriesOpen: Boolean,
    clubId: String,
    clubBookId: String,
    viewerMembershipId: String?,
    viewerTrackedPages: Int?,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    onAllEntriesOpenChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        ClubVaultNotesHeader(copy = copy, language = language)
        ClubVaultEntryList(
            shared = shared,
            sharedError = sharedError,
            local = local,
            clubId = clubId,
            clubBookId = clubBookId,
            viewerMembershipId = viewerMembershipId,
            viewerTrackedPages = viewerTrackedPages,
            allEntriesOpen = allEntriesOpen,
            copy = copy,
            language = language,
            actions = actions,
            onAllEntriesOpenChange = onAllEntriesOpenChange,
        )
    }
}
