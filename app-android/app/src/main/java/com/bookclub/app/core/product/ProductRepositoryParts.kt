package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.badges.BadgesApi
import com.bookclub.app.core.product.badges.BadgesRepository
import com.bookclub.app.core.product.accountexport.AccountExportApi
import com.bookclub.app.core.product.accountexport.AccountExportRepository
import com.bookclub.app.core.product.catalog.CatalogApi
import com.bookclub.app.core.product.catalog.CatalogRepository
import com.bookclub.app.core.product.clubs.ClubBooksApi
import com.bookclub.app.core.product.clubs.ClubBooksRepository
import com.bookclub.app.core.product.clubs.ClubImageHydrator
import com.bookclub.app.core.product.clubs.ClubInvitationsApi
import com.bookclub.app.core.product.clubs.ClubInvitationsRepository
import com.bookclub.app.core.product.clubs.ClubReadingsApi
import com.bookclub.app.core.product.clubs.ClubReadingsRepository
import com.bookclub.app.core.product.clubs.ClubSnapshotApi
import com.bookclub.app.core.product.clubs.ClubSnapshotRepository
import com.bookclub.app.core.product.clubs.ClubsApi
import com.bookclub.app.core.product.clubs.ClubsRepository
import com.bookclub.app.core.product.reactions.PageReactionsApi
import com.bookclub.app.core.product.reactions.PageReactionsRepository
import com.bookclub.app.core.product.safety.SafetyApi
import com.bookclub.app.core.product.safety.SafetyRepository
import com.bookclub.app.core.product.sharedreading.SharedReadingApi
import com.bookclub.app.core.product.sharedreading.SharedReadingRepository
import com.bookclub.app.core.product.userbook.UserBookAnnotationsApi
import com.bookclub.app.core.product.userbook.UserBookAnnotationsRepository
import com.bookclub.app.core.product.userbook.UserBookApi
import com.bookclub.app.core.product.userbook.UserBookRepository

/** Composition root for the per-feature product repositories that [ProductRepository] delegates to. */
internal class ProductRepositoryParts(client: ApiClient) {
    private val paging = ProductPaging(client)
    private val images = ClubImageHydrator(client)
    val badges: BadgesApi = BadgesRepository(client)
    val accountExports: AccountExportApi = AccountExportRepository(client)
    val userBooks: UserBookApi = UserBookRepository(client, paging)
    val annotations: UserBookAnnotationsApi = UserBookAnnotationsRepository(client, paging)
    val catalog: CatalogApi = CatalogRepository(client)
    val pageReactions: PageReactionsApi = PageReactionsRepository(client)
    val safety: SafetyApi = SafetyRepository(client)
    val clubs: ClubsApi = ClubsRepository(client, images)
    val clubBooks: ClubBooksApi = ClubBooksRepository(client, paging)
    val clubReadings: ClubReadingsApi = ClubReadingsRepository(client)
    val clubSnapshots: ClubSnapshotApi = ClubSnapshotRepository(clubs, clubBooks, clubReadings, images)
    val sharedReading: SharedReadingApi = SharedReadingRepository(client, paging)
    val invitations: ClubInvitationsApi = ClubInvitationsRepository(client, paging, images)
}
