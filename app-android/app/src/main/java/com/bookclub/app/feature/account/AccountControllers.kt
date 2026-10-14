package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.settings.ProfileImageStore
import kotlinx.coroutines.Job

/** Composition root for the account and auth controllers; no controller calls another one. */
internal class AccountControllers(
    store: SessionStore,
    repository: AuthRepository,
    copy: ProductCopy,
    profileImages: ProfileImageStore,
    host: AccountHost,
) {
    val authMessages = AuthMessages(copy)
    val authForm = AuthFormWriter(store)
    val profile = AccountController(store, repository, copy, profileImages, authMessages, host)
    val verification = AccountVerificationController(store, repository, copy, authMessages, authForm)
    val auth = AuthController(store, repository, copy, authMessages, authForm, host)

    var resendCooldownJob: Job? by verification::resendCooldownJob
    var authScreenGeneration: Int by authForm::authScreenGeneration
    var passwordResetRequestInFlight: Boolean by authForm::passwordResetRequestInFlight
}
