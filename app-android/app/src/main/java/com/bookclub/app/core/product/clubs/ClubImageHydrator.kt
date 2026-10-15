package com.bookclub.app.core.product.clubs

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.badges.*
import com.bookclub.app.core.product.catalog.*
import com.bookclub.app.core.product.communitynotes.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.sharedreading.*
import com.bookclub.app.core.product.userbook.*
import java.util.LinkedHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Shared Club image hydration for the Club repositories: one revision-keyed cache and one concurrency bound.
 */
internal class ClubImageHydrator(private val client: ApiClient) {
    /*
     * Club image references contain the server's updatedAt revision. Keeping a small
     * revision-keyed cache avoids downloading the same original for Home and Club detail,
     * while the bound prevents a few large originals from becoming an unbounded heap cache.
     */
    private val clubImageCache = object : LinkedHashMap<String, String>(CLUB_IMAGE_CACHE_LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > CLUB_IMAGE_CACHE_LIMIT
    }

    private val clubImageCacheLock = Any()

    private val clubImageLoadSemaphore = Semaphore(CLUB_IMAGE_MAX_CONCURRENCY)

    suspend fun getClubImage(clubId: String, revision: String? = null): ClubImageResponse =
        client.executeDecoded(
            operation = OperationId.GET_CLUB_IMAGE,
            pathParameters = mapOf("clubId" to clubId),
            queryParameters = revision?.let { listOf("v" to it) }.orEmpty(),
        )

    /**
     * Hydrates only the API's own versioned Club image route. External image URLs and
     * data URLs remain untouched, so this boundary never sends a bearer token to an
     * arbitrary host. A failed optional image request leaves the Club usable and stores
     * the compact reference in the Club projection so the UI renders its normal placeholder
     * while a later authoritative reload can try the current revision again.
     */
    suspend fun hydrateClubImage(club: Club): Club {
        if (club.isRestricted) return club.copy(image = null)
        val reference = club.image?.takeIf { it.isManagedClubImageReference(club.id) } ?: return club
        val cached = synchronized(clubImageCacheLock) { clubImageCache[reference] }
        if (cached != null) return club.copy(image = cached)

        val image = try {
            clubImageLoadSemaphore.withPermit {
                getClubImage(club.id).image
            }
        } catch (_: CancellationException) {
            // Artwork is optional after the authoritative Club response has landed. A
            // request invalidated during this second stage must leave the compact route
            // available for the normal placeholder/reload path.
            return club
        } catch (_: Throwable) {
            return club
        }
        synchronized(clubImageCacheLock) { clubImageCache[reference] = image }
        return club.copy(image = image)
    }

    suspend fun hydrateClubSummaries(summaries: List<ClubSummary>): List<ClubSummary> = coroutineScope {
        summaries.map { summary ->
            async { summary.copy(club = hydrateClubImage(summary.club)) }
        }.awaitAll()
    }

    private fun String.isManagedClubImageReference(clubId: String): Boolean {
        val prefix = "/v1/clubs/$clubId/image"
        return this == prefix || (startsWith("$prefix?v=") && substringAfter("?v=").isNotEmpty() &&
            !substringAfter("?v=").contains('&') && !substringAfter("?v=").contains('#'))
    }

    private companion object {
        const val CLUB_IMAGE_CACHE_LIMIT = 4
        const val CLUB_IMAGE_MAX_CONCURRENCY = 4
    }
}
