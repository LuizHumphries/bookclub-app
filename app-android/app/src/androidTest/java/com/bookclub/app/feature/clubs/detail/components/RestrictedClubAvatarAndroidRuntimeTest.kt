package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.models.APIClub
import com.bookclub.app.feature.clubs.models.ClubState
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.feature.home.components.ClubPaceCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestrictedClubAvatarAndroidRuntimeTest {
    @get:Rule val rule = createComposeRule()
    private val copy = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext).bookclubCopy(ProductLanguage.EnglishUS)

    @Test fun detailHeaderDoesNotRevealRestrictedClubThroughColor() {
        rule.setContent {
            BookclubTheme(darkTheme = false) {
                Column {
                    header("restricted-a", true, "restricted-a")
                    header("restricted-b", true, "restricted-b")
                    header("restricted-a", false, "visible-a")
                    header("restricted-b", false, "visible-b")
                }
            }
        }
        val x = with(rule.density) { (BookclubSpace.clubMarkLarge / 4).roundToPx() }
        val y = with(rule.density) { (BookclubSpace.clubMarkLarge / 2).roundToPx() }
        assertEquals("Restricted Club colors must match", color("restricted-a", x, y), color("restricted-b", x, y))
        assertNotEquals("Visible Club colors remain distinct", color("visible-a", x, y), color("visible-b", x, y))
    }

    @Test fun homeCardDoesNotRevealRestrictedClubThroughColor() {
        rule.setContent {
            BookclubTheme(darkTheme = false) {
                Column {
                    card("restricted-a", true, "restricted-a")
                    card("restricted-b", true, "restricted-b")
                    card("restricted-a", false, "visible-a")
                    card("restricted-b", false, "visible-b")
                }
            }
        }
        val x = with(rule.density) { (BookclubSpace.cardPaddingLg + BookclubSpace.s6 / 4).roundToPx() }
        val y = with(rule.density) { (BookclubSpace.cardPaddingLg + BookclubSpace.s6 / 2).roundToPx() }
        assertEquals("Restricted Club colors must match", color("restricted-a", x, y), color("restricted-b", x, y))
        assertNotEquals("Visible Club colors remain distinct", color("visible-a", x, y), color("visible-b", x, y))
    }

    @Composable private fun header(id: String, restricted: Boolean, tag: String) {
        val club = APIClub(id = id, name = "Book Club", description = null, avatarPreset = null,
            state = ClubState.Open, isRestricted = restricted)
        Box(Modifier.testTag(tag)) { ClubIdentityHeader(club, copy, memberCount = 1) }
    }

    @Composable private fun card(id: String, restricted: Boolean, tag: String) {
        val club = ClubSummary(id = id, name = "Book Club", memberCount = 1, isOwner = false,
            reading = null, isRestricted = restricted)
        Box(Modifier.testTag(tag)) { ClubPaceCard(club, copy, onOpen = {}, onRequestReopen = {}) }
    }

    private fun color(tag: String, x: Int, y: Int): Color = rule.onNodeWithTag(tag).captureToImage().toPixelMap()[x, y]
}
