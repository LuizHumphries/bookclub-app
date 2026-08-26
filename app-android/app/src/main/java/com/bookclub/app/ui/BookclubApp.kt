package com.bookclub.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.R
import com.bookclub.app.app.AccountField
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.SessionState
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubFooterLink
import com.bookclub.app.ui.components.BookclubInlineLink
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubTabBar
import com.bookclub.app.ui.components.BookclubTabItem
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.LocalTime

data class BookclubActions(
    val navigate: (AppRoute) -> Unit = {},
    val backToLanding: () -> Unit = {},
    val updateName: (String) -> Unit = {},
    val updateEmail: (String) -> Unit = {},
    val updatePassword: (String) -> Unit = {},
    val updateConfirmPassword: (String) -> Unit = {},
    val togglePasswordVisibility: () -> Unit = {},
    val signIn: () -> Unit = {},
    val createAccount: () -> Unit = {},
    val requestPasswordReset: () -> Unit = {},
    val resetPassword: () -> Unit = {},
    val selectTab: (AppTab) -> Unit = {},
    val signOut: () -> Unit = {},
    val setLanguage: (ProductLanguage) -> Unit = {},
    val setAppearance: (BookclubAppearance) -> Unit = {},
    val openDetail: (AppRoute) -> Unit = {},
    val closeDetail: () -> Unit = {},
    val showSheet: (ProductSheet) -> Unit = {},
    val dismissSheet: () -> Unit = {},
    val clearToast: () -> Unit = {},
    val dismissFinishCelebration: () -> Unit = {},
    val loadProduct: (Boolean) -> Unit = {},
    val selectLibraryFilter: (LibraryFilter) -> Unit = {},
    val setLibraryGrid: (Boolean) -> Unit = {},
    val updateBookPage: (String, Int, Boolean) -> Unit = { _, _, _ -> },
    val startOrResumeReading: (String) -> Unit = {},
    val transitionReading: (String, ReadingTransition) -> Unit = { _, _ -> },
    val correctCompletion: (String) -> Unit = {},
    val setBookRating: (String, Double?) -> Unit = { _, _ -> },
    val setBookNotes: (String, List<String>) -> Unit = { _, _ -> },
    val removeBook: (String) -> Unit = {},
    val deleteReading: (String, String) -> Unit = { _, _ -> },
    val startNameEdit: () -> Unit = {},
    val updateDraftName: (String) -> Unit = {},
    val saveName: () -> Unit = {},
    val selectProfileImage: (ByteArray) -> Unit = {},
    val removeProfileImage: () -> Unit = {},
    val sendVerificationEmail: () -> Unit = {},
    val startPasswordChange: () -> Unit = {},
    val sendAccountPasswordReset: () -> Unit = {},
    val startDeleteAccount: () -> Unit = {},
    val updateDeletePassword: (String) -> Unit = {},
    val toggleDeletePasswordVisibility: () -> Unit = {},
    val confirmDeleteAccount: () -> Unit = {},
    val updateSearchTerm: (String) -> Unit = {},
    val submitSearch: () -> Unit = {},
    val loadMoreSearch: () -> Unit = {},
    val addSearchBook: (String) -> Unit = {},
    val openSearchDetail: (String) -> Unit = {},
    val loadClub: (String, Boolean) -> Unit = { _, _ -> },
    val updateCreateClubName: (String) -> Unit = {},
    val updateCreateClubDescription: (String) -> Unit = {},
    val selectCreateClubImage: (ByteArray) -> Unit = {},
    val removeCreateClubImage: () -> Unit = {},
    val selectClubSettingsImage: (String, ByteArray) -> Unit = { _, _ -> },
    val removeClubSettingsImage: (String) -> Unit = {},
    val setCreateClubPolicies: (String, String) -> Unit = { _, _ -> },
    val createClub: () -> Unit = {},
    val updateInvitationToken: (String) -> Unit = {},
    val acceptInvitation: (String?) -> Unit = {},
    val issueInvitation: (String) -> Unit = {},
    val loadInvitations: (String) -> Unit = {},
    val revokeInvitation: (String, String) -> Unit = { _, _ -> },
    val loadSharedClubBook: (String, String) -> Unit = { _, _ -> },
    val createClubReading: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    val withdrawClubReading: (String, String) -> Unit = { _, _ -> },
    val changeMembership: (String, String, MembershipMutation) -> Unit = { _, _, _ -> },
    val removeMembership: (String, String) -> Unit = { _, _ -> },
    val updateClubSettings: (String, String, String?, String?, String?, String?) -> Unit =
        { _, _, _, _, _, _ -> },
    val closeOrReopenClub: (String, Boolean) -> Unit = { _, _ -> },
    val leaveClub: (String) -> Unit = {},
    val deleteClub: (String) -> Unit = {},
    val addClubBook: (String, String) -> Unit = { _, _ -> },
    val updateClubBookSearchTerm: (String) -> Unit = {},
    val submitClubBookSearch: () -> Unit = {},
    val mutateClubBook: (String, String, ClubBookMutation) -> Unit = { _, _, _ -> },
    val deleteClubBook: (String, String) -> Unit = { _, _ -> },
    val previewOwnershipTransfer: (String, String) -> Unit = { _, _ -> },
    val transferOwnership: (String, String) -> Unit = { _, _ -> },
)

