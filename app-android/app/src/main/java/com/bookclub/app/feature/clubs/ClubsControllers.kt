package com.bookclub.app.feature.clubs

import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.core.settings.ProfileImageStore

/** Composition root for the Club controllers; no controller calls another one. */
internal class ClubsControllers(
    store: SessionStore,
    productRepository: ProductRepository,
    copy: ProductCopy,
    profileImages: ProfileImageStore,
    mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: ClubsHost,
) {
    val projection = ClubsProjectionWriter(store, helpers, host)
    val loaders = ClubsController(store, productRepository, projection, helpers, host)
    private val loadHost = object : ClubLoadHost, ClubsHost by host {
        override fun loadClub(clubId: String, force: Boolean) = loaders.loadClub(clubId, force)
    }
    val drafts = ClubDraftsController(store, productRepository, copy, profileImages, mutationIntents, projection, helpers, loadHost)
    val lifecycle = ClubLifecycleController(store, productRepository, copy, mutationIntents, projection, helpers, loadHost)
}
