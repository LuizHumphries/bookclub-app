package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.core.product.userbook.ReadingStatus
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.streak.StreakCalendarSection
import com.bookclub.app.feature.readinggoal.components.ReadingGoalHomeCard
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.app.AppRoute
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageBackdropExtent
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.LocalTime

@Composable
internal fun HomeView(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    greetingHour: Int = LocalTime.now().hour,
    readingGoalStore: ReadingGoalStore? = null,
) {
    RecompositionProbe("HomeView")
    val language = state.language
    val library = state.product.library
    // Derived once per input change: a new list instance per recomposition would defeat the
    // carousels' skipping (unstable params compare by identity) on every streak page.
    val homeReadings = remember(library.entries) { homeReadingEntries(library.entries) }
    val clubSummaries = state.product.clubs.summaries
    val clubSnapshots = state.product.clubs.snapshots
    val homeClubs = remember(library.clubs, clubSummaries, clubSnapshots) {
        homeClubProjectionOrder(homeClubProjections(library.clubs, clubSummaries, clubSnapshots))
    }

    BookclubPage(
        flow = BookclubPageFlow.Page,
        backdrop = PageBackdrop.Home,
        backdropExtent = com.bookclub.app.ui.theme.BookclubPageBackdropExtent.Content,
    ) {
        Column {
            Text(
                homeGreetingText(copy, language, homeReadings, greetingHour),
                modifier = Modifier.fillMaxWidth(),
                style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            BookclubIdentityName(
                name = user.displayName,
                color = BookclubThemeValues.colors.primary,
            )
        }

        if (library.isInitialLoad && library.entries.isEmpty() && library.clubs.isEmpty()) {
            HomeLoadingState(copy.text("homeLoading", language))
        } else {
            ReadingStats(library.entries, copy, language, actions)

            StreakCalendarSection(state.product.streak, copy, language, actions, library.entries)

            readingGoalStore?.let { store ->
                ReadingGoalHomeCard(store, copy) { actions.openDetail(AppRoute.ReadingGoal) }
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                HomeReadingCarousel(
                    entries = homeReadings,
                    copy = copy,
                    language = language,
                    operationErrors = library.operationErrors,
                    actions = actions,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                HomeClubCarousel(
                    projections = homeClubs,
                    copy = copy,
                    language = language,
                    actions = actions,
                )
            }

            BadgesHomePreview(language, state.product.badges, copy, actions)
        }
    }
}

/** Home keeps one live status group together, then falls back to one next book. */
internal fun homeReadingEntries(entries: List<LibraryBook>): List<LibraryBook> {
    val reading = entries.filter { it.status == ReadingStatus.Reading }
    if (reading.isNotEmpty()) return reading

    val paused = entries.filter { it.status == ReadingStatus.Paused }
    if (paused.isNotEmpty()) return paused

    return entries.firstOrNull(LibraryBook::isWantToRead)?.let(::listOf).orEmpty()
}
