package com.bookclub.app.core.entitlements

import com.bookclub.app.core.entitlements.models.AccountCapacityLimits
import com.bookclub.app.core.entitlements.models.ClubCapacityLimits
import com.bookclub.app.core.entitlements.models.EntitlementCapabilities
import com.bookclub.app.core.entitlements.models.EntitlementPerk
import com.bookclub.app.core.entitlements.models.EntitlementPerks
import com.bookclub.app.core.entitlements.models.EntitledClubCapacity
import com.bookclub.app.core.entitlements.services.EntitlementService
import com.bookclub.app.core.entitlements.services.EntitlementFetching
import com.bookclub.app.core.entitlements.store.EntitlementStore
import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.product.ProductRepositoryTestBase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import mockwebserver3.MockResponse
import okhttp3.OkHttpClient

class EntitlementStoreTests : ProductRepositoryTestBase() {
    @Test
    fun serviceReadsTheServerProjectionWithoutLocalTierInference() = runBlocking {
        server.enqueue(
            MockResponse.Builder().code(200).body(
                """{"perks":{"advancedStats":false,"retrospectiva":true,"libraryImport":false},"account":{"limits":{"maxOpenOwnedClubs":7,"maxTotalMemberships":11}},"clubs":[{"clubId":"club-1","limits":{"maxMembershipsPerClub":18,"maxAvailableClubBooks":9}}]}""",
            ).build(),
        )
        val service = EntitlementService(ApiClient(server.url("/"), OkHttpClient(), credentials))

        val value = service.getCapabilities()

        assertFalse(value.perks.advancedStats)
        assertTrue(value.perks.retrospectiva)
        assertFalse(value.perks.libraryImport)
        assertEquals(7, value.account.limits.maxOpenOwnedClubs)
        assertEquals(18, value.clubs.single().limits.maxMembershipsPerClub)
        val request = server.takeRequest()
        assertEquals("GET", request.method)
        assertEquals("/v1/entitlements", request.url.encodedPath)
        assertNull(request.url.query)
    }

    @Test
    fun nonForcedRefreshFetchesFreshProjectionEvenWhenOneIsCached() = runBlocking {
        var count = 0
        val service = object : EntitlementFetching {
            override suspend fun getCapabilities(): EntitlementCapabilities = capabilities().copy(
                account = EntitlementCapabilities.Account(AccountCapacityLimits(maxOpenOwnedClubs = ++count, maxTotalMemberships = 4)),
            )
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = EntitlementStore(service, { "reader" }, scope)

        store.refresh()
        store.refresh()

        assertEquals(2, count)
        assertEquals(2, store.snapshot?.account?.limits?.maxOpenOwnedClubs)
        scope.cancel()
    }

    @Test
    fun rejectedPerkDisablesOnlyThatEffectiveFlag() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = EntitlementStore(object : EntitlementFetching {
            override suspend fun getCapabilities() = capabilities()
        }, { "reader" }, scope)

        store.refresh()
        store.reject(EntitlementPerk.LibraryImport)

        assertEquals(
            EntitlementPerks(advancedStats = true, retrospectiva = true, libraryImport = false),
            store.snapshot?.perks,
        )
        assertEquals(6, store.snapshot?.account?.limits?.maxTotalMemberships)
        assertEquals(3, store.snapshot?.clubs?.single()?.limits?.maxAvailableClubBooks)
        scope.cancel()
    }

    @Test
    fun oldAccountResponseCannotPublishIntoNewSession() = runBlocking {
        var account = "first"
        val oldStarted = CompletableDeferred<Unit>()
        val releaseOld = CompletableDeferred<EntitlementCapabilities>()
        var calls = 0
        val service = object : EntitlementFetching {
            override suspend fun getCapabilities(): EntitlementCapabilities {
                calls += 1
                return if (calls == 1) {
                    oldStarted.complete(Unit)
                    releaseOld.await()
                } else {
                    capabilities().copy(account = EntitlementCapabilities.Account(AccountCapacityLimits(9, 10)))
                }
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = EntitlementStore(service, { account }, scope)
        val firstRefresh = async { store.refresh() }
        withTimeout(2_000) { oldStarted.await() }

        account = "second"
        store.clearForSessionLoss()
        store.refresh()
        releaseOld.complete(capabilities().copy(account = EntitlementCapabilities.Account(AccountCapacityLimits(1, 2))))
        firstRefresh.await()

        assertEquals(9, store.snapshot?.account?.limits?.maxOpenOwnedClubs)
        assertEquals(10, store.snapshot?.account?.limits?.maxTotalMemberships)
        assertFalse(store.state.value.isRefreshing)
        scope.cancel()
    }

    @Test
    fun acceptedMutationFencesAnInFlightRefreshAndSchedulesFreshProjection() = runBlocking {
        val oldStarted = CompletableDeferred<Unit>()
        val releaseOld = CompletableDeferred<EntitlementCapabilities>()
        var calls = 0
        val service = object : EntitlementFetching {
            override suspend fun getCapabilities(): EntitlementCapabilities {
                calls += 1
                return if (calls == 1) {
                    oldStarted.complete(Unit)
                    releaseOld.await()
                } else capabilities().copy(
                    account = EntitlementCapabilities.Account(AccountCapacityLimits(8, 10)),
                )
            }
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = EntitlementStore(service, { "reader" }, scope)
        val oldRefresh = async { store.refresh() }
        withTimeout(2_000) { oldStarted.await() }

        store.refreshAfterMutation()
        releaseOld.complete(capabilities().copy(account = EntitlementCapabilities.Account(AccountCapacityLimits(1, 1))))
        oldRefresh.await()
        withTimeout(2_000) { store.state.first { it.snapshot?.account?.limits?.maxOpenOwnedClubs == 8 } }

        assertEquals(2, calls)
        assertFalse(store.state.value.isRefreshing)
        scope.cancel()
    }

    private fun capabilities() = EntitlementCapabilities(
        perks = EntitlementPerks(advancedStats = true, retrospectiva = true, libraryImport = true),
        account = EntitlementCapabilities.Account(AccountCapacityLimits(2, 6)),
        clubs = listOf(EntitledClubCapacity("club-1", ClubCapacityLimits(5, 3))),
    )
}
