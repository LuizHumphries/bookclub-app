package com.bookclub.app.ui
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.R
import com.bookclub.app.app.AccountField
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.app.AuthLinkResultState
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ClubSettingsDraft
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionState
import com.bookclub.app.app.authLinkNeedsRecovery
import com.bookclub.app.app.authLinkBackRoute
import com.bookclub.app.app.authLinkRecoveryRoute
import com.bookclub.app.app.authLinkRetryIsAvailable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.core.product.ProgressHistory
import com.bookclub.app.core.settings.ProgressHistorySort
import com.bookclub.app.core.product.ClubBookMutation
import com.bookclub.app.core.product.BookNoteDeletion
import com.bookclub.app.core.product.ReactionKind
import com.bookclub.app.core.product.PageReactionAudienceUpdateRequest
import com.bookclub.app.core.product.PageReactionCreateRequest
import com.bookclub.app.core.product.PageReactionHideRequest
import com.bookclub.app.core.product.PageReactionMediaRequest
import com.bookclub.app.core.product.PageReactionMutationRequest
import com.bookclub.app.core.product.UserBookAnnotationAudience
import com.bookclub.app.core.product.LibraryFilter
import com.bookclub.app.core.product.MembershipMutation
import com.bookclub.app.core.product.PastReadImportDraft
import com.bookclub.app.core.product.ReadingTransition
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubFooterLink
import com.bookclub.app.ui.components.BookclubInlineLink
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.account.LegalAccessLinks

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
    val retryEmailVerification: () -> Unit = {},
    val selectTab: (AppTab) -> Unit = {},
    val signOut: () -> Unit = {},
    val setLanguage: (ProductLanguage) -> Unit = {},
    val setAppearance: (BookclubAppearance) -> Unit = {},
    val loadProgressHistory: suspend (String, ProgressHistorySort, Int) -> ProgressHistory = { _, _, _ -> ProgressHistory() },
    val setAppIcon: (BookclubAppIcon) -> Unit = {},
    val openDetail: (AppRoute) -> Unit = {},
    val closeDetail: () -> Unit = {},
    val showSheet: (ProductSheet) -> Unit = {},
    val dismissSheet: () -> Unit = {},
    val dismissSheetKeepingSettingsDraft: () -> Unit = {},
    val setNoteEditorDraftDirty: (Boolean) -> Unit = {},
    val dismissInvitationSheet: (Long) -> Unit = {},
    val clearToast: () -> Unit = {},
    val clearAcceptedClubFeedback: () -> Unit = {},
    val dismissFinishCelebration: () -> Unit = {},
    val loadProduct: (Boolean) -> Unit = {},
    val reconcileExpiredMutation: () -> Unit = {},
    val dismissMutationReconciliation: () -> Unit = {},
    val loadBadges: (Boolean) -> Unit = {},
    val badgeAwardDidAppear: (String) -> Unit = {},
    val dismissBadgeAward: () -> Unit = {},
    val dismissBadgeAwardBatch: (List<String>) -> Unit = {},
    val advanceBadgeAward: () -> Unit = {},
    val selectBadge: (String) -> Unit = {},
    val closeBadgesDetail: () -> Unit = {},
    val selectLibraryFilter: (LibraryFilter) -> Unit = {},
    val setLibraryGrid: (Boolean) -> Unit = {},
    val updateBookPage: (String, Int, Boolean, PartialDate?) -> Unit = { _, _, _, _ -> },
    val startOrResumeReading: (String) -> Unit = {},
    val transitionReading: (String, ReadingTransition) -> Unit = { _, _ -> },
    val correctCompletion: (String) -> Unit = {},
    val setBookRating: (String, Double?) -> Unit = { _, _ -> },
    val loadUserBookAnnotations: (String, Boolean) -> Unit = { _, _ -> },
    val setBookNotes: (String, List<String>) -> Unit = { _, _ -> },
    val setBookNotesAudience: (String, List<String>, UserBookAnnotationAudience, Boolean) -> Unit = { _, _, _, _ -> },
    val addBookReview: (String, String, UserBookAnnotationAudience, Boolean) -> Unit = { _, _, _, _ -> },
    val updateBookReviewText: (String, String, String) -> Unit = { _, _, _ -> },
    val setBookNoteSharedWithCommunity: (String, String, Boolean) -> Unit = { _, _, _ -> },
    val loadCommunityNotes: (String, String?) -> Unit = { _, _ -> },
    val loadCommunityNotesPage: (String, Int, String?) -> Unit = { _, _, _ -> },
    val resetCommunityNotesSheet: (String, String?) -> Unit = { _, _ -> },
    val updateBookNoteAudience: (String, String, UserBookAnnotationAudience) -> Unit = { _, _, _ -> },
    val updateBookNoteAudienceAndSharing: (String, String, UserBookAnnotationAudience?, Boolean?) -> Unit = { _, _, _, _ -> },
    val loadAnnotationAudienceOptions: (String, Boolean) -> Unit = { _, _ -> },
    val clearBookOperationError: (String) -> Unit = {},
    val deleteBookNote: (String, BookNoteDeletion) -> Unit = { _, _ -> },
    val saveBookReaction: (String, ReactionKind, Int?, String?, String?, UserBookAnnotationAudience) -> Unit =
        { _, _, _, _, _, _ -> },
    val deleteBookReaction: (String, String) -> Unit = { _, _ -> },
    val hideBookReactionFromClub: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    val loadUserBookReactions: (String, Boolean) -> Unit = { _, _ -> },
    val loadClubBookReactions: (String, String, Boolean) -> Unit = { _, _, _ -> },
    val savePageReaction: (PageReactionCreateRequest) -> Unit = {},
    val deletePageReaction: (PageReactionMutationRequest) -> Unit = {},
    val updatePageReactionAudience: (PageReactionAudienceUpdateRequest) -> Unit = {},
    val hidePageReactionFromClub: (PageReactionHideRequest) -> Unit = {},
    val loadPageReactionMedia: suspend (PageReactionMediaRequest) -> ByteArray? = { null },
    val removeBook: (String) -> Unit = {},
    val addClubBookToLibrary: (String, String) -> Unit = { _, _ -> },
    val deleteReading: (String, String) -> Unit = { _, _ -> },
    val confirmImportedReadingRecord: (String) -> Unit = {},
    val startNameEdit: () -> Unit = {},
    val updateDraftName: (String) -> Unit = {},
    val saveName: () -> Unit = {},
    val selectProfileImage: (ByteArray) -> Unit = {},
    val removeProfileImage: () -> Unit = {},
    val sendVerificationEmail: () -> Unit = {},
    val resendEmailVerification: () -> Unit = {},
    val startPasswordChange: () -> Unit = {},
    val sendAccountPasswordReset: () -> Unit = {},
    val startDeleteAccount: () -> Unit = {},
    val updateDeletePassword: (String) -> Unit = {},
    val toggleDeletePasswordVisibility: () -> Unit = {},
    val confirmDeleteAccount: () -> Unit = {},
    val enableNotifications: (Boolean) -> Unit = {},
    val disableNotifications: () -> Unit = {},
    val setStreakReminder: (Boolean) -> Unit = {},
    val setNewClubBookNotifications: (Boolean) -> Unit = {},
    val setMilestoneNotifications: (Boolean) -> Unit = {},
    val showStreakMonth: (Int) -> Unit = {},
    val retryStreak: () -> Unit = {},
    val logStreakDay: (String, Int, com.bookclub.app.core.product.PartialDate?, (Result<com.bookclub.app.core.product.ActivityDayReason?>) -> Unit) -> Unit = { _, _, _, _ -> },
    val setStreakReminderHour: (Int) -> Unit = {},
    val acknowledgeChangelog: () -> Unit = {},
    val updateSearchTerm: (String) -> Unit = {},
    val submitSearch: () -> Unit = {},
    val loadMoreSearch: () -> Unit = {},
    val addSearchBook: (String) -> Unit = {},
    val openSearchDetail: (String) -> Unit = {},
    val openAuthorBooks: (String) -> Unit = {},
    val loadMoreAuthorBooks: () -> Unit = {},
    val loadClub: (String, Boolean) -> Unit = { _, _ -> },
    val updateCreateClubName: (String) -> Unit = {},
    val updateCreateClubDescription: (String) -> Unit = {},
    val selectCreateClubImage: (ByteArray) -> Unit = {},
    val removeCreateClubImage: () -> Unit = {},
    val selectClubSettingsImage: (String, ByteArray) -> Unit = { _, _ -> },
    val removeClubSettingsImage: (String) -> Unit = {},
    val updateClubSettingsDraft: (ClubSettingsDraft) -> Unit = {},
    val setCreateClubAllowsReadingImport: (Boolean) -> Unit = {},
    val setCreateClubReadingRules: (String, Int, String) -> Unit = { _, _, _ -> },
    val createClub: () -> Unit = {},
    val updateInvitationToken: (String) -> Unit = {},
    val acceptInvitation: (String?) -> Unit = {},
    val issueInvitation: (String) -> Unit = {},
    val loadInvitations: (String) -> Unit = {},
    val revokeInvitation: (String, String) -> Unit = { _, _ -> },
    val loadSharedClubBook: (String, String) -> Unit = { _, _ -> },
    val loadSharedReadingRounds: (String) -> Unit = {},
    val createSharedReadingRound: (String, String, String?, Int?) -> Unit = { _, _, _, _ -> },
    val createSharedReadingPoll: (String, List<String>) -> Unit = { _, _ -> },
    val castSharedReadingPollVote: (String, String, String) -> Unit = { _, _, _ -> },
    val cancelSharedReadingPoll: (String, String) -> Unit = { _, _ -> },
    val patchSharedReadingRound: (String, String, String, Int) -> Unit = { _, _, _, _ -> },
    val sharedReadingRoundAction: (String, String, String, Int?) -> Unit = { _, _, _, _ -> },
    val selectPendingClubReading: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    val activateClubReading: (String, String) -> Unit = { _, _ -> },
    val createClubReading: (String, String, String, String?) -> Unit = { _, _, _, _ -> },
    val withdrawClubReading: (String, String) -> Unit = { _, _ -> },
    val changeMembership: (String, String, MembershipMutation) -> Unit = { _, _, _ -> },
    val removeMembership: (String, String) -> Unit = { _, _ -> },
    val updateClubSettings: (String, String?, String?, String?, Boolean?, String, Int, String, Boolean, Boolean, Boolean) -> Unit =
        { _, _, _, _, _, _, _, _, _, _, _ -> },
    val closeOrReopenClub: (String, Boolean) -> Unit = { _, _ -> },
    val leaveClub: (String) -> Unit = {},
    val deleteClub: (String) -> Unit = {},
    val addClubBook: (String, String) -> Unit = { _, _ -> },
    val addPastReadClubBook: (String, String) -> Unit = { _, _ -> },
    val addPastReadClubBookWithDraft: (String, String, PastReadImportDraft) -> Unit = { _, _, _ -> },
    val loadPastReadReviews: (String, Boolean) -> Unit = { _, _ -> },
    val resolvePastReadReview: (String, String, String) -> Unit = { _, _, _ -> },
    val confirmPastReadImport: (String, String) -> Unit = { _, _ -> },
    val updateClubBookSearchTerm: (String) -> Unit = {},
    val submitClubBookSearch: () -> Unit = {},
    val mutateClubBook: (String, String, ClubBookMutation) -> Unit = { _, _, _ -> },
    val finishClubBook: (String, String) -> Unit = { _, _ -> },
    val extendClubBookGrace: (String, String) -> Unit = { _, _ -> },
    val deleteClubBook: (String, String) -> Unit = { _, _ -> },
    val previewOwnershipTransfer: (String, String) -> Unit = { _, _ -> },
    val transferOwnership: (String, String) -> Unit = { _, _ -> },
    val reportSafetyConcern: (com.bookclub.app.core.product.SafetyReportTarget) -> Unit = {},
    val submitSafetyReport: (com.bookclub.app.core.product.SafetyReportTarget, Long, com.bookclub.app.core.product.SafetyReportReason, String?, String) -> Unit = { _, _, _, _, _ -> },
    val clearSafetyReportError: () -> Unit = {},
)

