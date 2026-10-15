package com.bookclub.app.ui.components

import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bookclub.app.ui.theme.BookclubSpace

enum class BookclubButtonSize(val height: Dp, val horizontalPadding: Dp) {
    Large(BookclubSpace.controlHeight, 28.dp),
    Medium(BookclubSpace.controlHeightMd, 24.dp),
    Small(BookclubSpace.controlHeightSm, 18.dp),
}
