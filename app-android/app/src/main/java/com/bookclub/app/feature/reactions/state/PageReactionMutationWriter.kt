package com.bookclub.app.feature.reactions.state

import com.bookclub.app.app.SessionStore
import com.bookclub.app.core.product.catalog.CatalogBook
import kotlinx.coroutines.flow.update

/** Shared PageReaction mutation flag and Club book matching; injected into both controllers. */
internal class PageReactionMutationWriter(
    store: SessionStore,
) {
    private val mutableState = store.mutableState

    internal fun setPageReactionMutation(key: String, active: Boolean, error: String? = null) {
        mutableState.update { state ->
            state.copy(
                reactions = state.reactions.copy(
                    mutatingKeys = if (active) state.reactions.mutatingKeys + key
                    else state.reactions.mutatingKeys - key,
                    mutationErrors = if (error == null) state.reactions.mutationErrors - key
                    else state.reactions.mutationErrors + (key to error),
                )
            )
        }
    }

    internal fun catalogBooksMatch(first: CatalogBook, second: CatalogBook): Boolean =
        first.source.equals(second.source, ignoreCase = true) && (
            first.id == second.id || (
                !first.externalId.isNullOrBlank() && first.externalId == second.externalId
            )
        )
}
