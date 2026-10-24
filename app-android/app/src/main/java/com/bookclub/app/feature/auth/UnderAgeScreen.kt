package com.bookclub.app.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

/** Calm dead end for sign-ups under the minimum age; the only way forward is back to the start. */
@Composable
internal fun UnderAgeScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BookclubPage(
        modifier = Modifier.testTag("auth.under-age"),
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
        decoration = BookclubPageDecoration.AuthPattern,
        topPadding = BookclubSpace.s2,
    ) {
        BookclubAuthHeader(
            copy.text("ageUnderTitle", state.language),
            copy.text("ageUnderBody", state.language),
        )
        BookclubButton(
            label = copy.text("ageUnderAction", state.language),
            onClick = actions.backToLanding,
            modifier = Modifier.testTag("auth.under-age.back"),
        )
    }
}
