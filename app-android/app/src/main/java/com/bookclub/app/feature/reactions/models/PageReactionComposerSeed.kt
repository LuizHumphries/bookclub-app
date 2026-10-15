package com.bookclub.app.feature.reactions.models

/**
 * Stable preview and test seed for the production composer surface. Activity-result launchers are
 * disabled in previews, while the runtime uses the same surface with real pickers.
 */
internal data class PageReactionComposerSeed(
    val step: PageReactionComposerStep = PageReactionComposerStep.Audience,
    val audience: PageReactionComposerAudience = PageReactionComposerAudience.OnlyYou,
    val startPage: String = "",
    val text: String = "",
    val altText: String = "",
    val mediaBytes: ByteArray? = null,
    val mediaMimeType: String = "image/jpeg",
    val mediaIsGif: Boolean = false,
)
