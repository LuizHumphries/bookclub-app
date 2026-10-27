package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun EditNameSheet(model: AccountTabViewModel) {
    val settings = LocalAppSettings.current
    val copy = LocalProductCopy.current.bookclubCopy(settings.language)
    val scope = LocalBookclubTaskScope.current
    val dismiss = LocalDismiss.current
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val submit = { focus.clearFocus(); scope.launch { if (model.saveName(settings.language)) dismiss() }; Unit }
    Text(copy.text("editName"), style = BookclubThemeValues.type.headlineMedium)
    BookclubField(label = copy.text("nameLabel"), placeholder = copy.text("namePlaceholder"),
        value = model.draftName, onValueChange = { model.draftName = it }, errorMessage = model.profileErrorMessage,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, keyboardType = KeyboardType.Text, imeAction = ImeAction.Done), keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }))
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubButton(copy.text("saveChanges"), submit, isLoading = model.isUpdatingProfile, enabled = !model.isUpdatingProfile)
        BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text)
    }
}
