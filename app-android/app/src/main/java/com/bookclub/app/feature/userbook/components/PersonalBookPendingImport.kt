package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubActionGroup
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One imported reading awaiting the reader's confirmation. */
@Composable
internal fun PersonalBookPendingImport(
    title: String,
    message: String,
    confirmLabel: String,
    rejectLabel: String,
    isWorking: Boolean,
    onConfirm: () -> Unit,
    onReject: () -> Unit,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPadding,
        containerColor = BookclubThemeValues.colors.tertiaryTint10,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
            ) {
                androidx.compose.material3.Icon(Icons.Outlined.FileDownload, contentDescription = null)
                Text(title, style = BookclubThemeValues.type.headlineSmall)
            }
            Text(
                message,
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
            BookclubActionGroup {
                BookclubButton(
                    confirmLabel,
                    onClick = onConfirm,
                    enabled = !isWorking,
                    variant = BookclubButtonVariant.Solid,
                )
                BookclubButton(
                    rejectLabel,
                    onClick = onReject,
                    enabled = !isWorking,
                    variant = BookclubButtonVariant.Ghost,
                    accent = BookclubThemeValues.colors.error,
                )
            }
        }
    }
}
