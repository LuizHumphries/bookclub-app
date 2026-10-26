package com.bookclub.app.feature.account.components

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun LegalLink(
    title: String,
    uri: Uri?,
    copy: BookclubCopy,
    unavailableMessage: String = copy.text("legalLinkUnavailable"),
    onFeedback: (String) -> Unit,
    onOpen: (Uri) -> Unit,
    centered: Boolean,
) {
    Box(
        modifier = Modifier
            .heightIn(min = BookclubSpace.minimumTouchTarget)
            .bookclubPress(
                role = Role.Button,
                shape = RoundedCornerShape(BookclubRadius.pill),
            ) {
                if (uri == null) onFeedback(unavailableMessage) else onOpen(uri)
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = title,
            style = BookclubThemeValues.type.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = BookclubThemeValues.colors.primary,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
    }
}
