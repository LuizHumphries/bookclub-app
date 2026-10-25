package com.bookclub.app.feature.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.app.AccountUiState
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.avatar.AvatarPreset
import com.bookclub.app.core.avatar.AvatarPresetPicker
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Sheet body: emits into the [AccountSheet] column. Choosing a preset (or initials) saves
 * immediately and closes the sheet. iOS counterpart: `AccountAvatarSheet`.
 */
@Composable
internal fun AccountAvatarSheet(
    user: AuthUser,
    account: AccountUiState,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    val current = AvatarPreset.resolved(user.avatarPreset)
    Text(
        copy.text("avatarSheetTitle", language),
        style = BookclubThemeValues.type.headlineMedium,
        color = BookclubThemeValues.colors.onSurface,
    )
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BookclubAvatar(user.displayName, user.id.orEmpty(), current, BookclubSpace.avatarProfile)
    }
    AvatarPresetPicker(
        copy = copy,
        language = language,
        name = user.displayName,
        id = user.id.orEmpty(),
        selected = current,
        isDisabled = account.isUpdatingProfile,
        onSelect = actions.saveAvatarPreset,
    )
    account.profileError?.let { BookclubNotice(text = it, isError = true) }
    AccountSheetActions(copy, language, actions, "account.avatar.cancel") {}
}
