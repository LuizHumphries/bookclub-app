package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubVaultNotesSection(copy: BookclubCopy, isInitialLoad: Boolean, errorMessage: String?, hasEntries: Boolean,
    reviewEntries: List<APIClubBookShared>, viewerMembershipID: String?, viewerRating: Double?, viewerTrackedPages: Long?,
    onViewMore: () -> Unit, onReport: (APIClubBookAnnotation) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        ClubVaultNotesHeader(copy)
        ClubVaultEntryList(copy, isInitialLoad, errorMessage, hasEntries, reviewEntries, viewerMembershipID, viewerRating, viewerTrackedPages, onViewMore, onReport)
    }
}
