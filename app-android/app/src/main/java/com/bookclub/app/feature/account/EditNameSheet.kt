package com.bookclub.app.feature.account

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.theme.BookclubThemeValues

/** Sheet body: emits into the [AccountSheet] column. */
@Composable
internal fun EditNameSheet(
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    Text(copy.text("editName", language), style = BookclubThemeValues.type.headlineMedium, color = BookclubThemeValues.colors.onSurface)
    BookclubField(
        label = copy.text("nameLabel", language),
        placeholder = copy.text("namePlaceholder", language),
        value = account.draftName,
        onValueChange = actions.updateDraftName,
        errorMessage = account.profileError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
    )
    AccountSheetActions(copy, language, actions, "account.sheet.cancel") {
        BookclubButton(
            copy.text("saveChanges", language),
            actions.saveName,
            isLoading = account.isUpdatingProfile,
        )
    }
}
