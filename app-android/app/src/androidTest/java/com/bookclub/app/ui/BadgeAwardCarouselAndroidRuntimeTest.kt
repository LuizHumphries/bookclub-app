package com.bookclub.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.BadgeDefinition
import com.bookclub.app.core.product.BadgeFamily
import com.bookclub.app.ui.theme.BookclubTheme
import androidx.test.platform.app.InstrumentationRegistry
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class BadgeAwardCarouselAndroidRuntimeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun threePageCarouselSupportsArrowsSwipeAndBothActions() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val copy = ProductCopy.load(context)
        val shownIDs = CopyOnWriteArrayList<String>()
        val doneCount = AtomicInteger(0)
        val viewAllCount = AtomicInteger(0)

        composeRule.setContent {
            BookclubTheme {
                Box(Modifier.fillMaxSize()) {
                    BadgeAwardCarouselCard(
                        items = awards,
                        familyProgress = { null },
                        copy = copy,
                        language = ProductLanguage.EnglishUS,
                        onPageShown = shownIDs::add,
                        onDone = { doneCount.incrementAndGet() },
                        onViewAll = { viewAllCount.incrementAndGet() },
                        animateEntrance = false,
                    )
                }
            }
        }

        composeRule.onNodeWithText("Badge 1 of 3").assertExists()
        composeRule.onNodeWithContentDescription("Next badge").performClick()
        composeRule.onNodeWithText("Badge 2 of 3").assertExists()

        composeRule.onNodeWithText("You reached a new reading milestone.")
            .performTouchInput { swipeLeft() }
        composeRule.onNodeWithText("Badge 3 of 3").assertExists()

        composeRule.onNodeWithContentDescription("Previous badge").performClick()
        composeRule.onNodeWithText("Badge 2 of 3").assertExists()

        composeRule.onNodeWithText("View all badges").performClick()
        composeRule.onNodeWithText("Done").performClick()

        composeRule.runOnIdle {
            assertEquals(1, viewAllCount.get())
            assertEquals(1, doneCount.get())
            assertEquals(
                listOf("first_book_added", "library_books_2", "reading_books_2"),
                shownIDs.distinct(),
            )
        }
    }

    private companion object {
        val awards = listOf(
            BadgeDefinition(
                id = "first_book_added",
                family = BadgeFamily.FirstEvents,
                title = "First book added",
                description = "Description",
                threshold = null,
                earnedAt = "2026-09-09T12:00:00Z",
                seenAt = null,
            ),
            BadgeDefinition(
                id = "library_books_2",
                family = BadgeFamily.LibraryMilestones,
                title = "Library 2",
                description = "Description",
                threshold = 2,
                earnedAt = "2026-09-09T12:00:00Z",
                seenAt = null,
            ),
            BadgeDefinition(
                id = "reading_books_2",
                family = BadgeFamily.ReadingMilestones,
                title = "Reading 2",
                description = "Description",
                threshold = 2,
                earnedAt = "2026-09-09T12:00:00Z",
                seenAt = null,
            ),
        )
    }
}
