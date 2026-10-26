package com.bookclub.app.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.home.components.*
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.*
import com.bookclub.app.feature.readinggoal.components.ReadingGoalHomeCard
import com.bookclub.app.feature.readinggoal.store.ReadingGoalStore
import com.bookclub.app.feature.streak.StreakCalendarSection
import com.bookclub.app.feature.streak.daylog.*
import com.bookclub.app.feature.streak.models.CalendarDay
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.time.Instant
import java.time.LocalTime

/** Native view storage corresponding to the Swift HomeView's retained @State fields. */
private class HomeViewState(val hour: Int) {
    var finishStats: BookclubCompletionStats? by mutableStateOf(null)
    var clubPendingReopen: ClubSummary? by mutableStateOf(null)
    var dayLogModel: StreakDayLogModel? by mutableStateOf(null)
    val dayLogInFlight = StreakDayLogInFlight()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeView(
    userName: String,
    store: LibraryStore,
    namespace: BookclubZoomScope? = null,
    onNavigate: (HomeRoute) -> Unit,
    onOpenBook: (String) -> Unit,
    onReopenClub: suspend (String, String) -> Unit,
    badges: BadgesStore? = null,
    onOpenBadges: () -> Unit = {},
    streak: StreakStore? = null,
    readingGoal: ReadingGoalStore? = null,
    onOpenReadingGoal: () -> Unit = {},
    greetingHour: Int = LocalTime.now().hour,
) {
    val state = rememberBookclubRouteState("home") { HomeViewState(greetingHour) }
    val settings = LocalAppSettings.current
    val auth = LocalAuthService.current
    val catalog = LocalProductCopy.current
    val copy = catalog.bookclubCopy(settings.language)
    val library by store.state.collectAsState()
    val readings = remember(library.books) { store.homeReadings }
    val clubs = remember(library.clubs) { store.homeClubs }
    fun openDayLog(day: CalendarDay, currentStreak: StreakStore) {
        if (!StreakDayKind.classify(day, currentStreak.today).isLoggable) return
        val books = library.books.filter { it.status == ReadingStatus.reading }
        val openToday = currentStreak.today
        val zone = currentStreak.stats?.timeZone
        val accountID = auth.currentUser?.id
        val generation = auth.sessionGeneration
        fun isCurrentSession() = accountID != null && auth.currentUser?.id == accountID && auth.sessionGeneration == generation
        state.dayLogModel = StreakDayLogModel(day, openToday, books, mode = StreakDayLogMode.PagesRead,
            todayAtSubmit = { StreakDayLogClock.todayAtSubmit(openToday, zone, Instant.now()) }) { id, page, readAt ->
            state.dayLogInFlight.run(id) {
                if (!isCurrentSession()) throw kotlinx.coroutines.CancellationException()
                val updated = store.setPage(page, readAt, forID = id)
                if (!isCurrentSession()) throw kotlinx.coroutines.CancellationException()
                updated?.record?.activityDayReason
            }
        }
    }
    LaunchedEffect(store, badges, streak, readingGoal) {
        store.loadIfNeeded()
        badges?.loadIfNeeded()
        streak?.refresh()
        readingGoal?.refresh()
    }
    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Home, backdropExtent = BookclubPageBackdropExtent.Content) {
        Column(Modifier.fillMaxWidth()) {
            Text(homeGreetingText(copy, readings, state.hour), style = BookclubThemeValues.type.bodyLarge,
                color = BookclubThemeValues.colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            BookclubIdentityName(userName, color = BookclubThemeValues.colors.primary)
        }
        if (library.isInitialLoad && library.books.isEmpty() && library.clubs.isEmpty()) HomeLoadingState(copy.text("homeLoading"))
        else {
            ReadingStats(store, copy) { onNavigate(HomeRoute.Library(it)) }
            if (streak != null && (streak.stats != null || streak.hasLoadFailure))
                StreakCalendarSection(streak, copy, settings.language) { openDayLog(it, streak) }
            readingGoal?.let { ReadingGoalHomeCard(it, copy, onOpenReadingGoal) }
            HomeReadingCarousel(readings, store, copy, namespace = namespace, onNavigateToSearch = { onNavigate(HomeRoute.Search) }, onOpenBook = onOpenBook,
                onFinish = { state.finishStats = it })
            HomeClubCarousel(clubs, copy, onNavigateToCreate = { onNavigate(HomeRoute.CreateClub) },
                onOpenClub = { onNavigate(HomeRoute.Club(it)) }, onRequestReopen = { state.clubPendingReopen = it })
            badges?.let { BadgesHomePreview(it, copy, onOpenBadges) }
        }
    }
    state.finishStats?.let { stats ->
        BookclubFinishCelebration(copy.text("bookCelebrationTitle"), copy.text("bookCelebrationBody"), copy.text("bookCelebrationDone"),
            onDismiss = { if (state.finishStats === stats) state.finishStats = null }, stats = stats,
            pagesLabel = copy.text("bookCompletionPages"), daysLabel = copy.text("bookCompletionDays"), streakLabel = copy.text("bookCompletionStreak"))
    }
    state.dayLogModel?.let { model ->
        val allowed = remember(model) { mutableStateOf(true) }
        val currentAllowed by rememberUpdatedState(allowed.value)
        val dismiss = { if (state.dayLogModel === model) state.dayLogModel = null }
        ModalBottomSheet(onDismissRequest = { if (allowed.value) dismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true,
            confirmValueChange = { it != SheetValue.Hidden || currentAllowed })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides dismiss, LocalBookclubSheetDismissAllowed provides allowed) {
                StreakDayLogSheet(model, copy, streakDayLabel(model.day, settings.language))
            }
        }
    }
    state.clubPendingReopen?.let { club ->
        val allowed = remember(club.id) { mutableStateOf(true) }
        val currentAllowed by rememberUpdatedState(allowed.value)
        val dismiss = { if (state.clubPendingReopen?.id == club.id) state.clubPendingReopen = null }
        ModalBottomSheet(onDismissRequest = { if (allowed.value) dismiss() }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false,
            confirmValueChange = { it != SheetValue.Hidden || currentAllowed })) {
        com.bookclub.app.ui.NativeSheetPresentationEffect()

            CompositionLocalProvider(LocalDismiss provides dismiss, LocalBookclubSheetDismissAllowed provides allowed) { HomeClubReopenSheet(club, copy, onReopenClub) }
        }
    }
}
