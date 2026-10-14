package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun NotesOnlyMark(accessibilityLabel: String) {
    val tint = BookclubThemeValues.colors.onSurfaceVariant
    Box(
        modifier = Modifier
            .size(BookclubIconSize.medium)
            .clearAndSetSemantics { contentDescription = accessibilityLabel }
            .drawWithContent {
                drawContent()
                drawLine(
                    color = tint,
                    start = Offset(size.width * 0.15f, size.height * 0.85f),
                    end = Offset(size.width * 0.85f, size.height * 0.15f),
                    strokeWidth = BookclubRadius.ghostBorder.toPx(),
                    cap = StrokeCap.Round,
                )
            },
    ) {
        Icon(
            imageVector = Icons.Outlined.StarOutline,
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
            tint = tint,
        )
    }
}
