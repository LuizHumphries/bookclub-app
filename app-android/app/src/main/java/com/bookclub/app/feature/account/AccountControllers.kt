package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthRepository
import com.bookclub.app.core.copy.ProductCopy
import kotlinx.coroutines.Job

/** Composition root for the remaining signed-out authentication flows. */
internal class AccountControllers(
    store: SessionStore,
    repository: AuthRepository,
    copy: ProductCopy,
    host: AccountHost,
) {
    val authMessages = AuthMessages(copy)
    val authForm = AuthFormWriter(store)
    val verification = AccountVerificationController(store, repository, copy, authMessages, authForm)
    val auth = AuthController(store, repository, copy, authMessages, authForm, host)

    var resendCooldownJob: Job? by verification::resendCooldownJob
    var authScreenGeneration: Int by authForm::authScreenGeneration
    var passwordResetRequestInFlight: Boolean by authForm::passwordResetRequestInFlight
}
