@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

/** The stable identity used by a protected media request. Include the original page start. */
internal data class PageReactionMediaTarget(
    val targetKey: String,
    val reactionId: String,
) {
    val stableKey: String
        get() = "$targetKey:$reactionId"
}
