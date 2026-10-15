package com.bookclub.app.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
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
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop

@Composable
internal fun VerificationResultScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    BackHandler { actions.navigate(authLinkBackRoute()) }
    val resultState = state.form.authLinkResultState
    val succeeded = resultState == AuthLinkResultState.Succeeded
    val terminal = resultState == AuthLinkResultState.TerminalExpiredOrUsed ||
        resultState == AuthLinkResultState.TerminalMalformed
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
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
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BookclubThemeValues.colors.primary)
            }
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
                size = BookclubButtonSize.Medium,
            )
        }
        if (authLinkNeedsRecovery(resultState)) {
            BookclubButton(
                copy.text("requestNewVerificationLink", state.language),
                onClick = { actions.navigate(authLinkRecoveryRoute(verification = true)) },
                modifier = Modifier.testTag("auth.verify-link.recovery"),
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
            )
        }
        BookclubButton(
            copy.text(if (succeeded) "returnToSignIn" else "backAction", state.language),
            onClick = { actions.navigate(authLinkBackRoute()) },
            modifier = Modifier.testTag("auth.verify-link.return-to-sign-in"),
        )
    }
}
