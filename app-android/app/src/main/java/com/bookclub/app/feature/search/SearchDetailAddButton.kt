package com.bookclub.app.feature.search

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton

/** The add-to-library action: add, adding (spinner) and added (check) states. */
@Composable
internal fun SearchDetailAddButton(
    copy: ProductCopy,
    language: ProductLanguage,
    isAdded: Boolean,
    isAdding: Boolean,
    isDisabled: Boolean,
    onAdd: () -> Unit,
) {
    BookclubButton(
        label = when {
            isAdded -> copy.text("searchAdded", language)
            isAdding -> copy.text("searchAdding", language)
            else -> copy.text("searchDetailAddAction", language)
        },
        onClick = onAdd,
        enabled = !isDisabled,
        isLoading = isAdding,
        leadingIcon = if (isAdded) Icons.Filled.CheckCircle else null,
    )
}
