package com.bookclub.app.feature.account.components

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.material3.Text
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ProfileGroup(user: AuthUser?, copy: BookclubCopy, model: AccountTabViewModel,
    badges: com.bookclub.app.feature.badges.state.BadgesStore?, onOpenBadges: () -> Unit) {
    val settings = LocalAppSettings.current
    var isChoosingAvatar by remember { mutableStateOf(false) }
    BookclubSettingsGroup(copy.text("accountSectionProfile")) {
        BookclubSettingsRow(title = copy.text("avatarLabel"), onClick = { isChoosingAvatar = true },
            modifier = Modifier.testTag("account.avatar.change"), trailing = {
                BookclubAvatar(user?.displayName.orEmpty(), user?.id.orEmpty(), user?.avatarPreset, BookclubSpace.s6)
            })
        BookclubDivider()
        BookclubSettingsRow(title = copy.text("accountNameRow"), value = user?.displayName.orEmpty(),
            onClick = { model.startNameEdit(user?.displayName.orEmpty()) })
        BookclubDivider()
        BookclubSettingsRow(title = copy.text("accountEmailRow"), value = user?.email.orEmpty())
        if (user?.emailVerified != true) {
            BookclubDivider()
            BookclubSettingsRow(title = copy.text("verifyEmailRow"), note = model.verificationMessage,
                actionTone = true, enabled = !model.isSendingVerification,
                onClick = if (model.isSendingVerification) null else ({ model.sendVerificationEmail(settings.language) }),
                trailing = if (model.isSendingVerification) ({ Text(copy.text("sendingValue")) }) else null,
                modifier = Modifier.testTag("account.verify-email.submit"))
        }
        if (badges != null) {
            BookclubDivider()
            BookclubSettingsRow(title = copy.text("badgeRow"), note = copy.text("badgeRowNote"),
                actionTone = true, onClick = onOpenBadges, showsChevron = true, modifier = Modifier.testTag("account.badges.open"))
        }
    }
    if (isChoosingAvatar) com.bookclub.app.feature.account.AccountSheet(onDismiss = { isChoosingAvatar = false }) {
        AccountAvatarSheet(user, model)
    }
    if (model.isEditingName) com.bookclub.app.feature.account.AccountSheet(onDismiss = model::cancelNameEdit) {
        EditNameSheet(model)
    }
}
