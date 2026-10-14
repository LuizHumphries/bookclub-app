@file:Suppress("DEPRECATION")

package com.bookclub.app.feature.reactions.models

internal sealed interface PageReactionMediaState {
    data object Loading : PageReactionMediaState
    data object Failure : PageReactionMediaState
    data class Ready(val media: PageReactionDecodedMedia) : PageReactionMediaState
}
