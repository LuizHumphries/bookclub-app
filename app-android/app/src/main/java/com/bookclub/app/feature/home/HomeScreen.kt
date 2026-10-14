package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.HomeStreakSection
import com.bookclub.app.ui.RecompositionProbe
import com.bookclub.app.ui.components.BookclubIdentityName
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.displayName
import com.bookclub.app.ui.theme.BookclubPageBackdropExtent
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import java.time.LocalTime

@Composable
fun HomeScreen(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    greetingHour: Int = LocalTime.now().hour,
) {
    RecompositionProbe("HomeScreen")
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
            HomeStats(library.entries, copy, language, actions)

            HomeStreakSection(state.product.streak, copy, language, actions, library.entries)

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

            HomeBadgesPreview(language, state.product.badges, copy, actions)
        }
    }
}

internal fun homeGreetingVariant(hour: Int): Int = when (hour) {
    in 5..11 -> 1
    in 12..17 -> 2
    else -> 3
}

internal fun homeGreetingText(
    copy: ProductCopy,
    language: ProductLanguage,
    readings: List<LibraryEntry>,
    hour: Int,
): String {
    val activeReading = readings.firstOrNull {
        it.status == ReadingStatus.Reading || it.status == ReadingStatus.Paused
    }
    return activeReading?.let {
        copy.text(
            "homeGreetingResume",
            language,
            parameters = mapOf("title" to it.book.title),
        )
    } ?: copy.text(
        "homeGreeting",
        language,
        variant = homeGreetingVariant(hour),
    )
}

/** Home keeps one live status group together, then falls back to one next book. */
internal fun homeReadingEntries(entries: List<LibraryEntry>): List<LibraryEntry> {
    val reading = entries.filter { it.status == ReadingStatus.Reading }
    if (reading.isNotEmpty()) return reading

    val paused = entries.filter { it.status == ReadingStatus.Paused }
    if (paused.isNotEmpty()) return paused

    return entries.firstOrNull(LibraryEntry::isWantToRead)?.let(::listOf).orEmpty()
}

internal fun reconcileHomeSelection(ids: List<String>, selectedID: String?): String? =
    selectedID?.takeIf(ids::contains) ?: ids.firstOrNull()

internal fun homeSectionCounterAccessibility(
    copy: ProductCopy,
    language: ProductLanguage,
    index: Int,
    total: Int,
): String = copy.text(
    "homeCarouselPageAccessibility",
    language,
    parameters = mapOf("page" to (index + 1).toString(), "total" to total.toString()),
)
