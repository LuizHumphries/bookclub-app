package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.userbook.*
import kotlinx.coroutines.flow.update

/** Writes the shared sign-in/sign-up form state and owns the auth screen fences. */
internal class AuthFormWriter(
    store: SessionStore,
) {
    private val mutableState = store.mutableState

    internal fun fail(field: AccountField, message: String) {
        mutableState.update { current ->
            current.copy(
                session = if (current.session is SessionState.Restoring) SessionState.SignedOut else current.session,
                form = current.form.copy(
                    invalidField = field,
                    message = message,
                    messageIsError = true,
                    isSubmitting = false,
                ),
            )
        }
    }

    internal fun setSubmitting(value: Boolean) {
        mutableState.update { current ->
            current.copy(form = current.form.copy(isSubmitting = value, message = null))
        }
    }

    internal fun beginSubmission(): Boolean {
        var accepted = false
        mutableState.update { current ->
            if (current.form.isSubmitting) {
                current
            } else {
                accepted = true
                current.copy(form = current.form.copy(isSubmitting = true, message = null))
            }
        }
        return accepted
    }

    internal fun updateField(
        field: AccountField,
        transform: AuthFormState.() -> AuthFormState,
    ) {
        mutableState.update { current ->
            val updated = current.form.transform()
            current.copy(
                form = if (current.form.invalidField == field) updated.clearFeedback() else updated
            )
        }
    }

    internal fun validEmail(value: String): Boolean {
        val normalized = value.trim()
        return '@' in normalized && '.' in normalized && ' ' !in normalized
    }

    internal var authScreenGeneration = 0

    internal var passwordResetRequestInFlight = false

    internal fun AuthFormState.clearFeedback(): AuthFormState = copy(
        invalidField = null,
        message = null,
        messageIsError = true,
    )
}
