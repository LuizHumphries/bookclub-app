package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubTextButton
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubImagePicker(
    name: String,
    imageReference: String?,
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    BookclubCard(contentPadding = BookclubSpace.cardPadding) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            if (imageReference == null) {
                Box(
                    Modifier.size(BookclubSpace.controlHeight).background(
                        BookclubThemeValues.colors.primaryFixed,
                        RoundedCornerShape(BookclubRadius.small),
                    ),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = BookclubThemeValues.colors.primary) }
            } else {
                BookclubClubMark(name, imageReference, size = BookclubSpace.controlHeight)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    copy.text("clubImageLabel", language),
                    style = BookclubThemeValues.type.labelBold,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BookclubTextButton(
                        label = copy.text(if (imageReference == null) "clubImageAdd" else "clubImageChange", language),
                        onClick = onPick,
                    )
                    if (imageReference != null) {
                        BookclubTextButton(
                            label = copy.text("clubImageRemove", language),
                            onClick = onRemove,
                        )
                    }
                }
            }
        }
        error?.let { Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.error) }
    }
}
