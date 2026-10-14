package com.bookclub.app.feature.account

import androidx.compose.runtime.Composable
import com.bookclub.app.R
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubAppIconPicker
import com.bookclub.app.ui.components.BookclubAppIconPickerItem
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubDivider
import com.bookclub.app.ui.components.BookclubSettingsGroup

@Composable
internal fun PreferencesGroup(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    BookclubSettingsGroup(copy.text("accountSectionPreferences", language)) {
        ChoiceRow(title = copy.text("languageLabel", language)) {
            ProductLanguage.entries.forEach { option ->
                BookclubChip(
                    label = option.displayName,
                    selected = option == language,
                    onClick = { actions.setLanguage(option) },
                )
            }
        }
        BookclubDivider()
        ChoiceRow(title = copy.text("themeLabel", language)) {
            BookclubChip(
                copy.text("themeLight", language),
                state.appearance == BookclubAppearance.Light,
                onClick = { actions.setAppearance(BookclubAppearance.Light) },
            )
            BookclubChip(
                copy.text("themeDark", language),
                state.appearance == BookclubAppearance.Dark,
                onClick = { actions.setAppearance(BookclubAppearance.Dark) },
            )
        }
        BookclubDivider()
        BookclubAppIconPicker(
            title = copy.text("appIconLabel", language),
            items = listOf(
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA1.id,
                    copy.text("appIconOriginal", language),
                    R.drawable.app_icon_preview_a1,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA2.id,
                    copy.text("appIconSpark", language),
                    R.drawable.app_icon_preview_a2,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA3.id,
                    copy.text("appIconTide", language),
                    R.drawable.app_icon_preview_a3,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA4.id,
                    copy.text("appIconGarden", language),
                    R.drawable.app_icon_preview_a4,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA5.id,
                    copy.text("appIconCozy", language),
                    R.drawable.app_icon_preview_a5,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA6.id,
                    copy.text("appIconNight", language),
                    R.drawable.app_icon_preview_a6,
                ),
            ),
            selectedId = state.appIcon.id,
            onSelect = { selectedId ->
                BookclubAppIcon.entries
                    .firstOrNull { it.id == selectedId }
                    ?.let(actions.setAppIcon)
            },
        )
    }
}
