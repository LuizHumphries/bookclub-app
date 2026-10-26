package com.bookclub.app.core.network

import com.bookclub.app.core.security.CredentialKey
import com.bookclub.app.core.security.CredentialStore
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

@Serializable
data class ApiErrorEnvelope(
    val code: String,
    val message: String,
)

data class ApiErrorCode(
    val rawValue: String,
    val isKnown: Boolean = rawValue in KnownValues,
) {
    companion object {
        private val KnownValues = setOf(
            "IMPORT_ROW_PROCESSING",
            "PERK_REQUIRED",
            "RETROSPECTIVA_LOCKED",

            "BAD_GATEWAY",
            "BOOK_EDITION_UNAVAILABLE",
            "BOOK_METADATA_INVALID",
            "BOOK_PROVIDER_UNAVAILABLE",
            "BAD_REQUEST",
            "PAYLOAD_TOO_LARGE",
            "CLUB_BOOK_IN_USE",
            "CLUB_BOOK_LIMIT_REACHED",
            "CLUB_BOOK_NOT_AVAILABLE",
            "CLUB_BOOK_NOT_FOUND",
            "CLUB_BOOK_PAST_READ",
            "CLUB_BOOK_NOT_CURRENT",
            "CLUB_BOOK_GRACE_ACTIVE",
            "CLUB_BOOK_NOT_FREE_CHOICE",
            "CLUB_BOOK_STATE_CONFLICT",
            "CLUB_PAST_READ_MEMBER_INVALID",
            "CLUB_CAPACITY_REACHED",
            "CLUB_CLOSED",
            "CLUB_NOT_CLOSED",
            "CLUB_OWNERSHIP_TRANSFER_REQUIRED",
            "CLUB_READING_ALREADY_EXISTS",
            "CLUB_READING_NOT_ACTIVE",
            "CLUB_READING_NOT_FOUND",
            "CLUB_READING_NOT_PENDING",
            "DATABASE_BAD_CONNECTION",
            "EMAIL_ALREADY_VERIFIED",
            "EMAIL_NOT_VERIFIED",
            "ENTITLEMENT_OWNERSHIP_CONFLICT",
            "ENTITLEMENT_PROVIDER_EVENT_CONFLICT",
            "ENTITLEMENT_PROVIDER_UNAVAILABLE",
            "TERMS_NOT_PUBLISHED",
            "TERMS_VERSION_OUTDATED",
            "AGE_ALREADY_SET",
            "AGE_REQUIRED",
            "AGE_UNDER_MINIMUM",
            "PURCHASE_AGE_UNVERIFIED",
            "PURCHASE_NOT_ADULT",
            "PURCHASE_STORE_SIGNAL_MINOR",
            "FORBIDDEN",
            "GONE",
            "IDEMPOTENCY_KEY_REUSED",
            "INTERNAL_SERVER_ERROR",
            "INVALID_BODY",
            "INVALID_EMAIL_OR_PASSWORD",
            "INVALID_PASSWORD",
            "INVALID_PARAMS",
            "INVALID_QUERY",
            "INVALID_READING_RECORD_TRANSITION",
            "INVALID_TOKEN",
            "INVITATION_ALREADY_ACCEPTED",
            "INVITATION_EXPIRED",
            "INVITATION_NOT_FOUND",
            "INVITATION_REVOKED",
            "MEMBERSHIP_ALREADY_EXISTS",
            "MEMBERSHIP_NOT_ACTIVE",
            "MEMBERSHIP_NOT_BLOCKED",
            "MEMBERSHIP_NOT_FOUND",
            "MEMBERSHIP_ROLE_CONFLICT",
            "NOT_FOUND",
            "NOTES_REMOVED",
            "OWNERSHIP_TRANSFER_REQUIRED",
            "PAGE_COUNT_EXCEEDED",
            "PAGE_REACTION_ALREADY_EXISTS",
            "PAGE_REACTION_LIMIT_REACHED",
            "PAGE_REACTION_TOO_LONG",
            "PASSWORD_TOO_LONG",
            "PASSWORD_TOO_SHORT",
            "PLANNED_YEAR_OUT_OF_RANGE",
            "READING_RECORD_CONNECTED",
            "READING_GOAL_YEAR_READ_ONLY",
            "REVIEW_ALREADY_EXISTS",
            "TOKEN_EXPIRED",
            "TOO_MANY_REQUESTS",
            "UNAUTHORIZED",
            "UNSUPPORTED_MEDIA_TYPE",
            "UNPROCESSABLE_ENTITY",
            "USER_BOOK_CONNECTED",
            "USER_BOOK_LIMIT_REACHED",
            "USER_BOOK_NOT_WANT_TO_READ",
            "SERVICE_UNAVAILABLE",
            "SHARED_READING_DEADLINE",
            "SHARED_READING_DEADLINE_PASSED",
            "SHARED_READING_POLL_ALREADY_OPEN",
            "SHARED_READING_POLL_BOOK_CONFLICT",
            "SHARED_READING_POLL_CLOSED",
            "SHARED_READING_POLL_NOT_FOUND",
            "SHARED_READING_POLL_OPTION_NOT_FOUND",
            "SHARED_READING_ROUND_ACTIVE",
            "SHARED_READING_ROUND_BOOK_CONFLICT",
            "SHARED_READING_ROUND_FINALIZED",
            "SHARED_READING_ROUND_GATE_OPEN",
            "SHARED_READING_ROUND_MODE_CONFLICT",
            "SHARED_READING_ROUND_NOT_FOUND",
            "SHARED_READING_ROUND_REQUIRED",
            "SHARED_READING_ROUND_SCHEDULED",
            "USER_CLUB_LIMIT_REACHED",
        )

        internal val knownValues: Set<String>
            get() = KnownValues
    }
}

