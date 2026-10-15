package com.bookclub.app.feature.clubs.books

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.ui.components.BookclubSearchLoadingRows

@Composable
internal fun ClubBookSearchLoading(label: String) {
    BookclubSearchLoadingRows(label, showsDetails = false)
}
