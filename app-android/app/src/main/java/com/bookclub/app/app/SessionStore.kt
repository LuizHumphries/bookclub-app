package com.bookclub.app.app

import kotlinx.coroutines.CoroutineScope
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.changelog.ChangelogPresentationState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Shared state holder for the feature controllers extracted from [SessionViewModel].
 * Every controller reads and writes the same single [BookclubUiState] flow.
 */
internal class SessionStore(
    val mutableState: MutableStateFlow<BookclubUiState>,
    val scope: CoroutineScope,
) {
    /** Bumped on every sign-in or sign-out so stale async results can be discarded. */
    var sessionGeneration = 0L

    var changelogPresentationState = ChangelogPresentationState()

    fun itLanguage(): ProductLanguage = mutableState.value.language

    fun updateAccountState(transform: (AccountUiState) -> AccountUiState) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(account = transform(current.product.account))
            )
        }
    }
}
