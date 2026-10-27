package com.bookclub.app.feature.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.auth.AvatarPresetUpdate
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Owns account/profile/export lifetimes. AuthService remains the only session access boundary. */
internal class AccountTabViewModel(
    private val authService: AuthService? = null,
    accountExportService: AccountExportServicing? = null,
    private val copy: ProductCopy,
    private val scope: CoroutineScope,
) {
    private data class PendingAccountExportAttempt(val mutationID: String, val format: String, val previousRequestID: String?)
    private val accountExportService = accountExportService ?: authService?.let { AccountExportService(it.apiClient) }
    private var accountExportSessionGeneration: Long? = null
    private var accountExportOperationGeneration = 0L
    private var pendingAccountExportAttempt: PendingAccountExportAttempt? = null
    private var epoch = 0L
    private val jobs = mutableSetOf<Job>()

    var isSigningOut by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var accountExportRequest by mutableStateOf<AccountExportRequest?>(null)
        private set
    var isLoadingAccountExport by mutableStateOf(false)
        private set
    var isRequestingAccountExport by mutableStateOf(false)
        private set
    var accountExportErrorMessage by mutableStateOf<String?>(null)
        private set
    var needsAccountExportStatusRefresh by mutableStateOf(true)
        private set
    var isChangingPassword by mutableStateOf(false)
        private set
    var isSendingResetLink by mutableStateOf(false)
        private set
    var resetLinkMessage by mutableStateOf<String?>(null)
        private set
    var resetLinkFailed by mutableStateOf(false)
        private set
    var isSendingVerification by mutableStateOf(false)
        private set
    var verificationMessage by mutableStateOf<String?>(null)
        private set
    var isEditingName by mutableStateOf(false)
        private set
    var draftName by mutableStateOf("")
    var isUpdatingProfile by mutableStateOf(false)
        private set
    var profileErrorMessage by mutableStateOf<String?>(null)
        private set
    var isConfirmingEmail by mutableStateOf(false)
        private set
    var emailConfirmationMessage by mutableStateOf<String?>(null)
        private set
    var emailConfirmationSucceeded by mutableStateOf(false)
        private set
    var isConfirmingDelete by mutableStateOf(false)
        private set
    var deletePassword by mutableStateOf("")
    var isDeletePasswordRevealed by mutableStateOf(false)
    var isDeleting by mutableStateOf(false)
        private set
    var deleteErrorMessage by mutableStateOf<String?>(null)
        private set

    suspend fun loadAccountExportStatus(language: ProductLanguage = ProductLanguage.EnglishUS) {
        val service = accountExportService ?: return
        val session = authService?.sessionGeneration
        prepareAccountExportSession(session)
        if (authService?.currentUser == null || isLoadingAccountExport || isRequestingAccountExport) return
        val operation = ++accountExportOperationGeneration
        isLoadingAccountExport = true; accountExportErrorMessage = null
        try {
            val request = service.getStatus()
            if (isCurrentAccountExportOperation(operation, session)) publishAccountExportStatus(request, language)
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) {
            if (!isCurrentAccountExportOperation(operation, session)) return
            needsAccountExportStatusRefresh = true
            accountExportErrorMessage = text(if (pendingAccountExportAttempt == null) "accountExportStatusUnavailable" else "accountExportRequestFailed", language)
        } finally { if (isCurrentAccountExportOperation(operation, session)) isLoadingAccountExport = false }
    }

    fun requestAccountExport(format: String, language: ProductLanguage = ProductLanguage.EnglishUS) {
        val service = accountExportService ?: return
        val session = authService?.sessionGeneration
        prepareAccountExportSession(session)
        if (authService?.currentUser?.emailVerified != true || isRequestingAccountExport || pendingAccountExportAttempt != null ||
            needsAccountExportStatusRefresh || accountExportRequest?.status?.let { it !in setOf("sent", "failed", "delivery_unknown") } == true ||
            accountExportRequest?.nextAllowedDate?.isAfter(Instant.now()) == true) return
        val attempt = PendingAccountExportAttempt(UUID.randomUUID().toString(), format, accountExportRequest?.id)
        pendingAccountExportAttempt = attempt
        val operation = ++accountExportOperationGeneration
        isLoadingAccountExport = false; isRequestingAccountExport = true; accountExportErrorMessage = null
        needsAccountExportStatusRefresh = false
        launch {
            try {
                val request = service.request(attempt.format, attempt.mutationID)
                if (!isCurrentAccountExportOperation(operation, session)) return@launch
                if (request != null) publishAccountExportStatus(request, language)
                else reconcileAccountExportAttempt(attempt, service, language, operation, session)
            } catch (error: CancellationException) { throw error
            } catch (_: Throwable) {
                if (isCurrentAccountExportOperation(operation, session)) reconcileAccountExportAttempt(attempt, service, language, operation, session)
            } finally { if (isCurrentAccountExportOperation(operation, session)) isRequestingAccountExport = false }
        }
    }

    private suspend fun reconcileAccountExportAttempt(attempt: PendingAccountExportAttempt, service: AccountExportServicing, language: ProductLanguage, operation: Long, session: Long?) {
        try {
            val request = service.getStatus()
            if (!isCurrentAccountExportOperation(operation, session)) return
            publishAccountExportStatus(request, language)
            accountExportErrorMessage = if (request?.id == attempt.previousRequestID) text("accountExportRequestFailed", language) else null
        } catch (error: CancellationException) { throw error
        } catch (_: Throwable) {
            if (!isCurrentAccountExportOperation(operation, session)) return
            needsAccountExportStatusRefresh = true
            accountExportErrorMessage = text("accountExportRequestFailed", language)
        }
    }

    private fun publishAccountExportStatus(request: AccountExportRequest?, language: ProductLanguage) {
        val attempt = pendingAccountExportAttempt
        pendingAccountExportAttempt = null; accountExportRequest = request
        needsAccountExportStatusRefresh = request?.status?.let { it !in setOf("sent", "failed", "delivery_unknown") } ?: false
        accountExportErrorMessage = if (attempt != null && request?.id == attempt.previousRequestID) text("accountExportRequestFailed", language) else null
    }

    private fun prepareAccountExportSession(generation: Long?) {
        if (accountExportSessionGeneration == generation) return
        accountExportSessionGeneration = generation; accountExportOperationGeneration++
        pendingAccountExportAttempt = null; accountExportRequest = null
        isLoadingAccountExport = false; isRequestingAccountExport = false
        accountExportErrorMessage = null; needsAccountExportStatusRefresh = true
    }
    private fun isCurrentAccountExportOperation(operation: Long, session: Long?) =
        authService?.sessionGeneration == session && accountExportOperationGeneration == operation

    suspend fun signOut(language: ProductLanguage = ProductLanguage.EnglishUS, beforeSignOut: (suspend (String, Long) -> Boolean)? = null) {
        val service = authService ?: run { errorMessage = text("authRequestFailed", language); return }
        val accountID = service.currentUser?.id ?: return
        val generation = service.sessionGeneration ?: return
        if (isSigningOut) return
        isSigningOut = true; errorMessage = null
        try {
            if (beforeSignOut != null && !beforeSignOut(accountID, generation)) return
            if (service.currentUser?.id != accountID || service.sessionGeneration != generation) return
            service.signOut(expectedGeneration = generation)
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) { errorMessage = message(error, language)
        } finally { isSigningOut = false }
    }

    fun sendVerificationEmail(language: ProductLanguage = ProductLanguage.EnglishUS) {
        val service = authService ?: run { verificationMessage = text("authRequestFailed", language); return }
        val captured = capture()
        isSendingVerification = true; verificationMessage = null
        launch {
            try {
                service.requestEmailVerification()
                if (current(captured)) verificationMessage = text("verifyEmailSent", language)
            } catch (error: CancellationException) { throw error
            } catch (error: Throwable) { if (current(captured)) verificationMessage = message(error, language)
            } finally { if (current(captured)) isSendingVerification = false }
        }
    }
    fun startPasswordChange() { resetLinkMessage = null; resetLinkFailed = false; errorMessage = null; isChangingPassword = true }
    fun cancelPasswordChange() { isChangingPassword = false; resetLinkMessage = null; resetLinkFailed = false }
    suspend fun sendPasswordResetLink(email: String, language: ProductLanguage = ProductLanguage.EnglishUS) {
        val service = authService
        if (service == null || email.isEmpty()) { resetLinkMessage = text("authRequestFailed", language); resetLinkFailed = true; return }
        val captured = capture()
        isSendingResetLink = true; resetLinkMessage = null; resetLinkFailed = false
        try {
            service.requestPasswordReset(email)
            if (current(captured)) resetLinkMessage = text("changePasswordSent", language)
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) { if (current(captured)) { resetLinkMessage = message(error, language); resetLinkFailed = true }
        } finally { if (current(captured)) isSendingResetLink = false }
    }
    fun startNameEdit(currentName: String) { draftName = currentName; profileErrorMessage = null; isEditingName = true }
    fun cancelNameEdit() { isEditingName = false; draftName = ""; profileErrorMessage = null }
    suspend fun saveName(language: ProductLanguage = ProductLanguage.EnglishUS): Boolean {
        val name = draftName.trim()
        if (name.isEmpty()) { profileErrorMessage = text("enterName", language); return false }
        val service = authService ?: run { profileErrorMessage = text("authRequestFailed", language); return false }
        return updateProfile(language) { service.updateAccount(name = name); isEditingName = false; draftName = "" }
    }
    suspend fun saveAvatarPreset(preset: String?, language: ProductLanguage = ProductLanguage.EnglishUS): Boolean {
        val service = authService ?: run { profileErrorMessage = text("authRequestFailed", language); return false }
        return updateProfile(language) { service.updateAccount(avatarPreset = AvatarPresetUpdate(preset)) }
    }
    private suspend fun updateProfile(language: ProductLanguage, update: suspend () -> Unit): Boolean {
        val captured = capture()
        isUpdatingProfile = true; profileErrorMessage = null
        return try {
            update(); current(captured)
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) {
            if (current(captured)) profileErrorMessage = message(error, language, "profileUpdateFailed")
            false
        } finally { if (current(captured)) isUpdatingProfile = false }
    }
    suspend fun confirmEmailVerification(token: String, language: ProductLanguage = ProductLanguage.EnglishUS) {
        val service = authService ?: run { emailConfirmationMessage = text("authRequestFailed", language); emailConfirmationSucceeded = false; return }
        val captured = capture()
        isConfirmingEmail = true; emailConfirmationMessage = null; emailConfirmationSucceeded = false
        try {
            service.confirmEmailVerification(token)
            if (!current(captured)) return
            emailConfirmationSucceeded = true; emailConfirmationMessage = text("verificationConfirmedBody", language)
            if (service.isAuthenticated) try { service.refreshCurrentUser() } catch (error: CancellationException) { throw error } catch (_: Throwable) { }
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) {
            if (current(captured)) emailConfirmationMessage = if (code(error) in setOf("INVALID_TOKEN", "TOKEN_EXPIRED")) text("verificationLinkExpired", language) else message(error, language)
        } finally { if (current(captured)) isConfirmingEmail = false }
    }
    fun resetConfirmationState() { isConfirmingEmail = false; emailConfirmationMessage = null; emailConfirmationSucceeded = false }
    fun startDelete() { deletePassword = ""; isDeletePasswordRevealed = false; deleteErrorMessage = null; errorMessage = null; isConfirmingDelete = true }
    fun cancelDelete() { isConfirmingDelete = false; deletePassword = ""; isDeletePasswordRevealed = false; deleteErrorMessage = null }
    suspend fun deleteAccount(language: ProductLanguage = ProductLanguage.EnglishUS) {
        if (deletePassword.isEmpty()) { deleteErrorMessage = text("enterPassword", language); return }
        val service = authService ?: run { deleteErrorMessage = text("authRequestFailed", language); return }
        val captured = capture()
        isDeleting = true; deleteErrorMessage = null
        try {
            service.deleteAccount(deletePassword)
            if (epoch == captured.first) { deletePassword = ""; isConfirmingDelete = false }
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) {
            if (current(captured)) deleteErrorMessage = when (code(error)) {
                "INVALID_PASSWORD", "INVALID_EMAIL_OR_PASSWORD" -> text("deleteWrongPassword", language)
                "OWNERSHIP_TRANSFER_REQUIRED", "CLUB_OWNERSHIP_TRANSFER_REQUIRED" -> text("deleteOwnsClub", language)
                else -> message(error, language)
            }
        } finally { if (epoch == captured.first) isDeleting = false }
    }
    fun deletePasswordDidChange() { deleteErrorMessage = null }

    fun clearForSessionLoss() {
        epoch++; accountExportOperationGeneration++
        jobs.toList().forEach(Job::cancel); jobs.clear()
        accountExportSessionGeneration = null; pendingAccountExportAttempt = null
        isSigningOut = false; errorMessage = null; accountExportRequest = null
        isLoadingAccountExport = false; isRequestingAccountExport = false; accountExportErrorMessage = null; needsAccountExportStatusRefresh = true
        cancelNameEdit(); isUpdatingProfile = false; cancelPasswordChange(); isSendingResetLink = false
        isSendingVerification = false; verificationMessage = null; resetConfirmationState(); cancelDelete(); isDeleting = false
    }
    private fun capture() = epoch to authService?.sessionGeneration
    private fun current(value: Pair<Long, Long?>) = epoch == value.first && authService?.sessionGeneration == value.second
    private fun text(key: String, language: ProductLanguage) = copy.text(key, language)
    private fun code(error: Throwable) = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
    private fun message(error: Throwable, language: ProductLanguage, fallback: String = "authRequestFailed") =
        copy.apiErrorMessage(code(error), language, copy.text(fallback, language))
    private fun launch(work: suspend () -> Unit) {
        val job = scope.launch { work() }
        jobs += job
        job.invokeOnCompletion { jobs.remove(job) }
    }
}
