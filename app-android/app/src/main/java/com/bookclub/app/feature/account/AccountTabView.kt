package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.account.components.AccountPerksGroup
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
fun AccountTabView(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
    canOpenRetrospectiva: Boolean,
    canImportLibrary: Boolean,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val language = state.language
    val account = state.product.account

    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Literary) {
        IdentityHeader(user, copy, language)

        if (account.sessionIsMemoryOnly) {
            BookclubNotice(copy.text("sessionNotPersisted", language), isError = true)
        }
        account.message?.let { BookclubNotice(it, account.messageIsError) }

        ProfileGroup(user, account, copy, language, actions)

        AccountPerksGroup(
            canOpenRetrospectiva = canOpenRetrospectiva,
            canImportLibrary = canImportLibrary,
            copy = copy.bookclubCopy(language),
            onOpenRetrospectiva = { actions.openDetail(com.bookclub.app.app.AppRoute.Retrospectiva) },
            onOpenLibraryImport = { actions.openDetail(com.bookclub.app.app.AppRoute.LibraryImport) },
        )

        SecurityGroup(copy, language, actions, isEmailVerified = user.emailVerified == true)

        NotificationsGroup(state, copy, actions)

        ProtectionsGroup(state, copy)

        PreferencesGroup(state, copy, actions)

        LegalGroup(legalAccess, copy, language)

        AccountDataExportGroup(user, account, copy, language, actions)

        BookclubSettingsGroup(copy.text("accountSectionDanger", language)) {
            BookclubSettingsRow(
                title = copy.text("signOutAction", language),
                actionTone = true,
                enabled = !state.form.isSubmitting,
                onClick = actions.signOut,
                trailing = if (state.form.isSubmitting) ({
                    CircularProgressIndicator(
                        Modifier.size(BookclubIconSize.large),
                        strokeWidth = BookclubRadius.ghostBorder,
                        color = BookclubThemeValues.colors.primary,
                    )
                }) else null,
                modifier = Modifier.testTag("account.sign-out"),
            )
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("deleteAccountAction", language),
                note = copy.text("deleteAccountBody", language),
                destructive = true,
                onClick = actions.startDeleteAccount,
                modifier = Modifier.testTag("account.delete.open"),
            )
        }
    }
    LaunchedEffect(user.id) { actions.loadAccountExportStatus() }
}
