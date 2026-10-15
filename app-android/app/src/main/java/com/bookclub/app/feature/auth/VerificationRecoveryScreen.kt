package com.bookclub.app.feature.auth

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
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun VerificationRecoveryScreen(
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
            size = BookclubButtonSize.Medium,
        )
    }
}