@Composable
fun BookclubApp(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration = LegalAccessConfiguration.fromBuildConfig,
) {
    val isExternalAuthRoute = state.authRoute is AppRoute.VerifyEmail ||
        state.authRoute is AppRoute.ResetPassword
    androidx.compose.foundation.layout.Box(
        Modifier
            .fillMaxSize()
            .semantics { testTagsAsResourceId = true },
    ) {
        when {
            isExternalAuthRoute -> SignedOutFlow(state, copy, actions, legalAccess)
            state.session is SessionState.Restoring -> LaunchScreen(state, copy)
            state.session is SessionState.Authenticated -> SignedInApp(
                state = state,
                user = state.session.user,
                copy = copy,
                actions = actions,
                legalAccess = legalAccess,
            )
            else -> SignedOutFlow(state, copy, actions, legalAccess)
        }
        state.product.mutationReconciliation?.let {
            AlertDialog(
                onDismissRequest = actions.dismissMutationReconciliation,
                title = { Text(copy.text("mutationReconciliationTitle", state.language)) },
                text = { Text(copy.text("mutationReconciliationMessage", state.language)) },
                confirmButton = {
                    TextButton(onClick = actions.reconcileExpiredMutation) {
                        Text(copy.text("mutationReconciliationAction", state.language))
                    }
                },
                dismissButton = {
                    TextButton(onClick = actions.dismissMutationReconciliation) {
                        Text(copy.text("mutationReconciliationCancel", state.language))
                    }
                },
            )
        }
    }
}

