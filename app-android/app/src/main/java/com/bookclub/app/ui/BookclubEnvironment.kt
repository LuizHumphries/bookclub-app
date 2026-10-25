package com.bookclub.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage

/** SwiftUI Environment equivalents for app-wide copy and the reader's selected language. */
internal val LocalProductCopy = staticCompositionLocalOf<ProductCopy> {
    error("Bookclub copy was not provided")
}

internal val LocalProductLanguage = staticCompositionLocalOf { ProductLanguage.EnglishUS }
