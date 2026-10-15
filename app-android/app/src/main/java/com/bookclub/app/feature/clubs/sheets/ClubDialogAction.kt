package com.bookclub.app.feature.clubs.sheets

import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubDialogAction(
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    destructive: Boolean = false,
) {
    val foreground = if (destructive) {
        BookclubThemeValues.colors.error
    } else {
        BookclubThemeValues.colors.primary
    }
    BookclubTextButton(
        label = label,
        onClick = onClick,
        enabled = enabled,
        isLoading = isLoading,
        color = foreground,
    )
}
