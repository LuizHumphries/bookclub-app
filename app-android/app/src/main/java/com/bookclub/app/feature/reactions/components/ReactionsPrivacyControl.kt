package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsPrivacyFilter
import com.bookclub.app.feature.reactions.models.privacyAccent
import com.bookclub.app.feature.reactions.models.privacyIcon
import com.bookclub.app.feature.reactions.models.privacyLabel
import com.bookclub.app.ui.components.BookclubDropdownMenuItem

@Composable
internal fun ReactionsPrivacyControl(
    copy: ProductCopy,
    language: ProductLanguage,
    filter: ReactionsPrivacyFilter,
    enabled: Boolean,
    menuOpen: Boolean,
    onMenuChange: (Boolean) -> Unit,
    onFilter: (ReactionsPrivacyFilter) -> Unit,
) {
    Box {
        ReactionsUtilityControl(
            label = privacyLabel(filter, copy, language),
            icon = privacyIcon(filter),
            accent = privacyAccent(filter),
            enabled = enabled,
            readOnly = !enabled,
            onClick = { onMenuChange(true) },
        )
        if (enabled) {
            DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenuChange(false) }) {
                ReactionsPrivacyFilter.entries.forEach { option ->
                    BookclubDropdownMenuItem(
                        label = privacyLabel(option, copy, language),
                        icon = privacyIcon(option),
                        onClick = { onFilter(option) },
                    )
                }
            }
        }
    }
}
