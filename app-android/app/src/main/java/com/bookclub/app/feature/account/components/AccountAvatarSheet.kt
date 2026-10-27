package com.bookclub.app.feature.account.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.auth.AuthUser
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.account.AccountTabViewModel
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalBookclubToasts
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun AccountAvatarSheet(user: AuthUser?, model: AccountTabViewModel) {
    val settings = LocalAppSettings.current
    val copy = LocalProductCopy.current.bookclubCopy(settings.language)
    val toasts = LocalBookclubToasts.current
    val dismiss = LocalDismiss.current
    val scope = LocalBookclubTaskScope.current
    var selected by remember { mutableStateOf(com.bookclub.app.core.avatar.AvatarPreset.resolved(user?.avatarPreset)) }
    Text(copy.text("avatarSheetTitle"), style = BookclubThemeValues.type.headlineMedium)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BookclubAvatar(user?.displayName.orEmpty(), user?.id.orEmpty(), selected, BookclubSpace.avatarProfile)
    }
    com.bookclub.app.core.avatar.AvatarPresetPicker(
        copy = LocalProductCopy.current, language = settings.language,
        name = user?.displayName.orEmpty(), id = user?.id.orEmpty(), selected = selected, isDisabled = model.isUpdatingProfile,
        onSelect = { preset -> scope.launch {
            val previous = selected; selected = preset
            if (model.saveAvatarPreset(preset, settings.language)) { toasts.show(copy.text("savedToast")); dismiss() }
            else selected = previous
        } })
    model.profileErrorMessage?.let { BookclubNotice(it, isError = true) }
    BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text)
}
