package com.bookclub.app.feature.userbook.components

import androidx.compose.runtime.Composable
import com.bookclub.app.ui.components.BookclubBackHeader

/** Back control with a trailing slot for the book menu. */
@Composable
internal fun PersonalBookTopBar(
    backLabel: String,
    onBack: () -> Unit,
    menu: @Composable () -> Unit,
) {
    BookclubBackHeader(label = backLabel, onBack = onBack, trailing = { menu() })
}
