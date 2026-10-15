package com.bookclub.app.core.product.changelog

/** Session-local modal lifecycle; the server marker remains the durable source of truth. */
data class ChangelogPresentationState(
    val accountId: String? = null,
    val isPresented: Boolean = false,
) {
    fun observe(
        accountId: String,
        lastPresentedSequence: Int,
        currentSequence: Int = ChangelogPresentation.CurrentSequence,
        isSuppressed: Boolean = false,
    ): ChangelogPresentationState {
        return copy(
            accountId = accountId,
            isPresented = !isSuppressed && lastPresentedSequence < currentSequence,
        )
    }

    fun acknowledged(): ChangelogPresentationState = copy(isPresented = false)

    fun retry(): ChangelogPresentationState = copy(isPresented = true)
}
