package com.bookclub.app.feature.reactions.composer

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage

@Composable
internal fun PageReactionComposerCloseButton(
    enabled: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onClick: () -> Unit,
) {
    IconButton(
        enabled = enabled,
        onClick = onClick,
        modifier = Modifier.semantics {
            contentDescription = copy.text("bookCancel", language)
        },
    ) {
        Icon(Icons.Outlined.Close, contentDescription = null)
    }
}
