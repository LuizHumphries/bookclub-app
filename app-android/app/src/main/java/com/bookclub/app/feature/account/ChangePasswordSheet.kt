package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.bookclub.app.ui.theme.BookclubSpace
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
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            copy.text("changePasswordTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text(
                "changePasswordBody",
                language,
                parameters = mapOf("email" to email),
            ),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
    account.resetMessage?.let { BookclubNotice(it, account.resetFailed) }
    AccountSheetActions(copy, language, actions, "account.change-password.cancel") {
        BookclubButton(
            copy.text("changePasswordSend", language),
            actions.sendAccountPasswordReset,
            isLoading = account.isSendingResetLink,
            modifier = Modifier.testTag("account.change-password.submit"),
        )
    }
}
