package com.bookclub.app.feature.clubs.members

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.detail.ClubDetailLoadingState
import com.bookclub.app.feature.clubs.detail.ClubMembersSection
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

/** The Club's whole roster on its own route: the same rows and member actions as the detail section. */
@Composable
fun ClubMembersScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    val error = clubsState.detailErrors[clubId]
    // A Club that no longer exists is removed with this route by the load itself.
    LaunchedEffect(clubId) { actions.loadClub(clubId, true) }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.ClubDetail,
        isRefreshing = isLoading && snapshot != null,
        onRefresh = { actions.loadClub(clubId, true) },
        bottomPadding = BookclubSpace.s1,
        modifier = Modifier.testTag("club.members.screen"),
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(
            copy.text("clubMembersTitle", language),
            style = BookclubThemeValues.type.headlineLarge,
            modifier = Modifier.semantics { heading() },
        )
        if (error != null) {
            BookclubNotice(error, true)
            BookclubButton(
                copy.text("clubRetry", language),
                onClick = { actions.loadClub(clubId, true) },
                variant = BookclubButtonVariant.Text,
                enabled = !isLoading,
                isLoading = isLoading,
            )
        }
        if (snapshot == null) {
            if (error == null) ClubDetailLoadingState(copy.text("clubLoading", language))
        } else {
            Box(Modifier.testTag("club.members.list")) {
                ClubMembersSection(
                    snapshot,
                    clubCapabilities(snapshot),
                    copy,
                    language,
                    (state.session as? SessionState.Authenticated)?.user?.id,
                    actions,
                )
            }
        }
    }
}
