package com.bookclub.app.feature.search

import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AuthorBooksUiState
import com.bookclub.app.app.MutationIntent
import com.bookclub.app.app.MutationIntentStore
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.item
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.app.userBookAddIntent
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.feature.userbook.models.APIUserBook
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class SearchController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    private val mutationIdOrNull: (MutationIntent) -> String?,
    private val insertUserBook: (APIUserBook) -> Unit,
    private val refreshClubProjectionsAfterLibraryMutation: (String) -> Unit,
    private val openDetail: (AppRoute) -> Unit,
    private val showSheet: (ProductSheet) -> Unit,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    var searchJob: Job? = null
    var searchGeneration = 0L
    var authorSearchJob: Job? = null
    var authorSearchGeneration = 0L

    fun updateSearchTerm(value: String) {
        searchGeneration += 1
        val generation = searchGeneration
        searchJob?.cancel()
        mutableState.update { current ->
            val clear = value.trim().length < 2
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        term = value,
                        submittedTerm = if (clear) "" else current.product.search.submittedTerm,
                        results = if (clear) emptyList() else current.product.search.results,
                        errorMessage = null,
                        isSearching = false,
                    )
                )
            )
        }
        val term = value.trim()
        if (term.length < 2) return
        searchJob = viewModelScope.launch {
            delay(400)
            runSearch(term, generation)
        }
    }

    fun submitSearch() {
        val term = mutableState.value.product.search.term.trim()
        if (term.isEmpty()) return
        searchGeneration += 1
        val generation = searchGeneration
        searchJob?.cancel()
        searchJob = viewModelScope.launch { runSearch(term, generation) }
    }

    fun loadMoreSearch() {
        val search = mutableState.value.product.search
        if (!search.hasNextPage || search.isSearching || search.isLoadingMore || search.submittedTerm.isEmpty()) return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(isLoadingMore = true, errorMessage = null)
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.searchBooks(search.submittedTerm, search.page + 1)
            }.onSuccess { page ->
                mutableState.update { current ->
                    if (current.product.search.submittedTerm != search.submittedTerm) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                results = current.product.search.results + page.items,
                                page = page.page,
                                hasNextPage = page.hasNextPage,
                                isLoadingMore = false,
                            )
                        )
                    )
                }
            }.onFailure {
                updateSearchFailure(it, loadingMore = true)
            }
        }
    }

    fun openAuthorBooks(author: String) {
        val query = author.trim()
        if (query.isEmpty()) return

        authorSearchGeneration += 1L
        val generation = authorSearchGeneration
        authorSearchJob?.cancel()
        showSheet(ProductSheet.AuthorBooks(query))
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        authorBooks = AuthorBooksUiState(
                            author = query,
                            isSearching = true,
                        )
                    )
                )
            )
        }
        authorSearchJob = viewModelScope.launch {
            runAuthorSearch(query, generation)
        }
    }

    fun loadMoreAuthorBooks() {
        val authorBooks = mutableState.value.product.search.authorBooks
        if (!authorBooks.hasNextPage || authorBooks.isSearching ||
            authorBooks.isLoadingMore || authorBooks.author.isEmpty()
        ) return
        val generation = authorSearchGeneration
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        authorBooks = current.product.search.authorBooks.copy(
                            isLoadingMore = true,
                            errorMessage = null,
                        )
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.searchBooks(authorBooks.author, authorBooks.page + 1)
            }.onSuccess { page ->
                if (generation != authorSearchGeneration) return@onSuccess
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != authorBooks.author) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = active.results + page.items,
                                    page = page.page,
                                    hasNextPage = page.hasNextPage,
                                    isLoadingMore = false,
                                )
                            )
                        )
                    )
                }
            }.onFailure { error ->
                if (generation != authorSearchGeneration) return@onFailure
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = current.product.search.authorBooks.copy(
                                    isLoadingMore = false,
                                    errorMessage = searchError(error, current.language),
                                )
                            )
                        )
                    )
                }
            }
        }
    }

    fun addSearchBook(itemId: String) {
        val state = mutableState.value
        val item = state.product.search.item(withID = itemId) ?: return
        if (state.product.search.addingId != null || !item.isAddable || isSearchBookOwned(item)) return
        val externalId = item.externalId ?: return
        val intent = userBookAddIntent(externalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        addingId = item.id,
                        addErrorMessage = null,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.addUserBook(
                    source = item.source.rawValue,
                    externalId = externalId,
                    mutationId = mutationId,
                )
            }.onSuccess { userBook ->
                mutationIntents.complete(intent)
                insertUserBook(userBook)
                refreshClubProjectionsAfterLibraryMutation(userBook.id)
                mutableState.update { current ->
                    val closesAuthorSheet = current.product.sheet is ProductSheet.AuthorBooks
                    current.copy(
                        detailRoute = AppRoute.PersonalBook(userBook.id),
                        detailBackStack = emptyList(),
                        product = current.product.copy(
                            search = current.product.search.copy(
                                addingId = null,
                                addedIds = current.product.search.addedIds + item.id,
                            ),
                            sheet = if (closesAuthorSheet) null else current.product.sheet,
                            sheetBackStack = if (closesAuthorSheet) {
                                emptyList()
                            } else {
                                current.product.sheetBackStack
                            },
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                addingId = null,
                                addErrorMessage = searchError(error, current.language, add = true),
                            )
                        )
                    )
                }
            }
        }
    }

    fun openSearchDetail(itemId: String) {
        if (mutableState.value.product.search.item(withID = itemId) == null) return
        mutableState.update { current ->
            val closesAuthorSheet = current.product.sheet is ProductSheet.AuthorBooks
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(detailItemId = itemId),
                    sheet = if (closesAuthorSheet) null else current.product.sheet,
                    sheetBackStack = if (closesAuthorSheet) {
                        emptyList()
                    } else {
                        current.product.sheetBackStack
                    },
                )
            )
        }
        openDetail(AppRoute.SearchBookDetail(itemId))
    }

    private suspend fun runSearch(query: String, generation: Long) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(isSearching = true, errorMessage = null)
                )
            )
        }
        sessionRunCatching { productRepository.searchBooks(query, 1) }
            .onSuccess { page ->
                if (generation != searchGeneration) return@onSuccess
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                submittedTerm = query,
                                results = page.items,
                                page = page.page,
                                hasNextPage = page.hasNextPage,
                                isSearching = false,
                                errorMessage = null,
                            )
                        )
                    )
                }
            }
            .onFailure { error ->
                if (generation != searchGeneration) return@onFailure
                updateSearchFailure(error, loadingMore = false, submittedTerm = query)
            }
    }

    private suspend fun runAuthorSearch(query: String, generation: Long) {
        sessionRunCatching { productRepository.searchBooks(query, 1) }
            .onSuccess { page ->
                if (generation != authorSearchGeneration) return@onSuccess
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != query) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = page.items,
                                    page = page.page,
                                    hasNextPage = page.hasNextPage,
                                    isSearching = false,
                                    errorMessage = null,
                                )
                            )
                        )
                    )
                }
            }.onFailure { error ->
                if (generation != authorSearchGeneration) return@onFailure
                mutableState.update { current ->
                    val active = current.product.search.authorBooks
                    if (active.author != query) return@update current
                    current.copy(
                        product = current.product.copy(
                            search = current.product.search.copy(
                                authorBooks = active.copy(
                                    results = emptyList(),
                                    hasNextPage = false,
                                    isSearching = false,
                                    errorMessage = searchError(error, current.language),
                                )
                            )
                        )
                    )
                }
            }
    }

    private fun updateSearchFailure(
        error: Throwable,
        loadingMore: Boolean,
        submittedTerm: String? = null,
    ) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    search = current.product.search.copy(
                        submittedTerm = submittedTerm ?: current.product.search.submittedTerm,
                        results = if (loadingMore) current.product.search.results else emptyList(),
                        hasNextPage = if (loadingMore) current.product.search.hasNextPage else false,
                        isSearching = false,
                        isLoadingMore = false,
                        errorMessage = searchError(error, current.language),
                    )
                )
            )
        }
    }

    private fun searchError(error: Throwable, language: ProductLanguage, add: Boolean = false): String {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        return when (code) {
            "BAD_GATEWAY" -> copy.text("searchProviderDown", language)
            "PAGE_COUNT_EXCEEDED" -> copy.text("apiErrorPageCountExceeded", language)
            "UNPROCESSABLE_ENTITY" -> copy.text("searchNoPageCount", language)
            else -> copy.apiErrorMessage(
                code = code,
                language = language,
                fallback = copy.text(if (add) "searchAddFailed" else "searchFailed", language),
            )
        }
    }

    private fun isSearchBookOwned(item: BookSearchItem): Boolean = mutableState.value.product.library.entries.any { entry ->
        item.source.rawValue == entry.book.source &&
            (item.bookID?.let { it == entry.book.id } == true ||
                (!item.externalId.isNullOrBlank() && item.externalId == entry.book.externalId))
    }
}
