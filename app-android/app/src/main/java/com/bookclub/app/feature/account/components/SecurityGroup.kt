package com.bookclub.app.feature.account.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.components.*

@Composable
internal fun SecurityGroup(copy: BookclubCopy, model: AccountTabViewModel, isEmailVerified: Boolean) {
    BookclubSettingsGroup(copy.text("accountSectionSecurity")) {
        BookclubSettingsRow(title = copy.text("changePasswordRow"),
            note = if (isEmailVerified) null else copy.text("changePasswordNeedsEmail"),
            onClick = if (isEmailVerified) model::startPasswordChange else null,
            modifier = Modifier.testTag("account.change-password.open"))
    }
}