@Composable
fun BookclubApp(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val isExternalAuthRoute = state.authRoute is AppRoute.VerifyEmail ||
        state.authRoute is AppRoute.ResetPassword
    when {
        isExternalAuthRoute -> SignedOutFlow(state, copy, actions)
        state.session is SessionState.Restoring -> LaunchScreen()
        state.session is SessionState.Authenticated -> SignedInApp(
            state = state,
            user = state.session.user,
            copy = copy,
            actions = actions,
        )
        else -> SignedOutFlow(state, copy, actions)
    }
}

@Composable
private fun LaunchScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BookclubThemeValues.colors.surface),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
    }
}

@Composable
private fun SignedOutFlow(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    when (state.authRoute) {
        AppRoute.AccountLanding -> LandingScreen(state, copy, actions)
        AppRoute.SignIn -> SignInScreen(state, copy, actions)
        AppRoute.CreateAccount -> CreateAccountScreen(state, copy, actions)
        AppRoute.PasswordResetRequest -> PasswordResetRequestScreen(state, copy, actions)
        AppRoute.EmailVerificationInstructions -> VerificationInstructionsScreen(state, copy, actions)
        is AppRoute.VerifyEmail -> VerificationResultScreen(state, copy, actions)
        is AppRoute.ResetPassword -> ResetPasswordScreen(state, copy, actions)
        else -> LandingScreen(state, copy, actions)
    }
}

@Composable
private fun LandingScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val colors = BookclubThemeValues.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        Image(
            painter = painterResource(R.drawable.reading_room),
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(BookclubLayout.authHeroFraction),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        BookclubLayout.heroFadeStartFraction to Color.Transparent,
                        BookclubLayout.heroFadeMiddleFraction to colors.surface.copy(alpha = 0.9f),
                        BookclubLayout.fullAlpha to colors.surface,
                    )
                )
        )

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
                )
                BookclubButton(
                    label = copy.text("signInAction", state.language),
                    onClick = { actions.navigate(AppRoute.SignIn) },
                    variant = BookclubButtonVariant.Text,
                )
            }
        }
    }
}

@Composable
private fun SignInScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val focus = LocalFocusManager.current
    AuthPageWithBack(onBack = actions.backToLanding, backLabel = copy.text("backToWelcome", state.language)) {
        BookclubAuthHeader(
            copy.text("signInTitle", state.language),
            copy.text("signInSubtitle", state.language),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubField(
                label = copy.text("emailLabel", state.language),
                placeholder = copy.text("emailPlaceholder", state.language),
                value = state.form.email,
                onValueChange = actions.updateEmail,
                errorMessage = state.form.errorFor(AccountField.Email),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            )
            BookclubField(
                label = copy.text("passwordLabel", state.language),
                value = state.form.password,
                onValueChange = actions.updatePassword,
                errorMessage = state.form.errorFor(AccountField.Password),
                secure = true,
                revealed = state.form.passwordIsVisible,
                onToggleVisibility = actions.togglePasswordVisibility,
                revealLabel = copy.text("showPassword", state.language),
                hideLabel = copy.text("hidePassword", state.language),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = {
                    focus.clearFocus()
                    actions.signIn()
                }),
            )
            BookclubInlineLink(copy.text("signInForgotPassword", state.language)) {
                actions.navigate(AppRoute.PasswordResetRequest)
            }
        }
        FormNotice(state.form)
        BookclubButton(
            label = copy.text("signInAction", state.language),
            onClick = {
                focus.clearFocus()
                actions.signIn()
            },
            enabled = !state.form.isSubmitting,
            isLoading = state.form.isSubmitting,
        )
        BookclubFooterLink(
            prompt = copy.text("newToBookclub", state.language),
            action = copy.text("createAccountLink", state.language),
            onClick = { actions.navigate(AppRoute.CreateAccount) },
        )
    }
}

