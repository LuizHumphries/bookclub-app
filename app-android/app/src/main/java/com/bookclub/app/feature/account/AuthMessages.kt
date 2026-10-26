package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthFailure
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.userbook.*

/** Maps authentication failures to product copy; shared by the account controllers. */
internal class AuthMessages(
    private val copy: ProductCopy,
) {

    internal fun authMessage(failure: AuthFailure, language: ProductLanguage): String = when (failure) {
        is AuthFailure.Api -> apiMessage(failure.failure, language)
        AuthFailure.InvalidResponse -> copy.text("authRequestFailed", language)
        AuthFailure.MissingSessionToken -> copy.text("sessionTokenMissing", language)
    }

    internal fun apiMessage(failure: ApiFailure, language: ProductLanguage): String {
        if (failure is ApiFailure.UnexpectedStatus) {
            return copy.apiErrorMessage(
                code = failure.code?.rawValue,
                language = language,
                fallback = copy.text("authRequestFailed", language),
            )
        }
        return copy.text("authRequestFailed", language)
    }

    internal fun verificationApiMessage(failure: ApiFailure, language: ProductLanguage): String {
        return authLinkApiMessage(failure, language)
    }

    internal fun authLinkApiMessage(failure: ApiFailure, language: ProductLanguage): String {
        if (failure is ApiFailure.Transport) return copy.text("authLinkConnectivityFailure", language)
        if (failure is ApiFailure.UnexpectedStatus) {
            return when (failure.code?.rawValue) {
                "TOKEN_EXPIRED" -> copy.text("verificationLinkExpired", language)
                "INVALID_TOKEN" -> copy.text("verificationLinkMalformed", language)
                else -> apiMessage(failure, language)
            }
        }
        return apiMessage(failure, language)
    }

    internal fun resetPasswordAuthLinkMessage(
        failure: ApiFailure,
        language: ProductLanguage,
    ): String {
        if (failure is ApiFailure.Transport) return copy.text("authLinkConnectivityFailure", language)
        if (failure is ApiFailure.UnexpectedStatus) {
            return when (failure.code?.rawValue) {
                "TOKEN_EXPIRED" -> copy.text("resetPasswordLinkExpired", language)
                "INVALID_TOKEN" -> copy.text("resetPasswordLinkMalformed", language)
                else -> apiMessage(failure, language)
            }
        }
        return apiMessage(failure, language)
    }
}
