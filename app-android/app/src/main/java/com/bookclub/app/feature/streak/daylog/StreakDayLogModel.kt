package com.bookclub.app.feature.streak.daylog

import androidx.compose.runtime.*
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.streak.models.CalendarDay

class StreakDayLogModel(
    val day: CalendarDay,
    today: CalendarDay,
    val books: List<LibraryBook>,
    mode: StreakDayLogMode = StreakDayLogMode.NewPage,
    todayAtSubmit: (() -> CalendarDay)? = null,
    private val submit: suspend (bookID: String, page: Long, readAt: PartialDate?) -> ActivityDayReason?,
) {
    sealed interface Phase {
        data object Editing : Phase
        data object Saving : Phase
        data class Done(val reason: ActivityDayReason?) : Phase
        data object Failed : Phase
    }
    val kind = StreakDayKind.classify(day, today)
    private val todayAtSubmit = todayAtSubmit ?: { today }
    var selectedBookID by mutableStateOf(books.singleOrNull()?.id)
    var input by mutableStateOf("")
    var mode by mutableStateOf(mode)
    var phase by mutableStateOf<Phase>(Phase.Editing); private set
    val selectedBook get() = books.firstOrNull { it.id == selectedBookID }
    val validation get() = selectedBook?.let {
        StreakDayLogValidation.validate(input, mode, it.currentPage.toLong(), it.pageCount.toLong())
    } ?: StreakDayLogValidation.Empty
    val visibleError get() = validation.takeUnless { it == StreakDayLogValidation.Empty || it is StreakDayLogValidation.Valid }
    val canConfirm get() = kind.isLoggable && validation.page != null && phase != Phase.Saving
    val isFinished get() = phase is Phase.Done
    val readAt get() = if (day == todayAtSubmit()) null else PartialDate.of(day.year, day.month, day.day)
    val isSaving get() = phase == Phase.Saving
    val id get() = "streak-day-log"
    fun select(id: String) {
        if (isSaving) return
        selectedBookID = id; input = ""; phase = Phase.Editing
    }
    suspend fun confirm() {
        if (!canConfirm) return
        val id = selectedBookID ?: return
        val page = validation.page ?: return
        phase = Phase.Saving
        try { phase = Phase.Done(submit(id, page, readAt)) } catch (_: Exception) { phase = Phase.Failed }
    }
}
