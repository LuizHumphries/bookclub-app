package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.avatar.AvatarPresetPicker
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The club form's avatar card: the current choice at the top, the preset grid underneath. */
@Composable
internal fun ClubAvatarPicker(
    clubName: String,
    clubId: String,
    preset: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    isDisabled: Boolean = false,
) {
    BookclubCard(modifier = modifier, contentPadding = BookclubSpace.cardPadding) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                BookclubAvatar(clubName, clubId, preset, BookclubSpace.clubMarkLarge)
                Text(
                    copy.text("clubAvatarLabel", language),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            AvatarPresetPicker(
                copy = copy,
                language = language,
                name = clubName,
                id = clubId,
                selected = preset,
                onSelect = onSelect,
                isDisabled = isDisabled,
            )
        }
    }
}
