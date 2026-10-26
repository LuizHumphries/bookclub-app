package com.bookclub.app.feature.account

import com.bookclub.app.app.*
import com.bookclub.app.core.auth.AuthResult
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.feature.library.models.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.feature.clubs.services.contract.*
import com.bookclub.app.core.product.userbook.*

internal interface AccountHost {
    fun applyAuthResult(
        result: AuthResult,
        signedOutRoute: AppRoute = AppRoute.AccountLanding,
        signedOutForm: AuthFormState = AuthFormState(),
    )
    fun installAuthenticatedUser(user: AuthUser)

}