@Composable
private fun LaunchScreen(state: BookclubUiState, copy: ProductCopy) {
    val colors = BookclubThemeValues.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        BookclubHeroArtwork(BookclubLayout.launchHeroFraction)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .safeDrawingPadding()
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.s6),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    copy.text("launchTitle", state.language),
                    style = BookclubThemeValues.type.displayLarge,
                    color = colors.onSurface,
                )
                Text(
                    copy.text("launchSubtitle", state.language),
                    style = BookclubThemeValues.type.bodyLarge,
                    color = colors.onSurfaceVariant,
                )
            }
            CircularProgressIndicator(
                modifier = Modifier.size(BookclubIconSize.extraLarge),
                color = colors.primary,
                strokeWidth = BookclubRadius.ghostBorder,
            )
        }
    }
}

@Composable
private fun SignedOutFlow(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration,
) {
    when (state.authRoute) {
        AppRoute.AccountLanding -> LandingScreen(state, copy, actions, legalAccess)
        AppRoute.SignIn -> SignInScreen(state, copy, actions)
        AppRoute.CreateAccount -> CreateAccountScreen(state, copy, actions, legalAccess)
        AppRoute.PasswordResetRequest -> PasswordResetRequestScreen(state, copy, actions)
        AppRoute.EmailVerificationInstructions -> VerificationInstructionsScreen(state, copy, actions)
        AppRoute.VerificationRecovery -> VerificationRecoveryScreen(state, copy, actions)
        AppRoute.EmailNotVerified -> EmailNotVerifiedScreen(state, copy, actions)
        is AppRoute.VerifyEmail -> VerificationResultScreen(state, copy, actions)
        is AppRoute.ResetPassword -> ResetPasswordScreen(state, copy, actions)
        else -> LandingScreen(state, copy, actions, legalAccess)
    }
}

