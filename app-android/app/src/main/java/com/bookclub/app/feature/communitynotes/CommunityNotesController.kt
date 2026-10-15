package com.bookclub.app.feature.communitynotes

import com.bookclub.app.app.COMMUNITY_NOTES_SHEET_PAGE_SIZE
import com.bookclub.app.app.CommunityNotesPhase
import com.bookclub.app.app.CommunityNotesUiState
import com.bookclub.app.app.SessionStore
import com.bookclub.app.app.sessionRunCatching
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.core.product.communitynotes.CommunityNote
import com.bookclub.app.core.product.ProductRepository
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class CommunityNotesController(
    private val store: SessionStore,
    private val productRepository: ProductRepository,
) {
    private val mutableState = store.mutableState
    private val viewModelScope = store.scope

    val communityNotesGenerations = mutableMapOf<String, Long>()
    private val communityNotesSheetTokens = mutableMapOf<String, Long>()

    /** Notes and reviews page separately, so a reviews list lives under its own key. */
    private fun communityNotesKey(bookId: String, kind: String?) = if (kind == null) bookId else "$bookId#$kind"

    /** Starts over from page one. A reload makes any older in-flight request stale. */
    fun loadCommunityNotes(bookId: String, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        val generation = (communityNotesGenerations[key] ?: 0L) + 1L
        communityNotesGenerations[key] = generation
        updateCommunityNotes(key) {
            it.copy(
                phase = CommunityNotesPhase.Loading,
                sheetPage = 1,
                isLoadingSheet = false,
                sheetFailed = false,
            )
        }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listBookCommunityNotes(bookId, 1, COMMUNITY_NOTES_PAGE_SIZE, kind)
            }.onSuccess { page ->
                if (communityNotesGenerations[key] != generation) return@onSuccess
                val notes = page.items.distinctBy(CommunityNote::noteId)
                updateCommunityNotes(key) {
                    it.copy(
                        notes = notes,
                        phase = CommunityNotesPhase.Loaded,
                        hasNextPage = page.hasNextPage,
                        total = page.total,
                        sheetNotes = notes,
                        sheetHasNextPage = page.hasNextPage,
                    )
                }
            }.onFailure { error ->
                if (communityNotesGenerations[key] != generation) return@onFailure
                settleCommunityNotesFailure(key, error, isFirstPage = true)
            }
        }
    }

    /** Reopens the sheet on the cached first page so a page the reader left on never reappears. */
    fun resetCommunityNotesSheet(bookId: String, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        // A page still in flight from the last time the sheet was open must not land on this one.
        communityNotesSheetTokens[key] = (communityNotesSheetTokens[key] ?: 0L) + 1L
        updateCommunityNotes(key) {
            it.copy(
                sheetNotes = it.notes,
                sheetPage = 1,
                sheetHasNextPage = it.hasNextPage,
                sheetFailed = false,
                isLoadingSheet = false,
            )
        }
    }

    /** Shows one page of the "See more notes" sheet; the page that was showing stays until the new one arrives. */
    fun loadCommunityNotesPage(bookId: String, page: Int, kind: String? = null) {
        val key = communityNotesKey(bookId, kind)
        val state = mutableState.value.product.communityNotes[key] ?: return
        if (state.phase != CommunityNotesPhase.Loaded || state.isLoadingSheet) return
        if (page < 1 || page > state.sheetPageCount) return
        val generation = communityNotesGenerations[key] ?: return
        val sheetToken = communityNotesSheetTokens[key] ?: 0L
        updateCommunityNotes(key) { it.copy(isLoadingSheet = true, sheetFailed = false) }
        viewModelScope.launch {
            sessionRunCatching {
                productRepository.listBookCommunityNotes(bookId, page, COMMUNITY_NOTES_PAGE_SIZE, kind)
            }.onSuccess { response ->
                if (communityNotesGenerations[key] != generation || (communityNotesSheetTokens[key] ?: 0L) != sheetToken) return@onSuccess
                updateCommunityNotes(key) {
                    val refreshed = it.copy(
                        sheetNotes = response.items.distinctBy(CommunityNote::noteId),
                        sheetHasNextPage = response.hasNextPage,
                        total = response.total ?: it.total,
                        isLoadingSheet = false,
                    )
                    // A smaller total (notes unshared meanwhile) must not leave "Page 3 of 1".
                    refreshed.copy(
                        sheetPage = if (refreshed.total == null) {
                            response.page
                        } else {
                            response.page.coerceIn(1, refreshed.sheetPageCount)
                        },
                    )
                }
            }.onFailure { error ->
                if (communityNotesGenerations[key] != generation || (communityNotesSheetTokens[key] ?: 0L) != sheetToken) return@onFailure
                updateCommunityNotes(key) { it.copy(isLoadingSheet = false) }
                settleCommunityNotesFailure(key, error, isFirstPage = false)
            }
        }
    }

    /** A 404 is terminal: the book is gone, so nothing already shown for it is kept. */
    private fun settleCommunityNotesFailure(key: String, error: Throwable, isFirstPage: Boolean) {
        val code = ((error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus)?.code?.rawValue
        updateCommunityNotes(key) { current ->
            when {
                code == "NOT_FOUND" -> current.copy(
                    notes = emptyList(),
                    sheetNotes = emptyList(),
                    hasNextPage = false,
                    phase = CommunityNotesPhase.NotFound,
                )
                isFirstPage -> current.copy(
                    notes = emptyList(),
                    sheetNotes = emptyList(),
                    hasNextPage = false,
                    phase = CommunityNotesPhase.Failed,
                )
                else -> current.copy(sheetFailed = true)
            }
        }
    }

    private fun updateCommunityNotes(key: String, transform: (CommunityNotesUiState) -> CommunityNotesUiState) {
        mutableState.update { current ->
            val notes = current.product.communityNotes
            current.copy(
                product = current.product.copy(
                    communityNotes = notes + (key to transform(notes[key] ?: CommunityNotesUiState())),
                )
            )
        }
    }

    private companion object {
        const val COMMUNITY_NOTES_PAGE_SIZE = COMMUNITY_NOTES_SHEET_PAGE_SIZE
    }
}
