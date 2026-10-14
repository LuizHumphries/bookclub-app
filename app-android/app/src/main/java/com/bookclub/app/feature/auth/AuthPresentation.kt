package com.bookclub.app.feature.auth

import com.bookclub.app.app.AccountField
import com.bookclub.app.app.AuthFormState

internal fun AuthFormState.errorFor(field: AccountField): String? =
    message.takeIf { invalidField == field }
