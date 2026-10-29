package com.bookclub.app.feature.badges

import android.animation.ValueAnimator
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.auth.AuthSessionSnapshot
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.security.InMemoryCredentialStore
import com.bookclub.app.feature.badges.models.BadgeDefinition
import com.bookclub.app.feature.badges.models.BadgeFamily
import com.bookclub.app.feature.badges.views.BadgeAwardModal
import com.bookclub.app.ui.LocalAuthService
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.theme.BookclubMotion
import com.bookclub.app.ui.theme.BookclubTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Actual modal callbacks read one authoritative session; the retained Task is deliberately held. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BadgeAwardModalAndroidRuntimeTest {
    @get:Rule val rule = createComposeRule()
    private val scheduler = TestCoroutineScheduler()
    private val taskScope = CoroutineScope(SupervisorJob() + StandardTestDispatcher(scheduler))
    private val catalog = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext)
    private val copy = catalog.bookclubCopy(ProductLanguage.EnglishUS)
    private var current = snapshot("reader-a", 1L)
    private val credentials = InMemoryCredentialStore()
    private val client = ApiClient("http://127.0.0.1:1/".toHttpUrl(), OkHttpClient(), credentials)
    private val auth = AuthService(AuthRepository(client, credentials), session = { current },
        onUserUpdated = {}, onSignedOut = {})
    private val presentation = mutableIntStateOf(0)
    private val pages = mutableListOf<Pair<Long, String>>()
    private val dismissals = mutableListOf<Pair<Long, List<String>>>()
    private val first = badge("first_book_added")
    private val second = badge("first_club_created")

    @After fun tearDown() { taskScope.cancel() }

    @Test fun heldDismissalCannotAcknowledgeSameBadgeAfterAccountReplacement() {
        assertTrue("the delayed-dismissal path requires native animators enabled", ValueAnimator.areAnimatorsEnabled())
        show { listOf(first) }
        rule.waitUntil(timeoutMillis = 10_000) { pages == listOf(1L to first.id) }
        rule.onNodeWithText(copy.text("badgeAwardDone")).performClick()
        // Start the real dismissal task and stop at its duration delay before replacing auth.
        rule.runOnIdle { scheduler.runCurrent() }
        assertEquals(emptyList<Pair<Long, List<String>>>(), dismissals)
        rule.runOnIdle {
            current = snapshot("reader-b", 2L)
            auth.sessionDidChange()
            scheduler.advanceTimeBy(BookclubMotion.baseMillis.toLong())
            scheduler.runCurrent()
        }
        assertEquals("an old same-ID award must not reach the next account's queue", emptyList<Pair<Long, List<String>>>(), dismissals)

        // A fresh presentation for the new account must still publish and dismiss that same ID.
        rule.runOnIdle { presentation.intValue++ }
        rule.waitUntil(timeoutMillis = 10_000) { pages.lastOrNull() == (2L to first.id) }
        rule.onNodeWithText(copy.text("badgeAwardDone")).performClick()
        rule.runOnIdle { scheduler.advanceUntilIdle() }
        assertEquals(listOf(2L to listOf(first.id)), dismissals)
    }

    @Test fun oldPagerCannotPublishSameIdsAfterSameAccountReauthentication() {
        show { listOf(first, second) }
        rule.waitUntil(timeoutMillis = 10_000) { pages == listOf(1L to first.id) }
        rule.runOnIdle {
            current = snapshot("reader-a", 2L)
            auth.sessionDidChange()
        }
        nextPage(from = 1)
        rule.onNodeWithContentDescription(pageLabel(2)).assertExists()
        rule.runOnIdle { assertEquals(listOf(1L to first.id), pages) }

        // The new session can observe both pages when the shell gives it a new presentation.
        rule.runOnIdle { presentation.intValue++ }
        rule.waitUntil(timeoutMillis = 10_000) { pages.lastOrNull() == (2L to first.id) }
        nextPage(from = 1)
        rule.waitUntil(timeoutMillis = 10_000) { pages.lastOrNull() == (2L to second.id) }
        assertEquals(listOf(1L to first.id, 2L to first.id, 2L to second.id), pages)
    }

    @Test fun aNewShortAwardBatchRestoresVisibleActionsAfterAnOverflowingPage() {
        val longAward = badge("long-award").copy(title = "A long award title with many words. ".repeat(80))
        val shortAward = badge("short-award").copy(title = "Short award")
        val items = mutableStateOf(listOf(longAward))
        show { items.value }
        rule.waitUntil(timeoutMillis = 10_000) { pages.lastOrNull()?.second == longAward.id }
        rule.waitForIdle()
        rule.onNodeWithText(copy.text("badgeAwardDone")).assertIsNotDisplayed()

        rule.runOnIdle { items.value = listOf(shortAward) }
        rule.waitUntil(timeoutMillis = 10_000) { pages.lastOrNull()?.second == shortAward.id }
        rule.waitForIdle()
        rule.onNodeWithText("Short award").assertIsDisplayed()
        rule.onNodeWithText(copy.text("badgeAwardDone")).assertIsDisplayed()
    }

    private fun pageLabel(page: Int) = copy.text("badgeAwardPage", parameters = mapOf("page" to "$page", "total" to "2"))

    /** The page dots are the pager's only control; TalkBack pages them through their scroll action. */
    private fun nextPage(from: Int) {
        rule.onNodeWithContentDescription(pageLabel(from)).performSemanticsAction(SemanticsActions.ScrollBy) { it(1f, 0f) }
        rule.waitForIdle()
    }

    private fun show(items: () -> List<BadgeDefinition>) {
        rule.setContent {
            CompositionLocalProvider(LocalProductCopy provides catalog, LocalAuthService provides auth,
                LocalBookclubTaskScope provides taskScope, LocalDismiss provides {}) {
                BookclubTheme(darkTheme = false) {
                    key(presentation.intValue) {
                        BadgeAwardModal(items(), copy, animatesEntrance = false,
                            onPageAppeared = { pages += current.generation to it },
                            onDone = { dismissals += current.generation to it })
                    }
                }
            }
        }
    }

    private fun snapshot(id: String, generation: Long) = AuthSessionSnapshot(
        AuthUser(id, "Reader", "reader@example.test", true, null), generation)
    private fun badge(id: String) = BadgeDefinition(id, BadgeFamily.FirstEvents, "Badge", "Description",
        null, "2026-10-26T12:00:00Z", null)
}
