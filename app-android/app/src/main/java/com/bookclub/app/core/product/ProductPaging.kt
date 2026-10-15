package com.bookclub.app.core.product

import com.bookclub.app.core.network.ApiClient
import com.bookclub.app.core.network.OperationId
import com.bookclub.app.core.network.executeDecoded
import com.bookclub.app.core.product.ProductRepository.Companion.MAX_PAGES
import com.bookclub.app.core.product.catalog.PagedResponse

/** Page-walking shared by the product repositories: every paginated response must make identity progress. */
internal class ProductPaging(private val client: ApiClient) {
    suspend inline fun <reified T> allPages(
        operation: OperationId,
        pathParameters: Map<String, String> = emptyMap(),
        pageLimit: Int,
        noinline itemIdentity: (T) -> String,
    ): List<T> {
        require(pageLimit > 0) { "pageLimit must be positive" }
        val maximumPages = pageLimit.coerceAtMost(MAX_PAGES)
        val result = mutableListOf<T>()
        val seenItemIdentities = mutableSetOf<String>()
        var page = 1
        while (page <= maximumPages) {
            val response: PagedResponse<T> = client.executeDecoded(
                operation = operation,
                pathParameters = pathParameters,
                queryParameters = listOf("page" to page.toString(), "limit" to "100"),
            )
            if (response.page != page) {
                throw ProductPaginationException(
                    "${operation.wireName} returned page ${response.page}; expected $page"
                )
            }
            validatePageProgress(operation.wireName, page, response.items, seenItemIdentities, itemIdentity)
            result += response.items
            if (!response.hasNextPage) break
            if (response.items.isEmpty()) {
                throw ProductPaginationException(
                    "${operation.wireName} returned an empty page with hasNextPage=true"
                )
            }
            if (page == maximumPages) {
                throw ProductPaginationException(
                    "${operation.wireName} exceeded the $MAX_PAGES page safety limit"
                )
            }
            page += 1
        }
        return result
    }

    /**
     * A truthful page number is not enough: a broken cursor can repeat page contents forever.
     * Every paginated product response must make identity progress across pages.
     */
    fun <T> validatePageProgress(
        operation: String,
        page: Int,
        items: List<T>,
        seenItemIdentities: MutableSet<String>,
        itemIdentity: (T) -> String,
    ) {
        val identities = items.map(itemIdentity)
        if (identities.any(String::isBlank)) {
            throw ProductPaginationException("$operation returned an item without a stable identity on page $page")
        }
        if (identities.size != identities.toSet().size) {
            throw ProductPaginationException("$operation returned duplicate item identities on page $page")
        }
        if (identities.any(seenItemIdentities::contains)) {
            throw ProductPaginationException("$operation returned an item from an earlier page on page $page")
        }
        seenItemIdentities += identities
    }
}
