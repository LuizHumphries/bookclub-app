package com.bookclub.app.app

import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.network.OperationId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionViewModelAuthStateTest {
    @Test
    fun exactUnverifiedCodeProducesSignedOutStateAndClearsSecrets() {
        val state = BookclubUiState(
            authRoute = AppRoute.SignIn,
            form = AuthFormState(
                email = " Reader@Example.COM ",
                password = "secret-password",
                confirmPassword = "secret-password",
                passwordIsVisible = true,
                message = "old error",
            ),
        )

        val next = emailNotVerifiedState(state, "reader@example.com")

        assertEquals(SessionState.SignedOut, next.session)
        assertEquals(AppRoute.EmailNotVerified, next.authRoute)
        assertEquals("reader@example.com", next.form.email)
        assertEquals("", next.form.password)
        assertEquals("", next.form.confirmPassword)
        assertFalse(next.form.passwordIsVisible)
        assertEquals(null, next.form.message)
        assertFalse(next.form.isSubmitting)
    }

    @Test
    fun onlyStatusAndDecodedCodeEnterDedicatedFlow() {
        fun failure(status: Int, code: String) = AuthFailure.Api(
            ApiFailure.UnexpectedStatus(status, ApiErrorCode(code), "server wording"),
        )

        assertTrue(isEmailNotVerifiedFailure(failure(403, "EMAIL_NOT_VERIFIED")))
        assertFalse(isEmailNotVerifiedFailure(failure(401, "EMAIL_NOT_VERIFIED")))
        assertFalse(isEmailNotVerifiedFailure(failure(403, "FORBIDDEN")))
        assertFalse(isEmailNotVerifiedFailure(failure(403, "FUTURE_RULE")))
    }

    @Test
    fun acceptedSignupStateRemainsSignedOutAndUsesNeutralParameterizedInstructions() {
        val state = BookclubUiState(
            authRoute = AppRoute.CreateAccount,
            form = AuthFormState(
                email = "reader@example.com",
                password = "secret-password",
                confirmPassword = "secret-password",
            ),
        )

        val next = signupAcceptedState(state)
        val copy = ProductCopy.forTesting(
            mapOf(
                "signupPasswordSetupTitle" to ("Check your email" to "Confira seu e-mail"),
                "signupPasswordSetupMessage" to (
                    "We sent instructions to {email}. Open the message to finish setting up your account." to
                        "Enviamos instruções para {email}. Abra a mensagem para concluir seu cadastro."
                ),
            ),
        )

        assertEquals(SessionState.SignedOut, next.session)
        assertEquals(AppRoute.EmailVerificationInstructions, next.authRoute)
        assertEquals("reader@example.com", next.form.email)
        assertEquals("", next.form.password)
        assertEquals(
            "Confira seu e-mail",
            copy.text("signupPasswordSetupTitle", ProductLanguage.PortugueseBR),
        )
        assertEquals(
            "Enviamos instruções para reader@example.com. Abra a mensagem para concluir seu cadastro.",
            copy.text(
                "signupPasswordSetupMessage",
                ProductLanguage.PortugueseBR,
                parameters = mapOf("email" to next.form.email),
            ),
        )
    }

    @Test
    fun dedicatedStateCopyHasTheApprovedBilingualLabels() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "emailNotVerifiedTitle" to ("Verify your email" to "Verifique seu e-mail"),
                "emailNotVerifiedBody" to (
                    "You need to verify your email to access Bookclub. Check the message sent during sign-up or request a new link." to
                        "Você precisa verificar seu e-mail para acessar. Confira a mensagem enviada no cadastro ou solicite um novo link."
                ),
                "resendVerificationAction" to ("Resend email" to "Reenviar e-mail"),
            ),
        )

        assertEquals("Verifique seu e-mail", copy.text("emailNotVerifiedTitle", ProductLanguage.PortugueseBR))
        assertEquals(
            "Você precisa verificar seu e-mail para acessar. Confira a mensagem enviada no cadastro ou solicite um novo link.",
            copy.text("emailNotVerifiedBody", ProductLanguage.PortugueseBR),
        )
        assertEquals("Reenviar e-mail", copy.text("resendVerificationAction", ProductLanguage.PortugueseBR))
    }

    @Test
    fun acceptedResendClearsLoadingAndShowsTheExactConfirmation() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "resendVerificationAccepted" to (
                    "Request sent. Check your inbox and spam folder." to
                        "Solicitação enviada. Confira sua caixa de entrada e a pasta de spam."
                ),
                "resendVerificationFailed" to ("Try again." to "Tente novamente."),
            ),
        )
        val state = BookclubUiState(
            authRoute = AppRoute.EmailNotVerified,
            language = ProductLanguage.PortugueseBR,
            form = AuthFormState(
                email = "reader@example.com",
                isResendingVerification = true,
            ),
        )
        val result = ApiResult.Success(
            operation = OperationId.RESEND_EMAIL_VERIFICATION,
            status = 202,
            body = "",
            headers = emptyMap(),
        )

        val next = resendVerificationState(state, result, copy)

        assertEquals(
            "Solicitação enviada. Confira sua caixa de entrada e a pasta de spam.",
            next.form.resendMessage,
        )
        assertFalse(next.form.isResendingVerification)
        assertFalse(next.form.resendMessageIsError)
        assertEquals(60, next.form.resendCooldownSeconds)
    }

    @Test
    fun rateLimitedResendUsesLocalizedRateLimitCopyAndRetryAfter() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "apiErrorTooManyRequests" to (
                    "Too many requests. Try again later." to "Muitas solicitações. Tente novamente mais tarde."
                ),
                "resendVerificationFailed" to ("Try again." to "Tente novamente."),
            ),
        )
        val state = BookclubUiState(
            authRoute = AppRoute.EmailNotVerified,
            language = ProductLanguage.PortugueseBR,
            form = AuthFormState(
                email = "reader@example.com",
                isResendingVerification = true,
            ),
        )
        val result = ApiResult.Failure(
            ApiFailure.UnexpectedStatus(
                status = 429,
                code = null,
                serverMessage = "server wording",
                retryAfterSeconds = 17,
            ),
        )

        val next = resendVerificationState(state, result, copy)

        assertEquals("Muitas solicitações. Tente novamente mais tarde.", next.form.resendMessage)
        assertTrue(next.form.resendMessageIsError)
        assertEquals(17, next.form.resendCooldownSeconds)
        assertFalse(next.form.isResendingVerification)
    }

    @Test
    fun invalidCredentialsStayGenericAndRemainOnSignInRoute() {
        val copy = ProductCopy.forTesting(
            mapOf(
                "invalidCredentials" to ("Invalid email or password." to "E-mail ou senha inválidos."),
                "authRequestFailed" to ("Request failed." to "A solicitação falhou."),
                "sessionTokenMissing" to ("Session missing." to "Sessão ausente."),
            ),
        )
        val state = BookclubUiState(
            authRoute = AppRoute.SignIn,
            form = AuthFormState(email = "reader@example.com", isSubmitting = true),
        )
        val failure = AuthFailure.Api(
            ApiFailure.UnexpectedStatus(
                status = 401,
                code = ApiErrorCode("INVALID_EMAIL_OR_PASSWORD"),
                serverMessage = "server wording",
            ),
        )

        val next = ordinaryAuthFailureState(state, failure, copy)

        assertEquals(AppRoute.SignIn, next.authRoute)
        assertEquals("Invalid email or password.", next.form.message)
        assertTrue(next.form.messageIsError)
        assertFalse(isEmailNotVerifiedFailure(failure))
    }
}
