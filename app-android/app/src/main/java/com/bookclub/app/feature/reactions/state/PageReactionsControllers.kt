package com.bookclub.app.feature.reactions.state

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository

/** Composition root for the PageReaction controllers; no controller calls another one. */
internal class PageReactionsControllers(
    store: SessionStore,
    productRepository: ProductRepository,
    copy: ProductCopy,
    mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    feedHelpers: ReactionFeedHelpers,
) {
    private val mutationWriter = PageReactionMutationWriter(store)
    val reactions = PageReactionsController(store, productRepository, copy, mutationIntents, mutationWriter, helpers, feedHelpers)
    val audience = PageReactionAudienceController(store, productRepository, copy, mutationIntents, mutationWriter, helpers, feedHelpers)
}
