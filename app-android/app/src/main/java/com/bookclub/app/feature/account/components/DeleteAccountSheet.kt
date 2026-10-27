package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun DeleteAccountSheet(model: AccountTabViewModel) {
    val settings = LocalAppSettings.current
    val copy = LocalProductCopy.current.bookclubCopy(settings.language)
    val scope = LocalBookclubTaskScope.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val submit = { focus.clearFocus(); scope.launch { model.deleteAccount(settings.language) }; Unit }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(copy.text("deleteConfirmTitle"), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("deleteConfirmBody"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
    }
    BookclubField(label = copy.text("currentPasswordLabel"), value = model.deletePassword,
        onValueChange = { model.deletePassword = it; model.deletePasswordDidChange() }, errorMessage = model.deleteErrorMessage,
        modifier = Modifier.testTag("account.delete.password"), secure = true, revealed = model.isDeletePasswordRevealed,
        onToggleVisibility = { model.isDeletePasswordRevealed = !model.isDeletePasswordRevealed },
        revealLabel = copy.text("showPassword"), hideLabel = copy.text("hidePassword"),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go), keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { submit() }))
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubButton(copy.text("deleteConfirmAction"), submit, variant = BookclubButtonVariant.Danger,
            isLoading = model.isDeleting, enabled = !model.isDeleting, modifier = Modifier.testTag("account.delete.confirm"))
        BookclubButton(copy.cancelAction, model::cancelDelete, variant = BookclubButtonVariant.Text,
            modifier = Modifier.testTag("account.delete.cancel"))
    }
}
