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
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.account.LegalAccessLinks
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.feature.auth.components.AccountFooterLink
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun CreateAccountScreen(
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
        AccountFooterLink(
            prompt = copy.text("alreadyHaveAccount", state.language),
            action = copy.text("signInInstead", state.language),
            onTap = { actions.navigate(AppRoute.SignIn) },
        )
    }
}