sealed interface ApiFailure {
    data class Transport(val cause: IOException) : ApiFailure
    data class InvalidRequest(val reason: String) : ApiFailure
    data class UnexpectedStatus(
        val status: Int,
        val code: ApiErrorCode?,
        val serverMessage: String?,
        val retryAfterSeconds: Long? = null,
    ) : ApiFailure

    data class UnexpectedBody(val operationId: String, val status: Int) : ApiFailure
}

sealed interface ApiResult {
    data class Success(
        val operation: OperationId,
        val status: Int,
        val body: String,
        val headers: Map<String, List<String>>,
    ) : ApiResult

    data class Failure(val failure: ApiFailure) : ApiResult
}

/** A protected binary response. The bytes are returned only after the same bearer/session
 * generation checks used by JSON calls have passed. */
data class ApiBinaryResponse(
    val bytes: ByteArray,
    val mimeType: String?,
    val headers: Map<String, List<String>>,
)

class ApiClient(
    internal val baseUrl: HttpUrl,
    private val httpClient: OkHttpClient,
    private val credentials: CredentialStore,
    val json: Json = Json {
        // Swift Decodable ignores response fields it does not model. Android must do the
        // same so an additive server response cannot sign a reader out on one platform.
        ignoreUnknownKeys = true
        explicitNulls = false
    },
) {
    /**
     * Set by the session owner once the application shell exists. The callback fires
     * only for a 401 received with the same bearer that is still current, so an old
     * request cannot sign out a newer login.
     */
    @Volatile
    var onSessionInvalidated: ((String) -> Unit)? = null

    /** Called after an authenticated mutation is fully validated and accepted. */
    @Volatile
    var onMutationSucceeded: ((OperationId) -> Unit)? = null

    suspend fun execute(
        operation: OperationId,
        pathParameters: Map<String, String> = emptyMap(),
        queryParameters: List<Pair<String, String>> = emptyList(),
        jsonBody: String? = null,
        authenticated: Boolean = true,
    ): ApiResult {
        val builtRequest = try {
            buildRequest(operation, pathParameters, queryParameters, jsonBody, authenticated)
        } catch (error: IllegalArgumentException) {
            return ApiResult.Failure(ApiFailure.InvalidRequest(error.message ?: "invalid request"))
        }

        return executeBuilt(operation, builtRequest)
    }

    /** The only multipart request in this app: one bounded Goodreads file field. */
    suspend fun executeMultipartFile(
        operation: OperationId,
        filename: String,
        mediaType: String,
        bytes: ByteArray,
        authenticated: Boolean = true,
    ): ApiResult {
        require(operation == OperationId.CREATE_LIBRARY_IMPORT) { "multipart is restricted to createLibraryImport" }
        require(filename.isNotBlank())
        require(bytes.size <= 4 * 1024 * 1024) { "library import exceeds 4 MiB" }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", filename, bytes.toRequestBody(mediaType.toMediaType()))
            .build()
        val builtRequest = try {
            buildRequest(operation, emptyMap(), emptyList(), null, authenticated, body)
        } catch (error: IllegalArgumentException) {
            return ApiResult.Failure(ApiFailure.InvalidRequest(error.message ?: "invalid request"))
        }
        return executeBuilt(operation, builtRequest)
    }

    private suspend fun executeBuilt(operation: OperationId, builtRequest: BuiltRequest): ApiResult =
        when (val network = httpClient.newCall(builtRequest.request).await()) {
            is NetworkResult.Failure -> {
                // A transport result can arrive after sign-out or a replacement
                // login. Do not turn an old request into a visible retry/error on
                // the new session.
                ensureCurrentSession(builtRequest)
                ApiResult.Failure(ApiFailure.Transport(network.error))
            }
            is NetworkResult.Value -> {
                // Check before status handling and body decoding so both late 401s
                // and late 2xx responses are discarded as cancellation.
                ensureCurrentSession(builtRequest, network.response)
                consume(operation, builtRequest, network.response)
            }
        }

    /**
     * Executes a contract-bound request without converting a binary body to UTF-8. This is used
     * for protected PageReaction media; callers cannot bypass [buildRequest] or hand an
     * unauthenticated media URL to a generic image loader.
     */
    suspend fun executeBytes(
        operation: OperationId,
        pathParameters: Map<String, String> = emptyMap(),
        queryParameters: List<Pair<String, String>> = emptyList(),
        authenticated: Boolean = true,
    ): ApiBinaryResponse {
        require(authenticated) { "protected binary responses require authentication" }
        // Reaction media was removed from the contract (API 2.5A); no binary operation remains.
        require(false) { "executeBytes has no contract-bound binary operation" }
        val builtRequest = try {
            buildRequest(operation, pathParameters, queryParameters, null, authenticated)
        } catch (error: IllegalArgumentException) {
            throw ApiCallException(ApiFailure.InvalidRequest(error.message ?: "invalid request"))
        }
        require(builtRequest.requestToken != null) { "protected binary responses require a session token" }

        val network = httpClient.newCall(builtRequest.request).await()
        val response = when (network) {
            is NetworkResult.Failure -> {
                ensureCurrentSession(builtRequest)
                throw ApiCallException(ApiFailure.Transport(network.error))
            }
            is NetworkResult.Value -> {
                ensureCurrentSession(builtRequest, network.response)
                network.response
            }
        }

        return response.use { openResponse ->
            val bytes = openResponse.readBodyBytes()
            // Reading the body can outlive a sign-out/replacement login. Fence again after the
            // potentially blocking read before any bytes are handed to the next screen.
            ensureCurrentSession(builtRequest)
            if (openResponse.code !in operation.successStatuses) {
                if (openResponse.code == 401 && builtRequest.authenticated && builtRequest.requestToken != null &&
                    credentials.read(CredentialKey.SessionToken) == builtRequest.requestToken
                ) {
                    onSessionInvalidated?.invoke(builtRequest.requestToken)
                }
                val body = bytes.toString(Charsets.UTF_8)
                val envelope = runCatching { json.decodeFromString<ApiErrorEnvelope>(body) }.getOrNull()
                throw ApiCallException(
                    ApiFailure.UnexpectedStatus(
                        status = openResponse.code,
                        code = envelope?.code?.let(::ApiErrorCode),
                        serverMessage = envelope?.message,
                        retryAfterSeconds = openResponse.header("Retry-After")?.toLongOrNull(),
                    )
                )
            }

            if (operation.expectsEmptyBody && bytes.isNotEmpty()) {
                throw ApiCallException(ApiFailure.UnexpectedBody(operation.wireName, openResponse.code))
            }
            if (bytes.isEmpty()) {
                throw ApiCallException(ApiFailure.UnexpectedBody(operation.wireName, openResponse.code))
            }

            val rotatedToken = openResponse.header("set-auth-token")?.takeIf(String::isNotBlank)
            if (rotatedToken != null &&
                (!builtRequest.authenticated || credentials.read(CredentialKey.SessionToken) == builtRequest.requestToken)
            ) {
                credentials.write(CredentialKey.SessionToken, rotatedToken)
            }
            if (builtRequest.authenticated && operation.method != HttpMethod.GET) {
                onMutationSucceeded?.invoke(operation)
            }

            ApiBinaryResponse(
                bytes = bytes,
                mimeType = openResponse.header("Content-Type")?.substringBefore(';')?.trim(),
                headers = openResponse.headers.toMultimap(),
            )
        }
    }

    private data class BuiltRequest(
        val request: Request,
        val requestToken: String?,
        val authenticated: Boolean,
    )

    private fun buildRequest(
        operation: OperationId,
        pathParameters: Map<String, String>,
        queryParameters: List<Pair<String, String>>,
        jsonBody: String?,
        authenticated: Boolean,
        bodyOverride: RequestBody? = null,
    ): BuiltRequest {
        val expectedParameters = Placeholder.findAll(operation.pathTemplate)
            .map { match -> match.groupValues[1] }
            .toSet()
        require(pathParameters.keys == expectedParameters) {
            "${operation.wireName} requires path parameters $expectedParameters"
        }

        val urlBuilder = baseUrl.newBuilder()
        operation.pathTemplate.trim('/').split('/').forEach { segment ->
            val placeholder = WholePlaceholder.matchEntire(segment)?.groupValues?.get(1)
            urlBuilder.addPathSegment(placeholder?.let(pathParameters::getValue) ?: segment)
        }
        queryParameters.forEach { (name, value) -> urlBuilder.addQueryParameter(name, value) }

        val requestBuilder = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", JsonMediaType.toString())

        val requestToken = if (authenticated) {
            credentials.read(CredentialKey.SessionToken)?.takeIf(String::isNotBlank)
        } else {
            null
        }
        requestToken?.let { token ->
                requestBuilder.header("Authorization", "Bearer $token")
        }

        require(jsonBody == null || bodyOverride == null) { "request cannot have two bodies" }
        val body = bodyOverride ?: jsonBody?.toRequestBody(JsonMediaType)
        val emptyBody = ByteArray(0).toRequestBody(null)
        when (operation.method) {
            HttpMethod.GET -> requestBuilder.get()
            HttpMethod.POST -> requestBuilder.post(body ?: emptyBody)
            HttpMethod.PATCH -> requestBuilder.patch(body ?: emptyBody)
            HttpMethod.PUT -> requestBuilder.put(body ?: emptyBody)
            HttpMethod.DELETE -> if (body == null) requestBuilder.delete() else requestBuilder.delete(body)
        }

        return BuiltRequest(
            request = requestBuilder.build(),
            requestToken = requestToken,
            authenticated = authenticated,
        )
    }

    /**
     * OkHttp resumes [await] on the caller's dispatcher (Main for the view model), but a body
     * larger than the first socket read is still streaming. Reading it there throws
     * NetworkOnMainThreadException, so every body read is moved to [Dispatchers.IO].
     */
    private suspend fun Response.readBodyBytes(): ByteArray = withContext(Dispatchers.IO) { body.bytes() }

    private suspend fun consume(operation: OperationId, request: BuiltRequest, response: Response): ApiResult = response.use {
        val bytes = response.readBodyBytes()
        // The read can outlive a sign-out/replacement login; fence again before any status
        // handling, credential rotation, mutation callback or payload hand-off.
        ensureCurrentSession(request)
        val body = bytes.toString(Charsets.UTF_8)
        if (response.code !in operation.successStatuses) {
            if (response.code == 401 && request.authenticated && request.requestToken != null &&
                credentials.read(CredentialKey.SessionToken) == request.requestToken
            ) {
                onSessionInvalidated?.invoke(request.requestToken)
            }
            val envelope = runCatching { json.decodeFromString<ApiErrorEnvelope>(body) }.getOrNull()
            return ApiResult.Failure(
                ApiFailure.UnexpectedStatus(
                    status = response.code,
                    code = envelope?.code?.let(::ApiErrorCode),
                    serverMessage = envelope?.message,
                    retryAfterSeconds = response.header("Retry-After")?.toLongOrNull(),
                )
            )
        }

        // Rotate credentials only after the operation-specific status succeeds. For an
        // authenticated request, also require the request's bearer to still be current;
        // a late response from a signed-out/replaced session must never resurrect the old
        // session or overwrite a newer sign-in. Unauthenticated sign-in responses may
        // establish the first session because they intentionally had no bearer.
        val rotatedToken = response.header("set-auth-token")?.takeIf(String::isNotBlank)
        if (rotatedToken != null &&
            (!request.authenticated || credentials.read(CredentialKey.SessionToken) == request.requestToken)
        ) {
            credentials.write(CredentialKey.SessionToken, rotatedToken)
        }

        if (operation.expectsEmptyBody && bytes.isNotEmpty()) {
            return ApiResult.Failure(ApiFailure.UnexpectedBody(operation.wireName, response.code))
        }

        if (request.authenticated && operation.method != HttpMethod.GET) {
            onMutationSucceeded?.invoke(operation)
        }

        ApiResult.Success(
            operation = operation,
            status = response.code,
            body = body,
            headers = response.headers.toMultimap(),
        )
    }

    private fun ensureCurrentSession(request: BuiltRequest, response: Response? = null) {
        if (request.authenticated && request.requestToken != null &&
            credentials.read(CredentialKey.SessionToken) != request.requestToken
        ) {
            response?.close()
            throw CancellationException("authenticated response belongs to an ended session")
        }
    }

    private sealed interface NetworkResult {
        data class Value(val response: Response) : NetworkResult
        data class Failure(val error: IOException) : NetworkResult
    }

    private suspend fun Call.await(): NetworkResult = suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resume(NetworkResult.Failure(e))
                }

                override fun onResponse(call: Call, response: Response) {
                    if (continuation.isActive) {
                        continuation.resume(NetworkResult.Value(response))
                    } else {
                        response.close()
                    }
                }
            }
        )
    }

    private companion object {
        val JsonMediaType = "application/json".toMediaType()
        val Placeholder = Regex("\\{([^}]+)\\}")
        val WholePlaceholder = Regex("^\\{([^}]+)\\}$")
    }
}