@Composable
private fun CreateAccountScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val focus = LocalFocusManager.current
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.AccountLanding) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("createTitle", state.language),
            copy.text("createSubtitle", state.language),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubField(
                label = copy.text("nameLabel", state.language),
                placeholder = copy.text("namePlaceholder", state.language),
                value = state.form.name,
                onValueChange = actions.updateName,
                errorMessage = state.form.errorFor(AccountField.Name),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            BookclubField(
                label = copy.text("emailLabel", state.language),
                placeholder = copy.text("emailPlaceholder", state.language),
                value = state.form.email,
                onValueChange = actions.updateEmail,
                errorMessage = state.form.errorFor(AccountField.Email),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                ),
            )
            BookclubField(
                label = copy.text("passwordLabel", state.language),
                placeholder = copy.text("passwordMinimumPlaceholder", state.language),
                value = state.form.password,
                onValueChange = actions.updatePassword,
                errorMessage = state.form.errorFor(AccountField.Password),
                secure = true,
                revealed = state.form.passwordIsVisible,
                onToggleVisibility = actions.togglePasswordVisibility,
                revealLabel = copy.text("showPassword", state.language),
                hideLabel = copy.text("hidePassword", state.language),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Next,
                ),
            )
            BookclubField(
                label = copy.text("confirmPasswordLabel", state.language),
                placeholder = copy.text("confirmPasswordPlaceholder", state.language),
                value = state.form.confirmPassword,
                onValueChange = actions.updateConfirmPassword,
                errorMessage = state.form.errorFor(AccountField.ConfirmPassword),
                secure = true,
                revealed = state.form.passwordIsVisible,
                onToggleVisibility = actions.togglePasswordVisibility,
                revealLabel = copy.text("showPassword", state.language),
                hideLabel = copy.text("hidePassword", state.language),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(onGo = {
                    focus.clearFocus()
                    actions.createAccount()
                }),
            )
        }
        FormNotice(state.form)
        BookclubButton(
            label = copy.text("createAccountAction", state.language),
            onClick = {
                focus.clearFocus()
                actions.createAccount()
            },
            enabled = !state.form.isSubmitting,
            isLoading = state.form.isSubmitting,
        )
        Text(
            copy.text("createTerms", state.language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubFooterLink(
            prompt = copy.text("alreadyHaveAccount", state.language),
            action = copy.text("signInInstead", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
        )
    }
}

@Composable
private fun PasswordResetRequestScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val focus = LocalFocusManager.current
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.SignIn) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("resetTitle", state.language),
            copy.text("resetSubtitle", state.language),
        )
        BookclubField(
            label = copy.text("emailLabel", state.language),
            placeholder = copy.text("emailPlaceholder", state.language),
            value = state.form.email,
            onValueChange = actions.updateEmail,
            errorMessage = state.form.errorFor(AccountField.Email),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = {
                focus.clearFocus()
                actions.requestPasswordReset()
            }),
        )
        FormNotice(state.form)
        BookclubButton(
            label = copy.text("sendResetLink", state.language),
            onClick = actions.requestPasswordReset,
            isLoading = state.form.isSubmitting,
        )
        Text(
            copy.text("resetSecurityNote", state.language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun VerificationInstructionsScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.SignIn) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("verificationTitle", state.language),
            copy.text("verificationSubtitle", state.language),
        )
        if (state.form.email.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(BookclubRadius.pill),
                color = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
            ) {
                Text(
                    state.form.email,
                    modifier = Modifier.padding(
                        horizontal = BookclubSpace.cardPadding,
                        vertical = BookclubSpace.stackSm,
                    ),
                    style = BookclubThemeValues.type.labelBold,
                )
            }
        }
        Text(
            copy.text("verificationNote", state.language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            copy.text("returnToSignIn", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
        )
    }
}

@Composable
private fun VerificationResultScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BookclubPage {
        BookclubAuthHeader(
            copy.text("verificationConfirmedTitle", state.language),
            copy.text("verificationConfirmedBody", state.language),
        )
        if (state.form.isSubmitting) {
            CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
        }
        FormNotice(state.form)
        BookclubButton(
            copy.text("returnToSignIn", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
        )
    }
}

