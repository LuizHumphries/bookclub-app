package com.bookclub.app

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.ui.BookclubActions
import com.bookclub.app.ui.BookclubApp
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubTheme

@PreviewTest
@Preview(name = "auth-landing-en-light", widthDp = 390, heightDp = 844, locale = "en-rUS")
@Composable
fun AuthLandingEnglishLightPreview() {
    PreviewApp(BookclubUiState(session = SessionState.SignedOut))
}

@PreviewTest
@Preview(
    name = "auth-sign-in-pt-dark",
    widthDp = 390,
    heightDp = 844,
    locale = "pt-rBR",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun AuthSignInPortugueseDarkPreview() {
    PreviewApp(
        BookclubUiState(
            session = SessionState.SignedOut,
            language = ProductLanguage.PortugueseBR,
            authRoute = AppRoute.SignIn,
            appearance = BookclubAppearance.Dark,
        )
    )
}

@PreviewTest
@Preview(name = "library-empty-en-light", widthDp = 390, heightDp = 844, locale = "en-rUS")
@Composable
fun LibraryEnglishLightPreview() {
    PreviewApp(
        BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(name = "Avery", email = "avery@example.com")
            ),
            selectedTab = AppTab.Library,
        )
    )
}

@PreviewTest
@Preview(
    name = "account-pt-dark-large-text",
    widthDp = 390,
    heightDp = 844,
    locale = "pt-rBR",
    fontScale = 2f,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
fun AccountPortugueseDarkLargeTextPreview() {
    PreviewApp(
        BookclubUiState(
            session = SessionState.Authenticated(
                AuthUser(name = "Marina", email = "marina@example.com", emailVerified = true)
            ),
            language = ProductLanguage.PortugueseBR,
            selectedTab = AppTab.Account,
            appearance = BookclubAppearance.Dark,
        )
    )
}

@PreviewTest
@Preview(name = "component-contracts-en-light", widthDp = 390, heightDp = 844)
@Composable
fun ComponentContractsEnglishLightPreview() {
    val copy = ProductCopy.load(LocalContext.current)
    BookclubTheme {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubButton(copy.text("createAccountAction", ProductLanguage.EnglishUS), {})
            BookclubButton(
                copy.text("signInAction", ProductLanguage.EnglishUS),
                {},
                variant = BookclubButtonVariant.Ghost,
            )
            BookclubField(
                label = copy.text("emailLabel", ProductLanguage.EnglishUS),
                placeholder = copy.text("emailPlaceholder", ProductLanguage.EnglishUS),
                value = "reader@example.com",
                onValueChange = {},
            )
            BookclubNotice(copy.text("resetRequested", ProductLanguage.EnglishUS), false)
            BookclubChip("English", selected = true, onClick = {})
            BookclubEmptyState(
                title = copy.text("libraryEmptyTitle", ProductLanguage.EnglishUS),
                body = copy.text("libraryEmptyBody", ProductLanguage.EnglishUS),
                icon = Icons.AutoMirrored.Outlined.MenuBook,
            )
        }
    }
}

@Composable
private fun PreviewApp(state: BookclubUiState) {
    val copy = ProductCopy.load(LocalContext.current)
    BookclubTheme(darkTheme = state.appearance == BookclubAppearance.Dark) {
        BookclubApp(state, copy, BookclubActions())
    }
}
