package com.bookclub.app.feature.auth

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun VerificationInstructionsScreen(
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
