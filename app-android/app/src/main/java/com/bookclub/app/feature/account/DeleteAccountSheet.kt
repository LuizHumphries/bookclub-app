package com.bookclub.app.feature.account

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Sheet body: emits into the [AccountSheet] column. */
@Composable
internal fun DeleteAccountSheet(
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            copy.text("deleteConfirmTitle", language),
            style = BookclubThemeValues.type.headlineMedium,
            color = BookclubThemeValues.colors.onSurface,
        )
        Text(
            copy.text("deleteConfirmBody", language),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
    BookclubField(
        label = copy.text("currentPasswordLabel", language),
        value = account.deletePassword,
        onValueChange = actions.updateDeletePassword,
        errorMessage = account.deleteError,
        modifier = Modifier.testTag("account.delete.password"),
        secure = true,
        revealed = account.deletePasswordVisible,
        onToggleVisibility = actions.toggleDeletePasswordVisibility,
        revealLabel = copy.text("showPassword", language),
        hideLabel = copy.text("hidePassword", language),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
    )
    AccountSheetActions(copy, language, actions, "account.delete.cancel") {
        BookclubButton(
            copy.text("deleteConfirmAction", language),
            actions.confirmDeleteAccount,
            variant = BookclubButtonVariant.Danger,
            isLoading = account.isDeleting,
            modifier = Modifier.testTag("account.delete.confirm"),
        )
    }
}
