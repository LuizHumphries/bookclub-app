package com.bookclub.app.feature.account

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Sheet body: emits into the [AccountSheet] column. */
@Composable
internal fun ChangePasswordSheet(
    account: AccountUiState,
    email: String,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Text(copy.text("changePasswordTitle", language), style = BookclubThemeValues.type.headlineMedium)
    Text(
        copy.text(
            "changePasswordBody",
            language,
            parameters = mapOf("email" to email),
        ),
        style = BookclubThemeValues.type.bodyMedium,
    )
    account.resetMessage?.let { BookclubNotice(it, account.resetFailed) }
    BookclubButton(
        copy.text("changePasswordSend", language),
        actions.sendAccountPasswordReset,
        isLoading = account.isSendingResetLink,
        modifier = Modifier.testTag("account.change-password.submit"),
    )
}
