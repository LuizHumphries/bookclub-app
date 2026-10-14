@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.min

@Composable
internal fun PageReactionMediaMessage(
    copy: String,
    modifier: Modifier,
    showProgress: Boolean,
    retryCopy: String? = null,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.padding(BookclubSpace.s2),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showProgress) {
            CircularProgressIndicator(modifier = Modifier.size(BookclubSpace.s4))
        }
        if (copy.isNotBlank()) Text(copy, style = BookclubThemeValues.type.bodyMedium)
        if (retryCopy != null && onRetry != null) {
            Button(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = BookclubSpace.minimumTouchTarget),
            ) {
                Text(retryCopy)
            }
        }
    }
}
