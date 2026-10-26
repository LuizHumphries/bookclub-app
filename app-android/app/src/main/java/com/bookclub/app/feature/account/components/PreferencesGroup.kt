package com.bookclub.app.feature.account.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.bookclub.app.ui.LocalAppSettings
import com.bookclub.app.R
import com.bookclub.app.core.copy.BookclubCopy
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
    copy: BookclubCopy,
) {
    val settings = LocalAppSettings.current
    val scope = rememberCoroutineScope()
    val language = settings.language
    BookclubSettingsGroup(copy.text("accountSectionPreferences")) {
        ChoiceRow(title = copy.text("languageLabel")) {
            ProductLanguage.entries.forEach { option ->
                BookclubChip(
                    label = option.displayName,
                    selected = option == language,
                    onClick = { settings.setLanguage(option) },
                )
            }
        }
        BookclubDivider()
        ChoiceRow(title = copy.text("themeLabel")) {
            BookclubChip(
                copy.text("themeLight"),
                settings.theme == BookclubAppearance.Light,
                onClick = { run { settings.theme = BookclubAppearance.Light } },
            )
            BookclubChip(
                copy.text("themeDark"),
                settings.theme == BookclubAppearance.Dark,
                onClick = { run { settings.theme = BookclubAppearance.Dark } },
            )
        }
        BookclubDivider()
        BookclubAppIconPicker(
            title = copy.text("appIconLabel"),
            items = listOf(
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA1.id,
                    copy.text("appIconOriginal"),
                    R.drawable.app_icon_preview_a1,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA2.id,
                    copy.text("appIconSpark"),
                    R.drawable.app_icon_preview_a2,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA3.id,
                    copy.text("appIconTide"),
                    R.drawable.app_icon_preview_a3,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA4.id,
                    copy.text("appIconGarden"),
                    R.drawable.app_icon_preview_a4,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA5.id,
                    copy.text("appIconCozy"),
                    R.drawable.app_icon_preview_a5,
                ),
                BookclubAppIconPickerItem(
                    BookclubAppIcon.NooklingA6.id,
                    copy.text("appIconNight"),
                    R.drawable.app_icon_preview_a6,
                ),
            ),
            selectedId = settings.icon.id,
            onSelect = { selectedId ->
                BookclubAppIcon.entries
                    .firstOrNull { it.id == selectedId }
                    ?.let { icon -> scope.launch { settings.setIcon(icon) } }
            },
        )
    }
}
