package com.bookclub.app.app

import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiErrorCode
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import java.io.IOException
import com.bookclub.app.core.network.OperationId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionViewModelAuthStateTest {
    @Test
    fun authLinkFailuresKeepTerminalStatesSeparateFromTransportRetry() {
        assertEquals(
            AuthLinkResultState.TerminalExpiredOrUsed,
            authLinkResultState(
                ApiFailure.UnexpectedStatus(400, ApiErrorCode("TOKEN_EXPIRED"), "expired"),
            ),
        )
        assertEquals(
            AuthLinkResultState.TerminalMalformed,
            authLinkResultState(
                ApiFailure.UnexpectedStatus(400, ApiErrorCode("INVALID_TOKEN"), "invalid"),
            ),
        )
        assertEquals(
            AuthLinkResultState.RetryableConnectivity,
            authLinkResultState(ApiFailure.Transport(IOException("offline"))),
        )
        assertEquals(
            AuthLinkResultState.Failed,
            authLinkResultState(ApiFailure.UnexpectedStatus(500, ApiErrorCode("INTERNAL_SERVER_ERROR"), "server")),
        )
    }

    @Test
    fun authLinkRetryAndRecoveryActionsExposeOnlyTheAllowedRoutes() {
        assertTrue(authLinkRetryIsAvailable(AuthLinkResultState.RetryableConnectivity))
        assertFalse(authLinkRetryIsAvailable(AuthLinkResultState.TerminalExpiredOrUsed))
        assertFalse(authLinkRetryIsAvailable(AuthLinkResultState.TerminalMalformed))
        assertFalse(authLinkRetryIsAvailable(AuthLinkResultState.Failed))
        assertTrue(authLinkNeedsRecovery(AuthLinkResultState.TerminalExpiredOrUsed))
        assertTrue(authLinkNeedsRecovery(AuthLinkResultState.TerminalMalformed))
        assertFalse(authLinkNeedsRecovery(AuthLinkResultState.RetryableConnectivity))
        assertEquals(AppRoute.VerificationRecovery, authLinkRecoveryRoute(verification = true))
        assertEquals(AppRoute.PasswordResetRequest, authLinkRecoveryRoute(verification = false))
        assertEquals(AppRoute.SignIn, authLinkBackRoute())
    }

    @Test
    fun validVerificationLinkSuccessKeepsColdAndWarmRoutesAndIgnoresDuplicateWarmDelivery() {
        listOf(SessionState.SignedOut, SessionState.Authenticated(
            AuthUser("warm-user", "Reader", "reader@example.com", false, null)
        )).forEach { session ->
            val state = BookclubUiState(
                session = session,
                authRoute = AppRoute.VerifyEmail("opaque-verification-token"),
                form = AuthFormState(
                    isSubmitting = true,
                    authLinkResultState = AuthLinkResultState.Loading,
                ),
            )
            val completed = authLinkSuccessState(state, "Email verified")
            assertEquals(AppRoute.VerifyEmail("opaque-verification-token"), completed.authRoute)
            assertEquals(session, completed.session)
            assertEquals(AuthLinkResultState.Succeeded, completed.form.authLinkResultState)
            assertTrue(
                shouldIgnoreDuplicateVerificationLink(
                    completed.authRoute,
                    "opaque-verification-token",
                    completed.form.authLinkResultState,
                )
            )
        }
    }

    @Test
    fun authLinkCopyKeepsResetSuccessTitleDistinctFromVerificationTitle() {
        val copy = loadGeneratedCopy()
        assertEquals("Email verified", copy.text("verificationConfirmedTitle", ProductLanguage.EnglishUS))
        assertEquals("Password updated", copy.text("resetPasswordConfirmedTitle", ProductLanguage.EnglishUS))
        assertEquals("E-mail confirmado", copy.text("verificationConfirmedTitle", ProductLanguage.PortugueseBR))
        assertEquals("Senha atualizada", copy.text("resetPasswordConfirmedTitle", ProductLanguage.PortugueseBR))
        assertTrue(
            copy.text("verificationLinkConnectivityTitle", ProductLanguage.EnglishUS) !=
                copy.text("verificationTitle", ProductLanguage.EnglishUS),
        )
        assertTrue(
            copy.text("resetPasswordLinkConnectivityTitle", ProductLanguage.PortugueseBR) !=
                copy.text("resetPasswordTitle", ProductLanguage.PortugueseBR),
        )
        assertTrue(
            copy.text("verificationConfirmedTitle", ProductLanguage.PortugueseBR) !=
                copy.text("resetPasswordConfirmedTitle", ProductLanguage.PortugueseBR),
        )
    }

    private fun loadGeneratedCopy(): ProductCopy {
        val text = requireNotNull(
            javaClass.classLoader?.getResourceAsStream("product/copy-catalog.json")
        ).bufferedReader().use { it.readText() }
        val entries = Json.parseToJsonElement(text).jsonObject.getValue("entries").jsonArray
        val copyEntries = entries.associate { element ->
            val entry = element.jsonObject
            entry.getValue("key").jsonPrimitive.content to (
                entry.getValue("enUS").jsonPrimitive.content to
                    entry.getValue("ptBR").jsonPrimitive.content
                )
        }
        return ProductCopy.forTesting(copyEntries)
    }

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
    fun leavingScreenClearsResendConfirmationAndMasksPasswordButKeepsTypedValues() {
        val form = AuthFormState(
            email = "reader@example.com",
            password = "secret-pass",
            passwordIsVisible = true,
            message = "Check your inbox.",
            messageIsError = false,
            resendMessage = "Request sent. Check your inbox and spam folder.",
            resendCooldownSeconds = 42,
        )

        val next = form.leavingScreen()

        assertEquals(null, next.resendMessage)
        assertEquals(null, next.message)
        assertFalse(next.passwordIsVisible)
        assertEquals("reader@example.com", next.email)
        assertEquals("secret-pass", next.password)
        assertEquals(42, next.resendCooldownSeconds)
    }

    @Test
    fun resetPasswordSuccessHandoffToSignInComesBackMasked() {
        val success = AuthFormState(
            email = "reader@example.com",
            passwordIsVisible = true,
            message = "Password updated",
            messageIsError = false,
            authLinkResultState = AuthLinkResultState.Succeeded,
        )

        val next = success.leavingScreen()

        assertFalse(next.passwordIsVisible)
        assertEquals(null, next.message)
        assertEquals("reader@example.com", next.email)
    }

    @Test
    fun abandonedRequestNoLongerOwnsTheScreenAfterLeavingOrRevisiting() {
        val onReset = BookclubUiState(authRoute = AppRoute.PasswordResetRequest)

        assertTrue(requestOwnsScreen(onReset, AppRoute.PasswordResetRequest, 3, 3))
        // Back to sign-in: the route differs.
        assertFalse(requestOwnsScreen(onReset.copy(authRoute = AppRoute.SignIn), AppRoute.PasswordResetRequest, 3, 3))
        // Left and returned to the same route: a newer visit owns it.
        assertFalse(requestOwnsScreen(onReset, AppRoute.PasswordResetRequest, 3, 5))
        assertFalse(
            AuthFormState(isResendingVerification = true).leavingScreen().isResendingVerification,
        )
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
