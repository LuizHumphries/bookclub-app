package com.bookclub.app.app

import androidx.compose.runtime.Composable
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.legal.LegalAccessConfiguration
import com.bookclub.app.feature.auth.CreateAccountScreen
import com.bookclub.app.feature.auth.UnderAgeScreen
import com.bookclub.app.feature.auth.EmailNotVerifiedScreen
import com.bookclub.app.feature.auth.AccountLandingScreen
import com.bookclub.app.feature.auth.PasswordResetRequestScreen
import com.bookclub.app.feature.auth.ResetPasswordScreen
import com.bookclub.app.feature.auth.SignInScreen
import com.bookclub.app.feature.auth.VerificationInstructionsScreen
import com.bookclub.app.feature.auth.VerificationRecoveryScreen
import com.bookclub.app.feature.auth.VerificationResultScreen

@Composable
internal fun SignedOutFlow(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    legalAccess: LegalAccessConfiguration,
) {
    when (state.authRoute) {
        AppRoute.AccountLanding -> AccountLandingScreen(state, copy, actions, legalAccess)
        AppRoute.SignIn -> SignInScreen(state, copy, actions)
        AppRoute.CreateAccount -> CreateAccountScreen(state, copy, actions, legalAccess)
        AppRoute.UnderAge -> UnderAgeScreen(state, copy, actions)
        AppRoute.PasswordResetRequest -> PasswordResetRequestScreen(state, copy, actions)
        AppRoute.EmailVerificationInstructions -> VerificationInstructionsScreen(state, copy, actions)
        AppRoute.VerificationRecovery -> VerificationRecoveryScreen(state, copy, actions)
        AppRoute.EmailNotVerified -> EmailNotVerifiedScreen(state, copy, actions)
        is AppRoute.VerifyEmail -> VerificationResultScreen(state, copy, actions)
        is AppRoute.ResetPassword -> ResetPasswordScreen(state, copy, actions)
        else -> AccountLandingScreen(state, copy, actions, legalAccess)
    }
}