@Composable
private fun ResetPasswordScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val focus = LocalFocusManager.current
    BookclubPage {
        BookclubAuthHeader(
            copy.text("resetPasswordTitle", state.language),
            copy.text("resetPasswordSubtitle", state.language),
        )
        BookclubField(
            label = copy.text("passwordLabel", state.language),
            placeholder = copy.text("passwordMinimumPlaceholder", state.language),
            value = state.form.password,
            onValueChange = actions.updatePassword,
            errorMessage = state.form.errorFor(AccountField.Password),
            secure = true,
            revealed = state.form.passwordIsVisible,
            onToggleVisibility = actions.togglePasswordVisibility,
            revealLabel = copy.text("showPassword", state.language),
            hideLabel = copy.text("hidePassword", state.language),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next,
            ),
        )
        BookclubField(
            label = copy.text("confirmPasswordLabel", state.language),
            placeholder = copy.text("confirmPasswordPlaceholder", state.language),
            value = state.form.confirmPassword,
            onValueChange = actions.updateConfirmPassword,
            errorMessage = state.form.errorFor(AccountField.ConfirmPassword),
            secure = true,
            revealed = state.form.passwordIsVisible,
            onToggleVisibility = actions.togglePasswordVisibility,
            revealLabel = copy.text("showPassword", state.language),
            hideLabel = copy.text("hidePassword", state.language),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = {
                focus.clearFocus()
                actions.resetPassword()
            }),
        )
        FormNotice(state.form)
        BookclubButton(
            copy.text("resetTitle", state.language),
            onClick = actions.resetPassword,
            isLoading = state.form.isSubmitting,
        )
        if (state.form.message != null && !state.form.messageIsError) {
            BookclubButton(
                copy.text("returnToSignIn", state.language),
                onClick = { actions.navigate(AppRoute.SignIn) },
                variant = BookclubButtonVariant.Text,
            )
        }
    }
}

@Composable
private fun AuthPageWithBack(
    onBack: () -> Unit,
    backLabel: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    BookclubPage {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = backLabel,
                tint = BookclubThemeValues.colors.primary,
            )
        }
        content()
    }
}

@Composable
private fun FormNotice(form: AuthFormState) {
    if (form.message != null && form.invalidField == null) {
        BookclubNotice(form.message, form.messageIsError)
    }
}

private fun AuthFormState.errorFor(field: AccountField): String? =
    message.takeIf { invalidField == field }

