package com.bookclub.app.feature.auth

import androidx.compose.runtime.Composable
import com.bookclub.app.app.AuthFormState
import com.bookclub.app.ui.components.BookclubNotice

@Composable
internal fun FormNotice(form: AuthFormState) {
    if (form.message != null && form.invalidField == null) {
        BookclubNotice(form.message, form.messageIsError)
    }
}
