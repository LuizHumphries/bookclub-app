package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.network.ApiResult
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.core.settings.ProfileImageException
import com.bookclub.app.core.settings.ProfileImageStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Profile name and image, password change and account deletion. */
internal class AccountController(
    store: SessionStore,
    private val repository: AuthRepository,
    private val copy: ProductCopy,
    private val profileImages: ProfileImageStore,
    private val authMessages: AuthMessages,
    host: AccountHost,
) : AccountHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope
    private val updateAccountState = store::updateAccountState

    fun startNameEdit() {
        val user = (mutableState.value.session as? SessionState.Authenticated)?.user ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isEditingName = true,
                        draftName = user.name.orEmpty(),
                        profileError = null,
                    ),
                    sheet = ProductSheet.EditName,
                )
            )
        }
    }

    fun updateDraftName(value: String) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(draftName = value, profileError = null)
                )
            )
        }
    }

    fun saveName() {
        val name = mutableState.value.product.account.draftName.trim()
        if (name.isEmpty()) {
            updateAccountState { it.copy(profileError = copy.text("enterName", mutableState.value.language)) }
            return
        }
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.updateName(name)) {
                is AuthResult.Authenticated -> {
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    isEditingName = false,
                                    draftName = "",
                                    profileError = null,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                                toast = copy.text("savedToast", current.language),
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessages.authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    fun selectProfileImage(data: ByteArray) {
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            val normalized = sessionRunCatching {
                withContext(Dispatchers.Default) { profileImages.portableReference(data) }
            }
            if (normalized.isFailure) {
                val key = if ((normalized.exceptionOrNull() as? ProfileImageException)?.message == "tooLarge") {
                    "photoTooLarge"
                } else {
                    "photoFailed"
                }
                updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = copy.text(key, mutableState.value.language),
                    )
                }
                return@launch
            }

            when (val result = repository.updateImage(normalized.getOrThrow())) {
                is AuthResult.Authenticated -> {
                    val path = sessionRunCatching {
                        withContext(Dispatchers.IO) { profileImages.storeThumbnail(data) }
                    }.getOrNull()
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    profileError = if (path == null) copy.text("photoFailed", current.language) else null,
                                    localImagePath = path ?: current.product.account.localImagePath,
                                ),
                                toast = if (path != null) copy.text("savedToast", current.language) else current.product.toast,
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessages.authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    fun removeProfileImage() {
        updateAccountState { it.copy(isUpdatingProfile = true, profileError = null) }
        viewModelScope.launch {
            when (val result = repository.updateImage(null)) {
                is AuthResult.Authenticated -> {
                    withContext(Dispatchers.IO) { profileImages.clear() }
                    installAuthenticatedUser(result.user)
                    mutableState.update { current ->
                        current.copy(
                            product = current.product.copy(
                                account = current.product.account.copy(
                                    isUpdatingProfile = false,
                                    localImagePath = null,
                                ),
                                toast = copy.text("savedToast", current.language),
                            )
                        )
                    }
                }
                is AuthResult.Failure -> updateAccountState {
                    it.copy(
                        isUpdatingProfile = false,
                        profileError = authMessages.authMessage(result.reason, mutableState.value.language),
                    )
                }
                AuthResult.SignedOut -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }

    fun startPasswordChange() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isChangingPassword = true,
                        resetMessage = null,
                        resetFailed = false,
                    ),
                    sheet = ProductSheet.ChangePassword,
                )
            )
        }
    }

    fun sendAccountPasswordReset() {
        val email = (mutableState.value.session as? SessionState.Authenticated)?.user?.email.orEmpty()
        if (email.isBlank()) return
        updateAccountState { it.copy(isSendingResetLink = true, resetMessage = null) }
        viewModelScope.launch {
            val result = repository.requestPasswordReset(email)
            updateAccountState {
                it.copy(
                    isSendingResetLink = false,
                    resetMessage = if (result is ApiResult.Success) {
                        copy.text("changePasswordSent", mutableState.value.language)
                    } else {
                        authMessages.apiMessage((result as ApiResult.Failure).failure, mutableState.value.language)
                    },
                    resetFailed = result is ApiResult.Failure,
                )
            }
        }
    }

    fun startDeleteAccount() {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    account = current.product.account.copy(
                        isConfirmingDelete = true,
                        deletePassword = "",
                        deleteError = null,
                    ),
                    sheet = ProductSheet.DeleteAccount,
                )
            )
        }
    }

    fun updateDeletePassword(value: String) {
        updateAccountState { it.copy(deletePassword = value, deleteError = null) }
    }

    fun toggleDeletePasswordVisibility() {
        updateAccountState { it.copy(deletePasswordVisible = !it.deletePasswordVisible) }
    }

    fun confirmDeleteAccount() {
        val password = mutableState.value.product.account.deletePassword
        if (password.isEmpty()) {
            updateAccountState {
                it.copy(deleteError = copy.text("enterPassword", mutableState.value.language))
            }
            return
        }
        updateAccountState { it.copy(isDeleting = true, deleteError = null) }
        viewModelScope.launch {
            when (val result = repository.deleteAccount(password)) {
                AuthResult.SignedOut -> applyAuthResult(result)
                is AuthResult.Failure -> updateAccountState {
                    val code = (result.reason as? AuthFailure.Api)
                        ?.failure
                        .let { failure -> (failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue }
                    val messageKey = when (code) {
                        "INVALID_PASSWORD", "INVALID_EMAIL_OR_PASSWORD" -> "deleteWrongPassword"
                        "CLUB_OWNERSHIP_TRANSFER_REQUIRED", "OWNERSHIP_TRANSFER_REQUIRED" -> "deleteOwnsClub"
                        else -> null
                    }
                    it.copy(
                        isDeleting = false,
                        deleteError = messageKey?.let { key -> copy.text(key, mutableState.value.language) }
                            ?: authMessages.authMessage(result.reason, mutableState.value.language),
                    )
                }
                is AuthResult.Authenticated -> Unit
                AuthResult.SignupAccepted -> Unit
            }
        }
    }
}
