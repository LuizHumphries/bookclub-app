@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

/** Page reaction media is either already-picked bytes or bytes returned by the protected API. */
internal sealed interface PageReactionMediaSource {
    val isGif: Boolean

    data class Picked(
        val bytes: ByteArray,
        override val isGif: Boolean,
    ) : PageReactionMediaSource

    /** [load] must use the authenticated PageReaction media transport for [target]. */
    data class Protected(
        val target: PageReactionMediaTarget,
        override val isGif: Boolean,
        val load: suspend (PageReactionMediaTarget) -> ByteArray?,
    ) : PageReactionMediaSource
}
