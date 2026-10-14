package com.bookclub.app.feature.clubs.vault

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

/** Page shown while the vault book is not in the club snapshot: loading placeholder or retryable failure. */
@Composable
internal fun ClubVaultBookUnavailable(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.None,
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        if (clubId in state.product.clubs.loadingClubIds || (snapshot == null && state.product.clubs.detailErrors[clubId] == null)) {
            ClubVaultLoadingState(copy.text("clubVaultLoading", language))
        } else {
            BookclubEmptyState(
                copy.text("clubLoadFailedTitle", language),
                copy.text("clubLoadFailed", language),
                Icons.Outlined.AutoStories,
                accent = BookclubThemeValues.accents.lagoon,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadClub(clubId, true) },
            )
        }
    }
}
