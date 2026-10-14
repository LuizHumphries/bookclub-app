package com.bookclub.app.feature.account

import android.net.Uri
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubInlineLink

@Composable
internal fun LegalLink(
    title: String,
    uri: Uri?,
    copy: ProductCopy,
    language: ProductLanguage,
    unavailableMessage: String = copy.text("legalLinkUnavailable", language),
    onFeedback: (String) -> Unit,
    onOpen: (Uri) -> Unit,
    centered: Boolean,
) {
    BookclubInlineLink(
        label = title,
        textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else null,
    ) {
        if (uri == null) onFeedback(unavailableMessage) else onOpen(uri)
    }
}
