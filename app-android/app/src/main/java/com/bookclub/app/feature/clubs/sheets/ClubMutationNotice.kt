package com.bookclub.app.feature.clubs.sheets

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.ui.components.BookclubNotice

@Composable
internal fun ClubMutationNotice(state: BookclubUiState, copy: ProductCopy) {
    state.product.clubs.mutationMessage?.let { BookclubNotice(it, state.product.clubs.mutationFailed) }
}
