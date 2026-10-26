package com.bookclub.app.feature.communitynotes.state

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.communitynotes.models.CommunityNote
import com.bookclub.app.feature.communitynotes.models.CommunityNotesPage
import java.util.UUID
import kotlinx.coroutines.CancellationException

/** One book's preview and independent five-review sheet pagination. */
class CommunityNotesModel(
    val bookID: String,
    private val fetch: suspend (String, Int, Int) -> CommunityNotesPage,
) {
    enum class Phase { Idle, Loading, Loaded, Failed, NotFound }

    var notes: List<CommunityNote> by mutableStateOf(emptyList())
        private set
    var phase by mutableStateOf(Phase.Idle)
        private set
    var hasNextPage by mutableStateOf(false)
        private set
    var total: Long? by mutableStateOf(null)
        private set
    var sheetNotes: List<CommunityNote> by mutableStateOf(emptyList())
        private set
    var sheetPage by mutableStateOf(1)
        private set
    var sheetHasNextPage by mutableStateOf(false)
        private set
    var isLoadingSheet by mutableStateOf(false)
        private set
    var sheetFailed by mutableStateOf(false)
        private set

    private var generation = UUID.randomUUID()
    private var sheetGeneration = UUID.randomUUID()

    val sheetPageCount: Int
        get() = total?.let { ((it.toLong() + pageSize - 1) / pageSize).coerceIn(1, maxPage.toLong()).toInt() }
            ?: if (sheetHasNextPage) (sheetPage + 1).coerceAtMost(maxPage) else sheetPage

    suspend fun reload() {
        val token = UUID.randomUUID()
        generation = token
        isLoadingSheet = false
        sheetFailed = false
        phase = Phase.Loading
        try {
            val page = fetch(bookID, 1, pageSize)
            if (token != generation) return
            notes = unique(page.items)
            hasNextPage = page.hasNextPage
            total = page.total
            sheetNotes = notes
            sheetPage = 1
            sheetHasNextPage = page.hasNextPage
            phase = Phase.Loaded
        } catch (error: Exception) {
            if (token != generation) return
            settle(error, isFirstPage = true)
        }
    }

    suspend fun showSheetPage(requested: Int) {
        if (phase != Phase.Loaded || isLoadingSheet || requested < 1 || requested > sheetPageCount) return
        val token = generation
        val sheetToken = sheetGeneration
        isLoadingSheet = true
        sheetFailed = false
        try {
            val page = fetch(bookID, requested, pageSize)
            if (token != generation || sheetToken != sheetGeneration) return
            isLoadingSheet = false
            sheetNotes = unique(page.items)
            sheetHasNextPage = page.hasNextPage
            total = page.total ?: total
            sheetPage = if (total == null) page.page else page.page.coerceIn(1, sheetPageCount)
        } catch (error: Exception) {
            if (token != generation || sheetToken != sheetGeneration) return
            isLoadingSheet = false
            settle(error, isFirstPage = false)
        }
    }

    fun resetSheet() {
        sheetGeneration = UUID.randomUUID()
        isLoadingSheet = false
        sheetNotes = notes
        sheetPage = 1
        sheetHasNextPage = hasNextPage
        sheetFailed = false
    }

    private fun settle(error: Exception, isFirstPage: Boolean) {
        if (error is CancellationException) {
            phase = if (notes.isEmpty()) Phase.Idle else Phase.Loaded
            return
        }
        val failure = (error as? ApiCallException)?.failure as? ApiFailure.UnexpectedStatus
        if (failure?.code?.rawValue == "NOT_FOUND") {
            notes = emptyList()
            sheetNotes = emptyList()
            hasNextPage = false
            sheetHasNextPage = false
            phase = Phase.NotFound
        } else if (isFirstPage) {
            notes = emptyList()
            sheetNotes = emptyList()
            hasNextPage = false
            sheetHasNextPage = false
            phase = Phase.Failed
        } else sheetFailed = true
    }

    private fun unique(items: List<CommunityNote>): List<CommunityNote> = items.distinctBy { it.noteID }

    companion object {
        const val pageSize = 5
        const val maxPage = 1_000
    }
}