@Composable
private fun AuthenticatedShell(
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val tabs = listOf(
        BookclubTabItem(AppTab.Home, copy.text("tabHome", language), Icons.Outlined.Home, Icons.Filled.Home),
        BookclubTabItem(AppTab.Library, copy.text("tabLibrary", language), Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
        BookclubTabItem(AppTab.Clubs, copy.text("tabClubs", language), Icons.Outlined.Groups, Icons.Filled.Groups),
        BookclubTabItem(AppTab.Search, copy.text("tabSearch", language), Icons.Outlined.Search, Icons.Filled.Search),
        BookclubTabItem(AppTab.Account, copy.text("tabAccount", language), Icons.Outlined.AccountCircle, Icons.Filled.AccountCircle),
    )

    Scaffold(
        containerColor = BookclubThemeValues.colors.surface,
        bottomBar = {
            BookclubTabBar(tabs, state.selectedTab, actions.selectTab)
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            if (state.detailRoute != null) {
                DetailDestination(state.detailRoute, language, copy)
            } else {
                when (state.selectedTab) {
                    AppTab.Home -> HomeTab(user, language, copy)
                    AppTab.Library -> LibraryTab(language, copy)
                    AppTab.Clubs -> ClubsTab(language, copy)
                    AppTab.Search -> SearchTab(language, copy)
                    AppTab.Account -> AccountTab(
                        user = user,
                        form = state.form,
                        language = language,
                        appearance = state.appearance,
                        copy = copy,
                        actions = actions,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTab(user: AuthUser, language: ProductLanguage, copy: ProductCopy) {
    val hour = LocalTime.now().hour
    val greetingVariant = when (hour) {
        in 5..11 -> 1
        in 12..17 -> 2
        else -> 3
    }
    BookclubPage {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
            Text(
                copy.text("homeGreeting", language, variant = greetingVariant),
                style = BookclubThemeValues.type.headlineLarge,
                color = BookclubThemeValues.colors.onSurface,
            )
            if (user.displayName.isNotBlank()) {
                Text(
                    user.displayName,
                    style = BookclubThemeValues.type.bodyLarge,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        BookclubEmptyState(
            title = copy.text("homeNoReadingTitle", language),
            body = copy.text("homeNoReadingBody", language),
            icon = Icons.AutoMirrored.Outlined.MenuBook,
            action = copy.text("addFirstBook", language),
        )
    }
}

@Composable
private fun LibraryTab(language: ProductLanguage, copy: ProductCopy) {
    BookclubPage {
        PageTitle(copy.text("libraryTitle", language))
        BookclubEmptyState(
            title = copy.text("libraryEmptyTitle", language),
            body = copy.text("libraryEmptyBody", language),
            icon = Icons.AutoMirrored.Outlined.MenuBook,
        )
    }
}

@Composable
private fun ClubsTab(language: ProductLanguage, copy: ProductCopy) {
    BookclubPage {
        PageTitle(copy.text("clubsTitle", language))
        BookclubEmptyState(
            title = copy.text("noClubsTitle", language),
            body = copy.text("noClubsBody", language),
            icon = Icons.Outlined.Groups,
            action = copy.text("clubsCreateAction", language),
        )
    }
}

@Composable
private fun SearchTab(language: ProductLanguage, copy: ProductCopy) {
    BookclubPage {
        PageTitle(copy.text("searchTitle", language))
        BookclubField(
            label = copy.text("searchTitle", language),
            placeholder = copy.text("searchPlaceholder", language),
            value = "",
            onValueChange = {},
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        )
        BookclubEmptyState(
            title = copy.text("searchIdleTitle", language),
            body = copy.text("searchIdleBody", language),
            icon = Icons.Outlined.Search,
        )
    }
}

@Composable
private fun AccountTab(
    user: AuthUser,
    form: AuthFormState,
    language: ProductLanguage,
    appearance: BookclubAppearance,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val stackIdentity = LocalDensity.current.fontScale >= BookclubLayout.accessibilityStackFontScale
    BookclubPage {
        PageTitle(copy.text("accountTitle", language))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BookclubRadius.card),
            color = BookclubThemeValues.colors.surfaceContainerLowest,
        ) {
            if (stackIdentity) {
                Column(
                    modifier = Modifier.padding(BookclubSpace.cardPadding),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    AccountAvatar()
                    AccountIdentity(user)
                }
            } else {
                Row(
                    modifier = Modifier.padding(BookclubSpace.cardPadding),
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccountAvatar()
                    AccountIdentity(user)
                }
            }
        }
        FormNotice(form)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BookclubRadius.card),
            color = BookclubThemeValues.colors.surfaceContainerLowest,
        ) {
            Column(
                modifier = Modifier.padding(BookclubSpace.cardPadding),
                verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                Text(
                    copy.text("accountSectionPreferences", language),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    copy.text("languageLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    ProductLanguage.entries.forEach { option ->
                        BookclubChip(
                            label = option.displayName,
                            selected = option == language,
                            onClick = { actions.setLanguage(option) },
                        )
                    }
                }
                Text(
                    copy.text("themeLabel", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurface,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    BookclubChip(
                        label = copy.text("themeLight", language),
                        selected = appearance == BookclubAppearance.Light,
                        onClick = { actions.setAppearance(BookclubAppearance.Light) },
                    )
                    BookclubChip(
                        label = copy.text("themeDark", language),
                        selected = appearance == BookclubAppearance.Dark,
                        onClick = { actions.setAppearance(BookclubAppearance.Dark) },
                    )
                }
            }
        }
        BookclubButton(
            label = copy.text("signOutAction", language),
            onClick = actions.signOut,
            variant = BookclubButtonVariant.Ghost,
            isLoading = form.isSubmitting,
        )
    }
}

@Composable
private fun AccountAvatar() {
    Box(
        modifier = Modifier
            .size(BookclubSpace.floatingAction)
            .background(BookclubThemeValues.colors.primaryFixed, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.AccountCircle,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.floatingAction),
            tint = BookclubThemeValues.colors.onPrimaryFixedVariant,
        )
    }
}

@Composable
private fun AccountIdentity(user: AuthUser) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        if (user.displayName.isNotBlank()) {
            Text(
                user.displayName,
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
        }
        if (!user.email.isNullOrBlank()) {
            Text(
                user.email,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailDestination(route: AppRoute, language: ProductLanguage, copy: ProductCopy) {
    val title = when (route) {
        is AppRoute.PersonalBook -> copy.text("bookReadingPersonal", language)
        AppRoute.CreateClub -> copy.text("clubCreateTitle", language)
        is AppRoute.Club -> copy.text("clubsTitle", language)
        is AppRoute.ClubBook -> copy.text("clubBooksTitle", language)
        is AppRoute.ClubInvitations -> copy.text("clubInvitationsTitle", language)
        is AppRoute.ClubOwnershipTransfer -> copy.text("transferOwnershipTitle", language)
        is AppRoute.EnterClub -> copy.text("clubEnterTitle", language)
        else -> copy.text("tabHome", language)
    }
    BookclubPage {
        PageTitle(title)
    }
}

@Composable
private fun PageTitle(title: String) {
    Text(
        title,
        style = BookclubThemeValues.type.headlineLarge,
        color = BookclubThemeValues.colors.onSurface,
    )
}
