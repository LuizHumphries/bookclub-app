package com.bookclub.app.app

import com.bookclub.app.core.copy.ProductLanguage

/**
 * Facade helpers that several features share (toast, error mapping, library mutation bookkeeping).
 * The ViewModel implements them once; controllers reach them through delegation so moved method
 * bodies keep calling the same names.
 */
internal interface SessionHelpers {
    fun showToast(key: String)

    fun setLibraryMutation(id: String, active: Boolean)

    fun setLibraryError(id: String, error: Throwable, fallbackKey: String)

    fun setLibraryError(id: String, message: String)

    fun finishLibraryMutation(id: String, toast: String?)

    fun clubError(error: Throwable?, language: ProductLanguage, fallbackKey: String): String

    fun mutationIdOrNull(intent: MutationIntent): String?
}

/**
 * Reaction feed loaders that the page-reaction mutations call after they succeed. The facade wires
 * these to the reactions controller so one controller never calls another directly.
 */
internal interface ReactionFeedHelpers {
    fun loadUserBookReactions(userBookId: String, force: Boolean = false)

    fun loadClubBookReactions(clubId: String, clubBookId: String, force: Boolean = false)

    fun invalidateCachedClubPageReactionFeeds(reactionId: String? = null)
}
