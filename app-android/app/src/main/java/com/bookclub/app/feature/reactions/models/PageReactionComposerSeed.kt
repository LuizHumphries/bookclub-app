package com.bookclub.app.feature.reactions.models

/**
 * Stable preview and test seed for the production composer surface. The runtime uses the same surface.
 */
internal data class PageReactionComposerSeed(
    val step: PageReactionComposerStep = PageReactionComposerStep.Audience,
    val audience: PageReactionComposerAudience = PageReactionComposerAudience.OnlyYou,
    val startPage: String = "",
    val text: String = "",
    val emoji: String? = null,
)
