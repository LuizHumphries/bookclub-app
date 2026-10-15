package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.theme.BookclubSpace

/** Centered "add reaction" button with the first-reaction sparkle burst. */
@Composable
internal fun ReactionsAddAction(
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean,
    sparkleTrigger: Int,
    onAdd: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = BookclubSpace.fieldGroup),
        contentAlignment = Alignment.Center,
    ) {
        BookclubButton(
            label = copy.text("reactionsAdd", language),
            onClick = onAdd,
            enabled = enabled,
            size = BookclubButtonSize.Medium,
            leadingIcon = Icons.Outlined.Add,
            modifier = Modifier.testTag("reactions.add"),
        )
        ReactionSparkleBurst(
            trigger = sparkleTrigger,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
