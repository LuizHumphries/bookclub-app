package com.bookclub.app.core.auth

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.InMemoryCredentialStore
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {
    private lateinit var server: MockWebServer
    private lateinit var repository: AuthRepository
    private lateinit var credentials: InMemoryCredentialStore

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        credentials = InMemoryCredentialStore()
        repository = AuthRepository(
            ApiClient(server.url("/"), OkHttpClient(), credentials),
            credentials,
        )
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun refusesAVisuallySuccessfulSignInWithoutASessionHeader() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("{\"user\":{\"id\":\"reader\",\"futureField\":true}}")
                .build()
        )

        assertEquals(
            AuthResult.Failure(AuthFailure.MissingSessionToken),
            repository.signIn("reader@example.com", "secret123"),
        )
    }

    @Test
    fun preservesUnverifiedSignInCodeWithoutInstallingCredentials() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(403)
                .body("{\"code\":\"EMAIL_NOT_VERIFIED\",\"message\":\"Please verify your email.\"}")
                .build()
        )

        val result = repository.signIn("reader@example.com", "secret123")
        val failure = (result as AuthResult.Failure).reason as AuthFailure.Api
        val apiFailure = failure.failure as ApiFailure.UnexpectedStatus

        assertEquals(403, apiFailure.status)
        assertEquals("EMAIL_NOT_VERIFIED", apiFailure.code?.rawValue)
        assertTrue(requireNotNull(apiFailure.code).isKnown)
        assertEquals(null, credentials.read(CredentialKey.SessionToken))
        assertEquals(null, server.takeRequest().headers["Authorization"])
    }

    @Test
    fun validVerificationLinkSucceedsForColdAndWarmSessionsWithoutBearer() = runBlocking {
        listOf(false, true).forEach { warmSession ->
            if (warmSession) credentials.write(CredentialKey.SessionToken, "session-token")
            server.enqueue(MockResponse.Builder().code(204).build())

            val result = repository.confirmEmail("opaque-verification-token")

            assertTrue(
                result is ApiResult.Success &&
                    result.operation == OperationId.CONFIRM_EMAIL_VERIFICATION &&
                    result.status == 204,
            )
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/v1/auth/email-verification/confirm", request.url?.encodedPath)
            assertEquals(null, request.headers["Authorization"])
            val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
            assertEquals(setOf("token"), body.keys)
            assertEquals("opaque-verification-token", body.getValue("token").jsonPrimitive.content)
        }
    }

    @Test
    fun invalidCredentialsAndOtherForbiddenCodesRemainOrdinaryFailures() = runBlocking {
        listOf(401 to "INVALID_EMAIL_OR_PASSWORD", 403 to "FORBIDDEN").forEach { (status, code) ->
            server.enqueue(
                MockResponse.Builder()
                    .code(status)
                    .body("{\"code\":\"$code\",\"message\":\"Server wording.\"}")
                    .build()
            )

            val result = repository.signIn("reader@example.com", "secret123")
            val failure = (result as AuthResult.Failure).reason as AuthFailure.Api
            val apiFailure = failure.failure as ApiFailure.UnexpectedStatus

            assertEquals(status, apiFailure.status)
            assertEquals(code, apiFailure.code?.rawValue)
            assertEquals(null, credentials.read(CredentialKey.SessionToken))
        }
    }

    @Test
    fun treatsAcceptedSignupAsSignedOutUntilPasswordSetupAndSignin() = runBlocking {
        server.enqueue(MockResponse.Builder().code(202).build())

        assertEquals(
            AuthResult.SignupAccepted,
            repository.signUp(
                "Reader",
                "reader@example.com",
                "secret123",
                "secret123",
                acceptedTermsVersion = "a".repeat(64),
                termsLocale = "en-US",
            ),
        )

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/sign-up", request.url?.encodedPath)
        assertEquals(null, request.headers["Authorization"])
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals(true, body["acceptedTerms"]?.jsonPrimitive?.content?.toBoolean())
        assertEquals("a".repeat(64), body["acceptedTermsVersion"]?.jsonPrimitive?.content)
        assertEquals("android", body["termsSource"]?.jsonPrimitive?.content)
        assertEquals("en-US", body["termsLocale"]?.jsonPrimitive?.content)
        assertTrue(body["termsAppVersion"]?.jsonPrimitive?.content.orEmpty().length <= 64)
        assertTrue(body["termsBuildNumber"]?.jsonPrimitive?.content.orEmpty().length <= 32)
    }

    @Test
    fun readsNoStoreCurrentTermsPolicyForTheSelectedLocaleWithoutBearer() = runBlocking {
        val version = "b".repeat(64)
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(
                    """{"version":"$version","documentSha256":"$version","effectiveDate":"2026-10-22","url":"https://bookclub.example/terms?version=$version"}""",
                )
                .build(),
        )

        val policy = repository.currentTermsPolicy("pt-BR")

        assertEquals(version, policy?.version)
        assertEquals(version, policy?.documentSha256)
        assertEquals("2026-10-22", policy?.effectiveDate)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/auth/terms", request.url?.encodedPath)
        assertEquals("pt-BR", request.url?.queryParameter("locale"))
        assertEquals(null, request.headers["Authorization"])
    }

    @Test
    fun rejectsCurrentTermsPolicyWhenDocumentLinkVersionDoesNotMatch() = runBlocking {
        val version = "b".repeat(64)
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body(
                    """{"version":"$version","documentSha256":"$version","effectiveDate":"2026-10-22","url":"https://bookclub.example/terms?version=${"c".repeat(64)}"}""",
                )
                .build(),
        )

        assertEquals(null, repository.currentTermsPolicy("pt-BR"))
    }

    @Test
    fun signsOutWithExplicitSessionScopeAndBearer() = runBlocking {
        credentials.write(CredentialKey.SessionToken, "session-token")
        server.enqueue(MockResponse.Builder().code(200).build())

        assertEquals(AuthResult.SignedOut, repository.signOut())

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/sign-out", request.url.encodedPath)
        assertEquals("Bearer session-token", request.headers["Authorization"])
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("this", body["session"]?.toString()?.trim('"'))
        assertEquals(null, credentials.read(CredentialKey.SessionToken))
    }

    @Test
    fun resendsVerificationEmailWithoutBearerAndWithTheExplicitAddress() = runBlocking {
        server.enqueue(MockResponse.Builder().code(202).build())

        val result = repository.resendEmailVerification("reader@example.com")
        assertTrue(result is ApiResult.Success)

        val request = server.takeRequest()
        assertEquals("POST", request.method)
        assertEquals("/v1/auth/email-verification/resend", request.url.encodedPath)
        assertEquals(null, request.headers["Authorization"])
        val body = Json.parseToJsonElement(requireNotNull(request.body).utf8()).jsonObject
        assertEquals("reader@example.com", body["email"]?.toString()?.trim('"'))
    }

    @Test
    fun exposesResendRetryAfterFromRateLimitedResponse() = runBlocking {
        server.enqueue(
            MockResponse.Builder()
                .code(429)
                .addHeader("Retry-After", "17")
                .body("{\"code\":\"TOO_MANY_REQUESTS\",\"message\":\"Try later.\"}")
                .build()
        )

        val result = repository.resendEmailVerification("reader@example.com")
        val failure = (result as ApiResult.Failure).failure as ApiFailure.UnexpectedStatus

        assertEquals(17L, failure.retryAfterSeconds)
        assertEquals(null, server.takeRequest().headers["Authorization"])
    }
}
