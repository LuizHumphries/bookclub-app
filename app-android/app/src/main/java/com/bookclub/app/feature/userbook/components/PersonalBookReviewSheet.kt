package com.bookclub.app.feature.userbook.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The full review text, with an Edit shortcut and Done. */
@Composable
internal fun PersonalBookReviewSheet(
    title: String,
    text: String?,
    editLabel: String,
    doneLabel: String,
    onEdit: () -> Unit,
    onDone: () -> Unit,
) {
    PersonalBookSheetFrame(
        onDismiss = onDone,
        tag = "review.sheet",
        verticalSpacing = BookclubSpace.stackSm,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookclubTextButton(
                label = editLabel,
                onClick = onEdit,
                modifier = Modifier.testTag("review.sheet.edit"),
            )
            BookclubTextButton(label = doneLabel, onClick = onDone)
        }
        Text(
            title,
            modifier = Modifier.semantics { heading() },
            style = BookclubThemeValues.type.headlineSmall,
            color = BookclubThemeValues.colors.onSurface,
        )
        if (text != null) {
            Text(
                text,
                style = BookclubThemeValues.type.bodyMediumStrong,
                color = BookclubThemeValues.colors.onSurface,
            )
        }
    }
}
