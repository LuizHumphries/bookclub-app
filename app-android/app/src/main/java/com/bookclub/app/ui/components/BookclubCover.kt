package com.bookclub.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubCoverMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.bookclubShadow

@Composable
fun BookclubCover(
    title: String,
    imageReference: String?,
    modifier: Modifier = Modifier,
    width: Dp = BookclubCoverMetric.mediumWidth,
    fillsWidth: Boolean = false,
    showsChrome: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val accent = BookclubThemeValues.accents.forKey(title)
    val shape = RoundedCornerShape(BookclubRadius.cover)
    val restingShadow = BookclubShadows.level1()
    val interactionModifier = if (onClick == null) {
        Modifier
    } else {
        Modifier.bookclubPress(
            role = Role.Button,
            shape = shape,
            restingShadow = restingShadow,
            onClick = onClick,
        )
    }
    val slotModifier = if (fillsWidth) {
        // Claim the column before applying the caller's inset. This gives aspectRatio an
        // exact inline constraint even when the vertically scrolling parent is unbounded.
        Modifier.fillMaxWidth().then(modifier)
    } else {
        modifier.width(width)
    }
    Surface(
        modifier = slotModifier.aspectRatio(BookclubCoverMetric.widthToHeightRatio)
            .bookclubShadow(if (showsChrome && onClick == null) restingShadow else null, shape)
            .then(interactionModifier),
        shape = if (showsChrome) shape else androidx.compose.ui.graphics.RectangleShape,
        color = accent.fill,
        border = if (showsChrome) BorderStroke(0.5.dp, BookclubThemeValues.colors.onSurfaceTint10) else null,
    ) {
        val bitmap = rememberBookclubBitmap(imageReference)
        if (bitmap != null) {
            Image(
                bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (showsChrome) {
            Box(
                modifier = Modifier.padding(
                    if (width <= BookclubCoverMetric.smallWidth) BookclubCoverMetric.compactTitleInset
                    else BookclubCoverMetric.titleInset,
                ),
                contentAlignment = Alignment.TopStart,
            ) {
                Text(
                    title,
                    style = when {
                        width >= BookclubCoverMetric.largeWidth -> BookclubThemeValues.type.headlineSmall
                        width >= BookclubCoverMetric.mediumWidth -> BookclubThemeValues.type.labelBold
                        else -> BookclubThemeValues.type.labelSmall
                    },
                    color = accent.ink,
                    textAlign = TextAlign.Start,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
