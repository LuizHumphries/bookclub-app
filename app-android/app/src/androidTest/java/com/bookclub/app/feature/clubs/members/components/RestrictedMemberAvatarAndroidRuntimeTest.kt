package com.bookclub.app.feature.clubs.members.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.models.APIClubUser
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RestrictedMemberAvatarAndroidRuntimeTest {
    @get:Rule val rule = createComposeRule()
    private val copy = ProductCopy.load(InstrumentationRegistry.getInstrumentation().targetContext).bookclubCopy(ProductLanguage.EnglishUS)

    @Test fun restrictedMemberAvatarDoesNotRevealIdentityThroughColor() {
        rule.setContent {
            BookclubTheme(darkTheme = false) {
                Column {
                    member("restricted-a", restricted = true, tag = "restricted-a")
                    member("restricted-b", restricted = true, tag = "restricted-b")
                    member("restricted-a", restricted = false, tag = "visible-a")
                    member("restricted-b", restricted = false, tag = "visible-b")
                }
            }
        }

        assertEquals("Restricted identities must have the same avatar color", avatarColor("restricted-a"), avatarColor("restricted-b"))
        assertNotEquals("Visible identities retain their normal colors", avatarColor("visible-a"), avatarColor("visible-b"))
    }

    @Composable
    private fun member(id: String, restricted: Boolean, tag: String) {
        val membership = APIClubMembership(
            id = id, role = "member", state = "active", createdAt = "", updatedAt = "",
            user = APIClubUser(id = id, name = "Member", avatarPreset = null, isRestricted = restricted),
        )
        Box(Modifier.testTag(tag)) {
            ClubMemberRow(membership, copy, isManageable = false, canReport = false, onSelect = {})
        }
    }

    private fun avatarColor(tag: String): androidx.compose.ui.graphics.Color {
        val image = rule.onNodeWithTag(tag).captureToImage().toPixelMap()
        val x = with(rule.density) { (BookclubSpace.cardPaddingLg + BookclubSpace.tapTarget / 4).roundToPx() }
        return image[x, image.height / 2]
    }
}
