package com.bookclub.app.feature.account

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow

@Composable
internal fun SecurityGroup(
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
    isEmailVerified: Boolean,
) {
    BookclubSettingsGroup(copy.text("accountSectionSecurity", language)) {
        BookclubSettingsRow(
            title = copy.text("changePasswordRow", language),
            note = if (isEmailVerified) null else copy.text("changePasswordNeedsEmail", language),
            enabled = isEmailVerified,
            onClick = if (isEmailVerified) actions.startPasswordChange else null,
            showsChevron = isEmailVerified,
            modifier = Modifier.testTag("account.change-password.open"),
        )
    }
}
