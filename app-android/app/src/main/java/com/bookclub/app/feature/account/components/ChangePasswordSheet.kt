package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun ChangePasswordSheet(email: String, model: AccountTabViewModel) {
    val settings = LocalAppSettings.current
    val copy = LocalProductCopy.current.bookclubCopy(settings.language)
    val scope = LocalBookclubTaskScope.current
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(copy.text("changePasswordTitle"), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("changePasswordBody", parameters = mapOf("email" to email)), style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant)
    }
    model.resetLinkMessage?.let { BookclubNotice(it, model.resetLinkFailed) }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubButton(copy.text("changePasswordSend"), { scope.launch { model.sendPasswordResetLink(email, settings.language) } },
            isLoading = model.isSendingResetLink, enabled = !model.isSendingResetLink,
            modifier = Modifier.testTag("account.change-password.submit"))
        BookclubButton(copy.cancelAction, model::cancelPasswordChange, variant = BookclubButtonVariant.Text,
            modifier = Modifier.testTag("account.change-password.cancel"))
    }
}
