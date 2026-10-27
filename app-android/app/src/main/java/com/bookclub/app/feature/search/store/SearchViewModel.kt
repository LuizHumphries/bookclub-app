package com.bookclub.app.feature.search.store

import com.bookclub.app.core.auth.pendingmutations.PendingMutationAccountScope
import com.bookclub.app.core.auth.pendingmutations.PendingMutationIntentDescriptor
import com.bookclub.app.core.auth.pendingmutations.PendingMutationJournal
import com.bookclub.app.core.auth.pendingmutations.PendingMutationPhase
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.library.store.LibraryStore
import com.bookclub.app.feature.library.store.markMutationReconciliationRequired
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.search.models.BookSearchPage
import com.bookclub.app.feature.search.services.BookSearchService
import com.bookclub.app.feature.userbook.models.APIUserBook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

/** Compose's immutable observation adapter for the state owned by iOS SearchViewModel. */
data class SearchViewState(
    val term: String = "",
    val submittedTerm: String = "",
    val results: List<BookSearchItem> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null,
    val addedIDs: Set<String> = emptySet(),
    val addingID: String? = null,
    val addErrorMessage: String? = null,
    val addedBook: APIUserBook? = null,
)

/** Search, provider-add, and the single-use book handoff owned by the Search feature. */
class SearchViewModel(
    service: BookSearchService? = null,
    libraryStore: LibraryStore? = null,
    pendingMutationJournal: PendingMutationJournal? = null,
    accountID: String? = null,
    pendingMutationAccountScope: PendingMutationAccountScope? = null,
    private val now: () -> Long = System::currentTimeMillis,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
    private val productCopy: ProductCopy? = null,
) {
    private val service = service
    private val libraryStore = libraryStore
    private val pendingMutationJournal = pendingMutationJournal
    private val scope = scope
    private val initialAccountID = normalizeAccountID(accountID)
    private val accountScope = pendingMutationAccountScope
        ?: if (pendingMutationJournal != null || initialAccountID != null) {
            PendingMutationAccountScope(initialAccountID, pendingMutationJournal)
        } else {
            null
        }
    private var standaloneAccountID = initialAccountID
    private var standaloneAccountEpoch = 0L
    private var searchGeneration = 0L
    private var page = 1
    private var hasNextPage = false
    private var searchJob: Job? = null
    private val pendingAddMutationIDs = mutableMapOf<String, String>()
    private val cachedPages = mutableMapOf<String, MutableMap<Int, CachedPage>>()
    private val mutableState = MutableStateFlow(SearchViewState())

    val state: StateFlow<SearchViewState> = mutableState.asStateFlow()
    val canLoadMore: Boolean get() = hasNextPage && !mutableState.value.isSearching && !mutableState.value.isLoadingMore

    private data class CachedPage(val page: BookSearchPage, val storedAt: Long)

    /** Search pages carry live community ratings, so cached pages expire after one minute. */
    private fun cachedPage(query: String, page: Int): BookSearchPage? {
        val entry = cachedPages[query]?.get(page) ?: return null
        if (now() - entry.storedAt < CACHED_PAGE_LIFETIME_MILLIS) return entry.page
        cachedPages[query]?.remove(page)
        return null
    }

    private fun storePage(result: BookSearchPage, query: String, page: Int) {
        cachedPages.getOrPut(query) { mutableMapOf() }[page] = CachedPage(result, now())
    }

    fun item(withID: String): BookSearchItem? = mutableState.value.results.firstOrNull { it.id == withID }

    fun makeSecondarySearchModel(): SearchViewModel = SearchViewModel(
        service = service,
        libraryStore = libraryStore,
        pendingMutationJournal = pendingMutationJournal,
        accountID = initialAccountID,
        pendingMutationAccountScope = accountScope,
        now = now,
        scope = scope,
        productCopy = productCopy,
    )

    fun searchImmediately(forQuery: String, language: ProductLanguage) {
        mutableState.update { it.copy(term = forQuery) }
        submit(language)
    }

    fun isAdded(item: BookSearchItem): Boolean {
        if (item.id in mutableState.value.addedIDs) return true
        return libraryStore?.books?.any { entry ->
            if (item.bookID != null && item.bookID == entry.book.id) return@any true
            val externalID = item.externalId?.takeIf(String::isNotEmpty) ?: return@any false
            val libraryExternalID = entry.book.externalId?.takeIf(String::isNotEmpty) ?: return@any false
            externalID == libraryExternalID
        } == true
    }

    fun isAdding(item: BookSearchItem): Boolean = mutableState.value.addingID == item.id

    val isAddingAny: Boolean get() = mutableState.value.addingID != null || mutableState.value.addedBook != null

    /** The shell consumes this handoff after inserting it into LibraryStore and routing to the book. */
    fun consumeAddedBook(): APIUserBook? {
        val added = mutableState.value.addedBook ?: return null
        mutableState.update { it.copy(addedBook = null, addingID = null) }
        if (libraryStore != null) {
            mutableState.update { it.copy(addedIDs = it.addedIDs - added.book.id - listOfNotNull(added.book.externalId)) }
        }
        return added
    }

    fun clearPendingMutationJournal() {
        pendingAddMutationIDs.clear()
        pendingMutationJournal?.clear(activeAccountID.orEmpty())
    }

    fun bindPendingMutationAccount(accountID: String?) {
        val normalized = normalizeAccountID(accountID)
        accountScope?.bind(normalized)
        if (accountScope == null && standaloneAccountID != normalized) {
            standaloneAccountID = normalized
            standaloneAccountEpoch += 1L
        }
        pendingAddMutationIDs.clear()
    }

    fun recoverablePendingMutations() =
        activeAccountID?.let { pendingMutationJournal?.recoverableIntents(it) }.orEmpty()

    fun clearPendingMutationMemoryAfterReconciliation() {
        pendingAddMutationIDs.clear()
    }

    fun termChanged(value: String, language: ProductLanguage) {
        val trimmed = value.trim()
        searchJob?.cancel()
        val generation = ++searchGeneration
        mutableState.update { current ->
            val shouldClear = trimmed.length < MINIMUM_QUERY_LENGTH
            current.copy(
                term = value,
                submittedTerm = if (shouldClear) "" else current.submittedTerm,
                results = if (shouldClear) emptyList() else current.results,
                errorMessage = null,
                isSearching = false,
                isLoadingMore = false,
            )
        }
        if (trimmed.length < MINIMUM_QUERY_LENGTH) return
        searchJob = scope.launch {
            delay(SEARCH_DEBOUNCE_MILLIS)
            run(query = trimmed, language = language, generation = generation)
        }
    }

    /** The keyboard search key skips the debounce. */
    fun submit(language: ProductLanguage) {
        val query = mutableState.value.term.trim()
        if (query.isEmpty()) return
        searchJob?.cancel()
        val generation = ++searchGeneration
        searchJob = scope.launch { run(query, language, generation) }
    }

    fun loadMore(language: ProductLanguage) {
        if (!canLoadMore) return
        val query = mutableState.value.submittedTerm
        if (query.isEmpty()) return
        val generation = searchGeneration
        val nextPage = page + 1
        mutableState.update { it.copy(isLoadingMore = true, errorMessage = null) }
        scope.launch {
            try {
                val result = cachedPage(query, nextPage) ?: requireNotNull(service) {
                    "Search service is unavailable"
                }.search(query, nextPage).also { storePage(it, query, nextPage) }
                currentCoroutineContext().ensureActive()
                if (generation != searchGeneration || mutableState.value.submittedTerm != query) return@launch
                page = result.page
                hasNextPage = result.hasNextPage
                mutableState.update { it.copy(results = it.results + result.items) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (generation == searchGeneration && mutableState.value.submittedTerm == query) {
                    mutableState.update { it.copy(errorMessage = message(error, language)) }
                }
            } finally {
                if (generation == searchGeneration) mutableState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun add(item: BookSearchItem, language: ProductLanguage) {
        val copy = productCopy
        if (isAdded(item)) {
            mutableState.update { it.copy(addErrorMessage = null) }
            return
        }
        val externalID = item.externalId?.takeIf(String::isNotBlank)
        if (service == null || externalID == null || !item.isAddable) {
            mutableState.update { it.copy(addErrorMessage = copy?.text("searchAddFailed", language)) }
            return
        }
        val before = mutableState.value
        if (before.addingID != null || before.addedBook != null) return
        val accountID = activeAccountID
        val epoch = accountEpoch
        val intent = PendingMutationIntentDescriptor.searchAdd(itemID = item.id, externalID = externalID)
        if (pendingMutationJournal?.isExpired(intent, accountID.orEmpty()) == true) {
            libraryStore?.markMutationReconciliationRequired()
            mutableState.update { it.copy(addErrorMessage = copy?.text("searchAddFailed", language)) }
            return
        }
        val mutationID = pendingAddMutationIDs[item.id]
            ?: pendingMutationJournal?.mutationID(intent, accountID.orEmpty())
            ?: UUID.randomUUID().toString()
        pendingAddMutationIDs[item.id] = mutationID
        pendingMutationJournal?.save(mutationID, intent, accountID.orEmpty(), Instant.ofEpochMilli(now()))
        mutableState.update { it.copy(addingID = item.id, addErrorMessage = null) }
        scope.launch {
            try {
                val added = service.addToLibrary(item.source.rawValue, externalID, mutationID)
                if (!isCurrentAccount(accountID, epoch)) return@launch
                mutableState.update { it.copy(addedIDs = it.addedIDs + item.id, addedBook = added) }
                pendingAddMutationIDs.remove(item.id)
                pendingMutationJournal?.mark(mutationID, intent, accountID.orEmpty(), PendingMutationPhase.Completed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (!isCurrentAccount(accountID, epoch)) return@launch
                mutableState.update { it.copy(addErrorMessage = message(error, language, add = true)) }
            } finally {
                if (isCurrentAccount(accountID, epoch)) {
                    mutableState.update { current ->
                        if (current.addingID == item.id) current.copy(addingID = null) else current
                    }
                }
            }
        }
    }

    /** Invalidates in-flight search work when the authenticated shell is reset. */
    fun resetForSignOut() {
        searchJob?.cancel()
        searchJob = null
        searchGeneration += 1L
        pendingAddMutationIDs.clear()
        mutableState.value = SearchViewState()
        page = 1
        hasNextPage = false
    }

    private suspend fun run(query: String, language: ProductLanguage, generation: Long) {
        if (service == null) {
            if (generation == searchGeneration) {
                page = 1
                hasNextPage = false
                mutableState.update {
                    it.copy(
                        submittedTerm = query,
                        results = emptyList(),
                        isSearching = false,
                        errorMessage = productCopy?.text("searchFailed", language),
                    )
                }
            }
            return
        }
        cachedPage(query, 1)?.let { cached ->
            if (generation == searchGeneration) {
                page = cached.page
                hasNextPage = cached.hasNextPage
                mutableState.update {
                    it.copy(
                        submittedTerm = query,
                        results = cached.items,
                        isSearching = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
            }
            return
        }
        if (generation != searchGeneration) return
        mutableState.update { it.copy(isSearching = true, errorMessage = null) }
        try {
            val result = service.search(query, 1)
            currentCoroutineContext().ensureActive()
            if (generation != searchGeneration) return
            storePage(result, query, 1)
            page = result.page
            hasNextPage = result.hasNextPage
            mutableState.update {
                it.copy(
                    submittedTerm = query,
                    results = result.items,
                    isSearching = false,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (generation != searchGeneration) return
            page = 1
            hasNextPage = false
            mutableState.update {
                it.copy(
                    submittedTerm = query,
                    results = emptyList(),
                    isSearching = false,
                    isLoadingMore = false,
                    errorMessage = message(error, language),
                )
            }
        }
    }

    private fun message(error: Throwable, language: ProductLanguage, add: Boolean = false): String? {
        val copy = productCopy ?: return null
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        return when (code) {
            "BAD_GATEWAY", "BOOK_PROVIDER_UNAVAILABLE" -> copy.text("searchProviderDown", language)
            "BOOK_EDITION_UNAVAILABLE" -> copy.text("searchEditionUnavailable", language)
            "PAGE_COUNT_EXCEEDED" -> copy.text("apiErrorPageCountExceeded", language)
            "UNPROCESSABLE_ENTITY" -> copy.text("searchNoPageCount", language)
            "BOOK_METADATA_INVALID" -> copy.text("searchMetadataInvalid", language)
            else -> copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(if (add) "searchAddFailed" else "searchFailed", language),
            )
        }
    }

    private fun isCurrentAccount(accountID: String?, epoch: Long): Boolean =
        activeAccountID == accountID && accountEpoch == epoch

    private val activeAccountID: String?
        get() = if (accountScope != null) accountScope.accountID else standaloneAccountID
    private val accountEpoch: Long
        get() = if (accountScope != null) accountScope.epoch else standaloneAccountEpoch

    private companion object {
        const val SEARCH_DEBOUNCE_MILLIS = 400L
        const val MINIMUM_QUERY_LENGTH = 2
        const val CACHED_PAGE_LIFETIME_MILLIS = 60_000L

        fun normalizeAccountID(value: String?): String? = value?.trim()?.takeIf(String::isNotEmpty)
    }
}
