package com.bookclub.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.account.components.LegalAccessLinks
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun AccountLandingScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration,
) {
    val colors = BookclubThemeValues.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        BookclubHeroArtwork(BookclubLayout.authHeroFraction)

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.s1),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackLg),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("landingTitle", state.language),
                    modifier = Modifier.testTag("auth.landing"),
                    style = BookclubThemeValues.type.displayLarge,
                    color = colors.onSurface,
                )
                Text(
                    copy.text("landingSubtitle", state.language),
                    style = BookclubThemeValues.type.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
                state.form.message?.let {
                    BookclubNotice(it, state.form.messageIsError)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                BookclubButton(
                    label = copy.text("createAccountAction", state.language),
                    onClick = { actions.navigate(AppRoute.CreateAccount) },
                    modifier = Modifier.testTag("auth.create-account.open"),
                )
                BookclubButton(
                    label = copy.text("signInAction", state.language),
                    onClick = { actions.navigate(AppRoute.SignIn) },
                    modifier = Modifier.testTag("auth.sign-in.open"),
                    variant = BookclubButtonVariant.Text,
                )
            }
            LegalAccessLinks(legalAccess, copy.bookclubCopy(state.language), centered = true, showsSupport = true)
        }
    }
}
