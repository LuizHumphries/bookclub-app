package com.bookclub.app.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.AppSettings
import com.bookclub.app.core.auth.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.core.settings.AppIconManager
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.home.HomeView
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.streak.models.*
import com.bookclub.app.feature.streak.services.StreakFetching
import com.bookclub.app.feature.streak.store.StreakStore
import com.bookclub.app.ui.theme.BookclubTheme
import java.time.Instant
import java.util.Locale
import kotlinx.coroutines.*
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The actual Home host observes the typed owner; unknown history is distinct from a real zero. */
@RunWith(AndroidJUnit4::class)
class HomeStreakOwnerAndroidRuntimeTest {
    @get:Rule val rule = createComposeRule()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val copy = ProductCopy.load(context)
    private val settings = AppSettings(AppPreferences(context), AppIconManager(context))
    private val credentials = InMemoryCredentialStore()
    private val client = ApiClient("http://127.0.0.1:1/".toHttpUrl(), OkHttpClient(), credentials)
    private val auth = AuthService(AuthRepository(client, credentials),
        session = { AuthSessionSnapshot(AuthUser("reader-1", "Reader", "reader@example.test", true, null), 1L) },
        onUserUpdated = {}, onSignedOut = {})
    private val statsGate = CompletableDeferred<ReadingStreakStats>()
    private var statsReads = 0
    private val calendarReads = mutableListOf<String>()
    private val fetching = object : StreakFetching {
        override suspend fun getStats(): ReadingStreakStats { statsReads++; return statsGate.await() }
        override suspend fun getCalendar(from: CalendarDay, to: CalendarDay): ReadingCalendarResponse {
            calendarReads += from.iso
            return ReadingCalendarResponse(emptyList())
        }
    }
    private val streak = StreakStore(fetching, now = { Instant.parse("2026-07-10T12:00:00Z") }, scope = scope)
    private val library = LibraryStore(scope = scope)
    @After fun tearDown() { scope.cancel() }

    @Test fun unknownStreakIsHiddenRealZeroAppearsAndPagingUsesTheSameOwner() {
        rule.setContent {
            CompositionLocalProvider(LocalProductCopy provides copy, LocalAppSettings provides settings, LocalAuthService provides auth) {
                BookclubTheme(darkTheme = false) {
                    HomeView("Reader", library, onNavigate = {}, onOpenBook = {}, onReopenClub = { _, _ -> }, streak = streak, greetingHour = 8)
                }
            }
        }
        rule.waitUntil { statsReads == 1 }
        rule.onNodeWithTag("home.streak.calendar").assertDoesNotExist()
        rule.runOnIdle { statsGate.complete(ReadingStreakStats(asOfDate = "2026-07-10", currentStreak = 0)) }
        rule.waitUntil { streak.isVisibleMonthLoaded }
        rule.onNodeWithTag("home.streak.calendar").assertExists()
        rule.onNodeWithTag("home.streak.flame").assertContentDescriptionContains("0", substring = true)
        rule.onNodeWithTag("home.streak.previous-month").performClick()
        rule.waitUntil { streak.visibleMonth == CalendarMonth(2026, 6) && streak.isVisibleMonthLoaded }
        rule.onNodeWithTag("home.streak.month").assertTextEquals(CalendarMonth(2026, 6).title(Locale.forLanguageTag(settings.language.tag)))
        assertEquals(1, statsReads)
        assertEquals(listOf("2026-07-01", "2026-06-01"), calendarReads)
    }
}
