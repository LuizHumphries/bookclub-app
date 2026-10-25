package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.ui.components.BookclubActionGroup
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
/** The write action first, "view more" (only when there is more) under it. */
@Composable
internal fun PersonalBookAnnotationFooter(
    viewMoreLabel: String?,
    viewMoreTag: String,
    onViewMore: () -> Unit,
    writeLabel: String?,
    writeTag: String,
    enabled: Boolean,
    onWrite: () -> Unit,
) {
    BookclubActionGroup {
        if (writeLabel != null) BookclubButton(
            label = writeLabel,
            onClick = onWrite,
            modifier = Modifier.testTag(writeTag),
            variant = BookclubButtonVariant.Ghost,
            size = BookclubButtonSize.Medium,
            enabled = enabled,
        )
        if (viewMoreLabel != null) {
            BookclubButton(
                label = viewMoreLabel,
                onClick = onViewMore,
                modifier = Modifier.testTag(viewMoreTag),
                variant = BookclubButtonVariant.Text,
                size = BookclubButtonSize.Medium,
            )
        }
    }
}
