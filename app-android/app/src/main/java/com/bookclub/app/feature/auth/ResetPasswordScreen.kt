package com.bookclub.app.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.AccountField
import com.bookclub.app.app.AuthLinkResultState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.authLinkBackRoute
import com.bookclub.app.app.authLinkNeedsRecovery
import com.bookclub.app.app.authLinkRecoveryRoute
import com.bookclub.app.app.authLinkRetryIsAvailable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun ResetPasswordScreen(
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
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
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
                size = BookclubButtonSize.Medium,
            )
        }
    }
}
