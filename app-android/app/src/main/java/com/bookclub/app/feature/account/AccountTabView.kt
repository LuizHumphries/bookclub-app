package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.account.components.*
import com.bookclub.app.feature.badges.state.BadgesStore
import com.bookclub.app.feature.push.state.PushSettingsModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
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
import kotlinx.coroutines.launch

@Composable
internal fun AccountTabView(
    user: AuthUser?,
    sessionIsMemoryOnly: Boolean = false,
    onSignOut: suspend () -> Unit = {},
    model: AccountTabViewModel,
    pushSettingsModel: PushSettingsModel? = null,
    badges: BadgesStore? = null,
    onOpenBadges: () -> Unit = {},
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
    canOpenRetrospectiva: Boolean = false,
    canImportLibrary: Boolean = false,
    onOpenRetrospectiva: () -> Unit = {},
    onOpenLibraryImport: () -> Unit = {},
) {
    val settings = LocalAppSettings.current
    val copy = LocalProductCopy.current.bookclubCopy(settings.language)
    val scope = LocalBookclubTaskScope.current
    BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.Literary) {
        IdentityHeader(user, copy)
        if (sessionIsMemoryOnly) BookclubNotice(copy.text("sessionNotPersisted"), isError = true)
        model.errorMessage?.let { BookclubNotice(it, isError = true) }
        ProfileGroup(user, copy, model, badges, onOpenBadges)
        AccountPerksGroup(canOpenRetrospectiva, canImportLibrary, copy, onOpenRetrospectiva, onOpenLibraryImport)
        SecurityGroup(copy, model, user?.emailVerified == true)
        pushSettingsModel?.let { push ->
            NotificationsGroup(copy, push)
            push.engagementSettings?.let { ProtectionsGroup(copy, it) }
        }
        PreferencesGroup(copy)
        LegalGroup(copy, legalAccess)
        AccountDataExportGroup(copy, user?.email, user?.emailVerified == true,
            model.accountExportRequest, model.isLoadingAccountExport, model.isRequestingAccountExport,
            model.needsAccountExportStatusRefresh, model.accountExportErrorMessage,
            onRequest = { model.requestAccountExport(it, settings.language) },
            onRefreshStatus = { scope.launch { model.loadAccountExportStatus(settings.language) } })
        BookclubSettingsGroup(copy.text("accountSectionDanger")) {
            BookclubSettingsRow(title = copy.text("signOutAction"), actionTone = true,
                enabled = !model.isSigningOut,
                onClick = { if (!model.isSigningOut) scope.launch { onSignOut() } },
                trailing = if (model.isSigningOut) ({ CircularProgressIndicator(
                    Modifier.size(BookclubIconSize.large), strokeWidth = BookclubRadius.ghostBorder,
                    color = BookclubThemeValues.colors.primary) }) else null,
                modifier = Modifier.testTag("account.sign-out"))
            BookclubDivider()
            BookclubSettingsRow(title = copy.text("deleteAccountAction"), note = copy.text("deleteAccountBody"),
                destructive = true, onClick = model::startDelete, modifier = Modifier.testTag("account.delete.open"))
        }
    }
    if (model.isConfirmingDelete) AccountSheet(onDismiss = model::cancelDelete, modifier = Modifier.testTag("account.delete.sheet")) { DeleteAccountSheet(model) }
    if (model.isChangingPassword) AccountSheet(onDismiss = model::cancelPasswordChange, modifier = Modifier.testTag("account.change-password.sheet")) {
        ChangePasswordSheet(user?.email.orEmpty(), model)
    }
    LaunchedEffect(user?.id) {
        model.loadAccountExportStatus(settings.language)
        if (user != null) badges?.loadIfNeeded()
    }
}