@Composable
private fun LandingScreen(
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
            LegalAccessLinks(legalAccess, copy, state.language, centered = true, showsSupport = true)
        }
    }
}

@Composable
private fun BookclubHeroArtwork(heightFraction: Float) {
    val surface = BookclubThemeValues.colors.surface
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(heightFraction)
            .statusBarsPadding(),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds(),
        ) {
            val topCrop = maxHeight * BookclubLayout.authHeroTopCropFraction
            Image(
                painter = painterResource(R.drawable.reading_room),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(maxHeight + topCrop)
                    .offset(y = -topCrop),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(BookclubLayout.authHeroGradientHeightFraction)
                    .background(
                        Brush.verticalGradient(
                            BookclubLayout.transparentAlpha to Color.Transparent,
                            BookclubLayout.authHeroFadeStartFraction to surface.copy(
                                alpha = BookclubLayout.authHeroSurfaceFadeAlpha,
                            ),
                            BookclubLayout.authHeroFadeEndFraction to surface,
                            BookclubLayout.fullAlpha to surface,
                        )
                    )
            )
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
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            BookclubField(
                label = copy.text("emailLabel", state.language),
                placeholder = copy.text("emailPlaceholder", state.language),
                value = state.form.email,
                onValueChange = actions.updateEmail,
                errorMessage = state.form.errorFor(AccountField.Email),
                modifier = Modifier.testTag("auth.sign-in.email"),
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
                modifier = Modifier.testTag("auth.sign-in.password"),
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
            BookclubInlineLink(
                copy.text("signInForgotPassword", state.language),
                modifier = Modifier.testTag("auth.sign-in.forgot-password"),
            ) {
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
            modifier = Modifier.testTag("auth.sign-in.submit"),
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
    legalAccess: LegalAccessConfiguration,
) {
    val focus = LocalFocusManager.current
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.AccountLanding) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("createTitle", state.language),
            copy.text("createSubtitle", state.language),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
            BookclubField(
                label = copy.text("nameLabel", state.language),
                placeholder = copy.text("namePlaceholder", state.language),
                value = state.form.name,
                onValueChange = actions.updateName,
                errorMessage = state.form.errorFor(AccountField.Name),
                modifier = Modifier.testTag("auth.create-account.name"),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
            BookclubField(
                label = copy.text("emailLabel", state.language),
                placeholder = copy.text("emailPlaceholder", state.language),
                value = state.form.email,
                onValueChange = actions.updateEmail,
                errorMessage = state.form.errorFor(AccountField.Email),
                modifier = Modifier.testTag("auth.create-account.email"),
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
                modifier = Modifier.testTag("auth.create-account.password"),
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
                modifier = Modifier.testTag("auth.create-account.confirm-password"),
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
            modifier = Modifier.testTag("auth.create-account.submit"),
            enabled = !state.form.isSubmitting,
            isLoading = state.form.isSubmitting,
        )
        LegalAccessLinks(
            configuration = legalAccess,
            copy = copy,
            language = state.language,
            introductoryText = copy.text("createTerms", state.language),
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
                modifier = Modifier.testTag("auth.reset-request.email"),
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
            modifier = Modifier.testTag("auth.reset-request.submit"),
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
            copy.text("signupPasswordSetupTitle", state.language),
            copy.text(
                "signupPasswordSetupMessage",
                state.language,
                parameters = mapOf("email" to state.form.email),
            ),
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
        if (state.form.email.isNotBlank()) {
            if (state.form.resendCooldownSeconds > 0) {
                Text(
                    copy.text(
                        "resendVerificationCooldown",
                        state.language,
                        parameters = mapOf("seconds" to state.form.resendCooldownSeconds.toString()),
                    ),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            } else {
                BookclubButton(
                    label = copy.text(
                        if (state.form.isResendingVerification) {
                            "resendVerificationPending"
                        } else {
                            "resendVerificationAction"
                        },
                        state.language,
                    ),
                    onClick = actions.resendEmailVerification,
                    modifier = Modifier.testTag("auth.email-instructions.resend"),
                    variant = BookclubButtonVariant.Text,
                    isLoading = state.form.isResendingVerification,
                )
            }
            state.form.resendMessage?.let { message ->
                BookclubNotice(
                    message,
                    state.form.resendMessageIsError,
                    Modifier.testTag("auth.email-instructions.message"),
                )
            }
        }
        BookclubButton(
            copy.text("returnToSignIn", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
            modifier = Modifier.testTag("auth.email-instructions.return-to-sign-in"),
        )
    }
}

@Composable
private fun VerificationRecoveryScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val focus = LocalFocusManager.current
    AuthPageWithBack(onBack = { actions.navigate(AppRoute.SignIn) }, backLabel = copy.text("backAction", state.language)) {
        BookclubAuthHeader(
            copy.text("verificationRecoveryTitle", state.language),
            copy.text("verificationRecoverySubtitle", state.language),
        )
        BookclubField(
            label = copy.text("emailLabel", state.language),
            placeholder = copy.text("emailPlaceholder", state.language),
            value = state.form.email,
            onValueChange = actions.updateEmail,
            errorMessage = state.form.errorFor(AccountField.Email),
            modifier = Modifier.testTag("auth.verification-recovery.email"),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(onGo = {
                focus.clearFocus()
                actions.resendEmailVerification()
            }),
        )
        FormNotice(state.form)
        BookclubButton(
            label = copy.text("resendVerificationAction", state.language),
            onClick = {
                focus.clearFocus()
                actions.resendEmailVerification()
            },
            modifier = Modifier.testTag("auth.verification-recovery.submit"),
            isLoading = state.form.isResendingVerification,
            enabled = !state.form.isResendingVerification && state.form.resendCooldownSeconds == 0,
        )
        if (state.form.resendCooldownSeconds > 0) {
            Text(
                copy.text(
                    "resendVerificationCooldown",
                    state.language,
                    parameters = mapOf("seconds" to state.form.resendCooldownSeconds.toString()),
                ),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        state.form.resendMessage?.let { message ->
            BookclubNotice(
                message,
                state.form.resendMessageIsError,
                Modifier.testTag("auth.verification-recovery.message"),
            )
        }
        BookclubButton(
            copy.text("returnToSignIn", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
            modifier = Modifier.testTag("auth.verification-recovery.return-to-sign-in"),
            variant = BookclubButtonVariant.Text,
        )
    }
}

@Composable
private fun VerificationResultScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BackHandler { actions.navigate(authLinkBackRoute()) }
    val resultState = state.form.authLinkResultState
    val succeeded = resultState == AuthLinkResultState.Succeeded
    val terminal = resultState == AuthLinkResultState.TerminalExpiredOrUsed ||
        resultState == AuthLinkResultState.TerminalMalformed
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        BookclubAuthHeader(
            copy.text(
                when (resultState) {
                    AuthLinkResultState.Succeeded -> "verificationConfirmedTitle"
                    AuthLinkResultState.TerminalExpiredOrUsed -> "verificationLinkExpiredTitle"
                    AuthLinkResultState.TerminalMalformed -> "verificationLinkMalformedTitle"
                    AuthLinkResultState.RetryableConnectivity -> "verificationLinkConnectivityTitle"
                    AuthLinkResultState.Failed -> "authLinkFailureTitle"
                    else -> "verificationTitle"
                },
                state.language,
            ),
            copy.text(
                when (resultState) {
                    AuthLinkResultState.Succeeded -> "verificationConfirmedBody"
                    AuthLinkResultState.TerminalExpiredOrUsed -> "verificationLinkExpired"
                    AuthLinkResultState.TerminalMalformed -> "verificationLinkMalformed"
                    AuthLinkResultState.RetryableConnectivity -> "authLinkConnectivityFailure"
                    AuthLinkResultState.Failed -> "authLinkFailure"
                    else -> "verificationSubtitle"
                },
                state.language,
            ),
        )
        if (state.form.isSubmitting) {
            CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
        }
        if (!authLinkNeedsRecovery(resultState) && !authLinkRetryIsAvailable(resultState)) {
            FormNotice(state.form)
        }
        if (authLinkRetryIsAvailable(resultState)) {
            BookclubButton(
                copy.text("retryAction", state.language),
                onClick = actions.retryEmailVerification,
                modifier = Modifier.testTag("auth.verify-link.retry"),
                variant = BookclubButtonVariant.Text,
            )
        }
        if (authLinkNeedsRecovery(resultState)) {
            BookclubButton(
                copy.text("requestNewVerificationLink", state.language),
                onClick = { actions.navigate(authLinkRecoveryRoute(verification = true)) },
                modifier = Modifier.testTag("auth.verify-link.recovery"),
                variant = BookclubButtonVariant.Text,
            )
        }
        BookclubButton(
            copy.text(if (succeeded) "returnToSignIn" else "backAction", state.language),
            onClick = { actions.navigate(authLinkBackRoute()) },
            modifier = Modifier.testTag("auth.verify-link.return-to-sign-in"),
        )
    }
}

@Composable
private fun EmailNotVerifiedScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    AuthPageWithBack(
        onBack = { actions.navigate(AppRoute.SignIn) },
        backLabel = copy.text("backAction", state.language),
    ) {
        BookclubAuthHeader(
            copy.text("emailNotVerifiedTitle", state.language),
            copy.text("emailNotVerifiedBody", state.language),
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
        if (state.form.resendCooldownSeconds > 0) {
            Text(
                copy.text(
                    "resendVerificationCooldown",
                    state.language,
                    parameters = mapOf("seconds" to state.form.resendCooldownSeconds.toString()),
                ),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            BookclubButton(
                label = copy.text(
                    if (state.form.isResendingVerification) {
                        "resendVerificationPending"
                    } else {
                        "resendVerificationAction"
                    },
                    state.language,
                ),
                onClick = actions.resendEmailVerification,
                modifier = Modifier.testTag("auth.email-not-verified.resend"),
                isLoading = state.form.isResendingVerification,
                enabled = !state.form.isResendingVerification && state.form.email.isNotBlank(),
            )
        }
        state.form.resendMessage?.let { message ->
            BookclubNotice(
                message,
                state.form.resendMessageIsError,
                Modifier.testTag("auth.email-not-verified.message"),
            )
        }
        BookclubButton(
            copy.text("returnToSignIn", state.language),
            onClick = { actions.navigate(AppRoute.SignIn) },
            modifier = Modifier.testTag("auth.email-not-verified.return-to-sign-in"),
            variant = BookclubButtonVariant.Text,
        )
    }
}

@Composable
private fun ResetPasswordScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BackHandler { actions.navigate(authLinkBackRoute()) }
    val focus = LocalFocusManager.current
    val resultState = state.form.authLinkResultState
    val succeeded = resultState == AuthLinkResultState.Succeeded
    val terminal = resultState == AuthLinkResultState.TerminalExpiredOrUsed ||
        resultState == AuthLinkResultState.TerminalMalformed
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None) {
        BookclubAuthHeader(
            copy.text(
                when (resultState) {
                    AuthLinkResultState.Succeeded -> "resetPasswordConfirmedTitle"
                    AuthLinkResultState.TerminalExpiredOrUsed -> "resetPasswordLinkExpiredTitle"
                    AuthLinkResultState.TerminalMalformed -> "resetPasswordLinkMalformedTitle"
                    AuthLinkResultState.RetryableConnectivity -> "resetPasswordLinkConnectivityTitle"
                    AuthLinkResultState.Failed -> "authLinkFailureTitle"
                    else -> "resetPasswordTitle"
                },
                state.language,
            ),
            copy.text(
                when (resultState) {
                    AuthLinkResultState.Succeeded -> "resetPasswordSuccess"
                    AuthLinkResultState.TerminalExpiredOrUsed -> "resetPasswordLinkExpired"
                    AuthLinkResultState.TerminalMalformed -> "resetPasswordLinkMalformed"
                    AuthLinkResultState.RetryableConnectivity -> "authLinkConnectivityFailure"
                    AuthLinkResultState.Failed -> "authLinkFailure"
                    else -> "resetPasswordSubtitle"
                },
                state.language,
            ),
        )
        if (!succeeded && !terminal) {
            BookclubField(
                label = copy.text("passwordLabel", state.language),
                placeholder = copy.text("passwordMinimumPlaceholder", state.language),
                value = state.form.password,
                onValueChange = actions.updatePassword,
                errorMessage = state.form.errorFor(AccountField.Password),
                modifier = Modifier.testTag("auth.reset-link.password"),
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
                modifier = Modifier.testTag("auth.reset-link.confirm-password"),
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
            if (!authLinkNeedsRecovery(resultState) && !authLinkRetryIsAvailable(resultState)) {
                FormNotice(state.form)
            }
        }
        BookclubButton(
            copy.text(
                when {
                    succeeded -> "returnToSignIn"
                    resultState == AuthLinkResultState.RetryableConnectivity -> "retryAction"
                    else -> "saveChanges"
                },
                state.language,
            ),
            onClick = {
                if (succeeded) actions.navigate(authLinkBackRoute())
                else actions.resetPassword()
            },
            modifier = Modifier.testTag("auth.reset-link.submit"),
            isLoading = state.form.isSubmitting,
            enabled = !state.form.isSubmitting && !terminal && resultState != AuthLinkResultState.Failed,
        )
        if (authLinkNeedsRecovery(resultState)) {
            BookclubButton(
                copy.text("requestNewResetLink", state.language),
                onClick = { actions.navigate(authLinkRecoveryRoute(verification = false)) },
                modifier = Modifier.testTag("auth.reset-link.recovery"),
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
    BackHandler(onBack = onBack)
    BookclubPage(
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
        decoration = BookclubPageDecoration.AuthPattern,
    ) {
        BookclubIconButton(
            icon = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = backLabel,
            onClick = onBack,
            tint = BookclubThemeValues.colors.primary,
        )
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
