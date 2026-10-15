package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubNotice(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    BookclubNotice(
        text = text,
        tone = if (isError) BookclubNoticeTone.Error else BookclubNoticeTone.Info,
        modifier = modifier,
    )
}

@Composable
fun BookclubNotice(
    text: String,
    tone: BookclubNoticeTone = BookclubNoticeTone.Info,
    modifier: Modifier = Modifier,
    leading: BookclubNoticeLeading = BookclubNoticeLeading.Automatic,
) {
    val colors = BookclubThemeValues.colors
    val resolvedTone = if (leading == BookclubNoticeLeading.Progress) BookclubNoticeTone.Info else tone
    val container = when (resolvedTone) {
        BookclubNoticeTone.Info -> colors.primaryFixed
        BookclubNoticeTone.Error -> colors.errorContainer
        BookclubNoticeTone.Success -> colors.tertiaryContainer
    }
    val foreground = when (resolvedTone) {
        BookclubNoticeTone.Info -> colors.onPrimaryFixedVariant
        BookclubNoticeTone.Error -> colors.onErrorContainer
        BookclubNoticeTone.Success -> colors.onTertiary
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BookclubRadius.card),
        color = container,
        contentColor = foreground,
    ) {
        Row(
            modifier = Modifier.padding(BookclubSpace.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.Top,
        ) {
            when (leading) {
                BookclubNoticeLeading.Progress -> CircularProgressIndicator(
                    modifier = Modifier.size(BookclubIconSize.medium),
                    strokeWidth = BookclubRadius.ghostBorder,
                    color = colors.primary,
                )
                BookclubNoticeLeading.Automatic -> Icon(
                    imageVector = when (resolvedTone) {
                        BookclubNoticeTone.Info -> Icons.Outlined.Info
                        BookclubNoticeTone.Error -> Icons.Outlined.ErrorOutline
                        BookclubNoticeTone.Success -> Icons.Outlined.CheckCircle
                    },
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                )
                BookclubNoticeLeading.None -> Unit
            }
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.bodyMedium,
            )
        }
    }
}
