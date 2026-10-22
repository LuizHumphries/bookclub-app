package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.badges.BadgesApi
import com.bookclub.app.core.product.accountexport.AccountExportApi
import com.bookclub.app.core.product.catalog.CatalogApi
import com.bookclub.app.core.product.clubs.ClubBooksApi
import com.bookclub.app.core.product.clubs.ClubInvitationsApi
import com.bookclub.app.core.product.clubs.ClubReadingsApi
import com.bookclub.app.core.product.clubs.ClubSnapshotApi
import com.bookclub.app.core.product.clubs.ClubsApi
import com.bookclub.app.core.product.reactions.PageReactionsApi
import com.bookclub.app.core.product.safety.SafetyApi
import com.bookclub.app.core.product.sharedreading.SharedReadingApi
import com.bookclub.app.core.product.userbook.UserBookAnnotationsApi
import com.bookclub.app.core.product.userbook.UserBookApi
import java.util.UUID

/**
 * The product API facade. Each feature's requests live in its own repository (see
 * [ProductRepositoryParts]); this class only composes them so callers keep one entry point.
 */
class ProductRepository private constructor(parts: ProductRepositoryParts) :
    BadgesApi by parts.badges,
    AccountExportApi by parts.accountExports,
    UserBookApi by parts.userBooks,
    UserBookAnnotationsApi by parts.annotations,
    CatalogApi by parts.catalog,
    PageReactionsApi by parts.pageReactions,
    SafetyApi by parts.safety,
    ClubsApi by parts.clubs,
    ClubBooksApi by parts.clubBooks,
    ClubReadingsApi by parts.clubReadings,
    ClubSnapshotApi by parts.clubSnapshots,
    SharedReadingApi by parts.sharedReading,
    ClubInvitationsApi by parts.invitations {
    constructor(client: ApiClient) : this(ProductRepositoryParts(client))

    companion object {
        const val MAX_PAGES = 1_000
        const val ProgressHistoryPageSize = 20
        fun mutationId(): String = UUID.randomUUID().toString()
    }
}
