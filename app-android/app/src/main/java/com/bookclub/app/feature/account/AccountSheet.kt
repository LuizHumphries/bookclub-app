package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun AccountSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    user: AuthUser,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val account = state.product.account
    val language = state.language
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(BookclubSpace.containerMargin),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
    ) {
        when (sheet) {
            ProductSheet.EditName -> {
                Text(copy.text("editName", language), style = BookclubThemeValues.type.headlineMedium)
                BookclubField(
                    label = copy.text("nameLabel", language),
                    placeholder = copy.text("namePlaceholder", language),
                    value = account.draftName,
                    onValueChange = actions.updateDraftName,
                    errorMessage = account.profileError,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Done),
                )
                BookclubButton(
                    copy.text("saveChanges", language),
                    actions.saveName,
                    isLoading = account.isUpdatingProfile,
                )
            }
            ProductSheet.ChangePassword -> {
                Text(copy.text("changePasswordTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(
                    copy.text(
                        "changePasswordBody",
                        language,
                        parameters = mapOf("email" to user.email.orEmpty()),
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
            ProductSheet.DeleteAccount -> {
                Text(copy.text("deleteConfirmTitle", language), style = BookclubThemeValues.type.headlineMedium)
                Text(copy.text("deleteConfirmBody", language), style = BookclubThemeValues.type.bodyMedium)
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
                BookclubButton(
                    copy.text("deleteConfirmAction", language),
                    actions.confirmDeleteAccount,
                    variant = BookclubButtonVariant.Danger,
                    isLoading = account.isDeleting,
                    modifier = Modifier.testTag("account.delete.confirm"),
                )
            }
            else -> Unit
        }
        BookclubButton(
            copy.text("cancelAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            modifier = Modifier.testTag(
                when (sheet) {
                    ProductSheet.ChangePassword -> "account.change-password.cancel"
                    ProductSheet.DeleteAccount -> "account.delete.cancel"
                    else -> "account.sheet.cancel"
                }
            ),
        )
        Spacer(Modifier.padding(bottom = BookclubSpace.s2))
    }
}
