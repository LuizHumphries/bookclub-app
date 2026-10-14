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
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PasswordResetRequestScreen(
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
