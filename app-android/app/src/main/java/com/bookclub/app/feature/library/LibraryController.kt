package com.bookclub.app.feature.library

import com.bookclub.app.feature.userbook.models.APIUserBook
import com.bookclub.app.app.*
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.ProductRepository
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.core.product.changelog.*
import com.bookclub.app.core.product.clubs.*
import com.bookclub.app.core.product.library.*
import com.bookclub.app.core.product.reactions.*
import com.bookclub.app.core.product.safety.*
import com.bookclub.app.core.product.userbook.*
import com.bookclub.app.feature.library.models.LibraryBook
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class LibraryController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
    private val copy: ProductCopy,
    private val mutationIntents: MutationIntentStore,
    helpers: SessionHelpers,
    host: LibraryHost,
) : SessionHelpers by helpers, LibraryHost by host {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    fun selectLibraryFilter(filter: LibraryFilter) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(filter = filter)
                )
            )
        }
    }

    fun setLibraryGrid(showsGrid: Boolean) {
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(showsGrid = showsGrid)
                )
            )
        }
    }

    fun removeBook(userBookId: String) {
        if (userBookId in mutableState.value.product.library.mutatingIds) return
        val intent = userBookDeleteIntent(userBookId)
        val mutationId = mutationIdOrNull(intent) ?: return
        setLibraryMutation(userBookId, true)
        viewModelScope.launch {
            sessionRunCatching { productRepository.deleteUserBook(userBookId, mutationId) }
                .onSuccess {
                    mutationIntents.complete(intent)
                    refreshClubProjectionsAfterLibraryMutation(userBookId)
                    mutableState.update { current ->
                        popDetail(current).copy(
                            product = current.product.copy(
                                library = current.product.library.copy(
                                    entries = current.product.library.entries.filterNot { it.id == userBookId },
                                    mutatingIds = current.product.library.mutatingIds - userBookId,
                                ),
                                sheet = null,
                                sheetBackStack = emptyList(),
                            )
                        )
                    }
                }
                .onFailure { error ->
                    mutationIntents.fail(intent, error)
                    setLibraryError(userBookId, error, "bookUpdateFailed")
                }
        }
    }

    /** Adds the selected ClubBook to the personal shelf without starting a ClubReading.
     * Shared-reading membership is a separate server decision exposed by the round screen.
     */
    fun addClubBookToLibrary(source: String, externalId: String) {
        if (!BookSearchItem.Source.isProvider(source)) return
        val normalizedExternalId = externalId.trim()
        if (normalizedExternalId.isEmpty()) return
        val library = mutableState.value.product.library
        if (library.addingExternalBookId != null) return
        if (library.entries.any {
                it.book.source == source && it.book.externalId == normalizedExternalId
            }) return

        val intent = userBookAddIntent(normalizedExternalId)
        val mutationId = mutationIdOrNull(intent) ?: return
        mutableState.update { current ->
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        addingExternalBookId = normalizedExternalId,
                        externalBookAddError = null,
                    )
                )
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.addUserBook(
                    source = source,
                    externalId = normalizedExternalId,
                    mutationId = mutationId,
                )
            }.onSuccess { userBook ->
                mutationIntents.complete(intent)
                insertUserBook(userBook)
                refreshClubProjectionsAfterLibraryMutation(userBook.id)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = null,
                            )
                        )
                    )
                }
            }.onFailure { error ->
                mutationIntents.fail(intent, error)
                mutableState.update { current ->
                    current.copy(
                        product = current.product.copy(
                            library = current.product.library.copy(
                                addingExternalBookId = null,
                                externalBookAddError = copy.apiErrorMessage(
                                    code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)
                                        ?.code
                                        ?.rawValue,
                                    language = current.language,
                                    fallback = copy.text("searchAddFailed", current.language),
                                ),
                            )
                        )
                    )
                }
            }
        }
    }

    internal fun joinLibrary(
        userBooks: List<APIUserBook>,
        records: List<ReadingRecord>,
    ): List<LibraryBook> {
        val grouped = records.groupBy(ReadingRecord::userBookId)
        return userBooks.map { userBook ->
            val history = grouped[userBook.id].orEmpty().sortedByDescending(ReadingRecord::updatedAt)
            LibraryBook(userBook, history.firstOrNull(), history)
        }.sortedWith(compareByDescending<LibraryBook> { it.lastActivity })
    }

    internal fun preserveHydratedNotes(
        fresh: List<LibraryBook>,
        previous: List<LibraryBook>,
    ): List<LibraryBook> = fresh.map { entry ->
        val old = previous.firstOrNull { it.id == entry.id }
        if (entry.userBook.annotations == null && old?.notesLoaded == true
        ) {
            entry.copy(userBook = entry.userBook.copy(
                notes = old.userBook.notes,
                annotations = old.userBook.annotations,
            ))
        } else {
            entry
        }
    }

    internal fun insertUserBook(userBook: APIUserBook) {
        mutableState.update { current ->
            val existing = current.product.library.entries.firstOrNull { it.id == userBook.id }
            val entry = existing?.copy(userBook = userBook)
                ?: LibraryBook(userBook, record = null, history = emptyList())
            current.copy(
                product = current.product.copy(
                    library = current.product.library.copy(
                        entries = listOf(entry) + current.product.library.entries.filterNot { it.id == userBook.id }
                    )
                )
            )
        }
    }
}
