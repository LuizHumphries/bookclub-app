package com.bookclub.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.feature.auth.components.AccountFooterLink
import com.bookclub.app.ui.components.BookclubInlineLink
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun SignInScreen(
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
        AccountFooterLink(
            prompt = copy.text("newToBookclub", state.language),
            action = copy.text("createAccountLink", state.language),
            onTap = { actions.navigate(AppRoute.CreateAccount) },
        )
    }
}
