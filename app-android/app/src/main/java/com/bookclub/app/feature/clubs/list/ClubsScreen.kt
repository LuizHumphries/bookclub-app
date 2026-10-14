package com.bookclub.app.feature.clubs.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.isClubMembershipLimitReachedForFreeTier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.feature.clubs.models.isClubCreationBlockedByFreeLimit
import com.bookclub.app.feature.clubs.list.ClubsLoadingState
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun ClubsScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val library = state.product.library
    val clubsState = state.product.clubs
    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
        ) {
            Text(copy.text("clubsTitle", language), style = BookclubThemeValues.type.headlineLarge)
            clubsState.mutationMessage?.takeIf { !clubsState.mutationFailed }?.let { BookclubNotice(it, false) }
            when {
                library.clubs.isEmpty() && library.isInitialLoad ->
                    ClubsLoadingState(copy.text("clubsLoading", language))
                library.clubs.isEmpty() && clubsState.listError != null -> BookclubEmptyState(
                    title = copy.text("clubsLoadFailed", language),
                    body = copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.sunset,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadProduct(true) },
                )
                library.clubs.isEmpty() -> BookclubEmptyState(
                    title = copy.text("noClubsTitle", language),
                    body = copy.text("noClubsBody", language),
                    icon = Icons.Outlined.Groups,
                    accent = BookclubThemeValues.accents.lagoon,
                    action = copy.text("clubsCreateAction", language),
                    onAction = { actions.openDetail(AppRoute.CreateClub) },
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    library.clubs.forEach { club ->
                        val joinAnimationToken = clubsState.acceptedFeedbackToken
                            .takeIf { it > 0L && clubsState.acceptedFeedbackClubId == club.id }
                        ClubRow(
                            club,
                            clubsState.summaries[club.id],
                            clubsState.snapshots[club.id],
                            copy,
                            language,
                            joinAnimationToken,
                            actions.clearAcceptedClubFeedback,
                        ) { actions.openDetail(AppRoute.Club(club.id)) }
                    }
                }
            }
            Spacer(Modifier.height(BookclubSpace.bottomContentInset))
        }
        ClubsFloatingActions(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            copy = copy,
            language = language,
            onEnterClub = {
                if (isClubMembershipLimitReachedForFreeTier(library.clubs)) {
                    actions.showSheet(ProductSheet.ClubLimit)
                } else {
                    actions.showSheet(ProductSheet.EnterClub)
                }
            },
            onCreateClub = {
                if (isClubCreationBlockedByFreeLimit(library.clubs)) {
                    actions.showSheet(ProductSheet.ClubLimit)
                } else {
                    actions.openDetail(AppRoute.CreateClub)
                }
            },
        )
    }
}
