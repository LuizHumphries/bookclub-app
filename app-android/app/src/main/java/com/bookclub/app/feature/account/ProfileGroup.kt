package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup
import com.bookclub.app.ui.components.BookclubSettingsRow
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ProfileGroup(
    user: AuthUser,
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    BookclubSettingsGroup(copy.text("accountSectionProfile", language)) {
        BookclubSettingsRow(
            title = copy.text("photoLabel", language),
            note = account.profileError,
            trailing = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!user.image.isNullOrBlank() || account.localImagePath != null) {
                        BookclubTextButton(
                            label = copy.text("photoRemove", language),
                            onClick = actions.removeProfileImage,
                            enabled = !account.isUpdatingProfile,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                        )
                    }
                }
            },
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("accountNameRow", language),
            value = user.displayName,
            onClick = actions.startNameEdit,
            showsChevron = true,
        )
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("accountEmailRow", language),
            value = user.email.orEmpty(),
            singleLineValue = true,
        )
        if (user.emailVerified != true) {
            BookclubDivider()
            BookclubSettingsRow(
                title = copy.text("verifyEmailRow", language),
                note = account.verificationMessage,
                actionTone = true,
                enabled = !account.isSendingVerification,
                onClick = actions.sendVerificationEmail,
                trailing = if (account.isSendingVerification) {
                    { Text(copy.text("sendingValue", language), color = BookclubThemeValues.colors.onSurfaceVariant) }
                } else null,
                modifier = Modifier.testTag("account.verify-email.submit"),
            )
        }
        BookclubDivider()
        BookclubSettingsRow(
            title = copy.text("badgeRow", language),
            note = copy.text("badgeRowNote", language),
            actionTone = true,
            onClick = { actions.openDetail(AppRoute.Badges()) },
            showsChevron = true,
        )
    }
}
