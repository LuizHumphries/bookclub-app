package com.bookclub.app.feature.streak.daylog

import com.bookclub.app.core.product.DatePrecision
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.streak.models.CalendarDay
import com.bookclub.app.feature.userbook.models.*
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class StreakDayLogModelTests {
    private val today = CalendarDay(2026, 10, 8)
    private data class Call(val id: String, val page: Long, val readAt: PartialDate?)

    @Test fun selectionUsesEachBookAndClearsPreviousDraftWhileSingleBookIsPreselected() {
        val one = model(listOf(book("a", 10)))
        assertEquals("a", one.selectedBookID)
        val several = model(listOf(book("a", 10), book("b", 200, 210)))
        assertNull(several.selectedBookID)
        several.select("a"); several.input = "50"
        assertEquals(StreakDayLogValidation.Valid(50), several.validation)
        several.select("b")
        assertEquals("", several.input)
        several.input = "50"
        assertEquals(StreakDayLogValidation.NotHigher(200), several.validation)
        several.input = "211"
        assertEquals(StreakDayLogValidation.TooHigh(210), several.validation)
    }
    @Test fun todayAndPastDaySendTheirAbsolutePageAndKeepTheReturnedVerdict() = runBlocking {
        val calls = mutableListOf<Call>()
        val current = StreakDayLogModel(today, today, listOf(book("a", 10))) { id, page, readAt -> calls += Call(id, page, readAt); ActivityDayReason.Counted }
        current.input = "25"; current.confirm()
        assertEquals(Call("a", 25, null), calls.single())
        assertEquals(StreakDayLogModel.Phase.Done(ActivityDayReason.Counted), current.phase)
        val past = StreakDayLogModel(CalendarDay(2026, 10, 6), today, listOf(book("a", 10)), StreakDayLogMode.PagesRead) { id, page, readAt ->
            calls += Call(id, page, readAt); ActivityDayReason.NotAdjacent
        }
        past.input = "15"; past.confirm()
        assertEquals(25L, calls.last().page)
        assertEquals("2026-10-06", calls.last().readAt?.wireValue)
        assertEquals(DatePrecision.Day, calls.last().readAt?.precision)
        assertEquals(StreakDayLogModel.Phase.Done(ActivityDayReason.NotAdjacent), past.phase)
    }
    @Test fun futureDayAndUnadvancedInputNeverSubmit() = runBlocking {
        var calls = 0
        val future = StreakDayLogModel(CalendarDay(2026, 10, 9), today, listOf(book("a", 10))) { _, _, _ -> calls++; null }
        future.input = "20"; assertFalse(future.canConfirm); future.confirm()
        val unchanged = StreakDayLogModel(today, today, listOf(book("a", 10))) { _, _, _ -> calls++; null }
        unchanged.input = "10"; assertNotNull(unchanged.visibleError); unchanged.confirm()
        assertEquals(0, calls)
    }
    @Test fun profileMidnightIsRecomputedWhenConfirmingTheSelectedDay() = runBlocking {
        val opened = CalendarDay(2026, 10, 7)
        var now = Instant.parse("2026-10-07T09:59:00Z")
        var submitted: Call? = null
        val model = StreakDayLogModel(opened, opened, listOf(book("a", 10)),
            todayAtSubmit = { StreakDayLogClock.todayAtSubmit(opened, "Pacific/Kiritimati", now) }) { id, page, readAt ->
            submitted = Call(id, page, readAt); ActivityDayReason.Counted
        }
        assertNull(model.readAt)
        now = Instant.parse("2026-10-07T10:01:00Z")
        model.input = "20"; model.confirm()
        assertEquals(PartialDate.of(2026, 10, 7), submitted?.readAt)
    }
    @Test fun heldSubmissionBlocksSelectionAndDuplicateConfirmThenFailureRemainsRetryable() = runBlocking {
        val release = CompletableDeferred<ActivityDayReason?>(); var calls = 0
        val model = StreakDayLogModel(today, today, listOf(book("a", 10), book("b", 5))) { _, _, _ -> calls++; release.await() }
        model.select("a"); model.input = "20"
        val pending = launch(start = CoroutineStart.UNDISPATCHED) { model.confirm() }
        try {
            assertEquals(StreakDayLogModel.Phase.Saving, model.phase)
            model.select("b"); model.confirm()
            assertEquals("a", model.selectedBookID); assertEquals("20", model.input); assertEquals(1, calls)
        } finally { release.complete(ActivityDayReason.Counted) }
        withTimeout(5_000) { pending.join() }
        assertEquals(StreakDayLogModel.Phase.Done(ActivityDayReason.Counted), model.phase)
        var attempts = 0
        val retry = StreakDayLogModel(today, today, listOf(book("a", 10))) { _, _, _ -> if (++attempts == 1) throw IOException("fixture unavailable") else null }
        retry.input = "20"; retry.confirm()
        assertEquals(StreakDayLogModel.Phase.Failed, retry.phase); assertTrue(retry.canConfirm)
        retry.confirm()
        assertEquals(StreakDayLogModel.Phase.Done(null), retry.phase); assertEquals(2, attempts)
    }
    @Test fun maximumProtocolPageReachesTheSubmissionClosureLosslessly() = runBlocking {
        var submitted: Long? = null
        val model = StreakDayLogModel(today, today, listOf(book("a", 10, 0))) { _, page, _ -> submitted = page; null }
        model.input = StreakDayLogValidation.maxTransportPage.toString()
        assertTrue(model.canConfirm); model.confirm()
        assertEquals(StreakDayLogValidation.maxTransportPage, submitted)
    }
    @Test fun inFlightAdmissionCoversTheSuspensionAndReleasesAfterSuccessAndFailure() = runBlocking {
        val guard = StreakDayLogInFlight(); val release = CompletableDeferred<Int>()
        val first = async(start = CoroutineStart.UNDISPATCHED) { guard.run("a") { release.await() } }
        try {
            val failure = runCatching { guard.run("a") { 99 } }.exceptionOrNull()
            assertTrue(failure is StreakDayLogInFlight.Busy)
            assertEquals(2, guard.run("b") { 2 })
        } finally { release.complete(1) }
        assertEquals(1, withTimeout(5_000) { first.await() })
        assertTrue(runCatching { guard.run("a") { throw IOException("fixture") } }.isFailure)
        assertEquals(3, guard.run("a") { 3 })
    }
    private fun model(books: List<LibraryBook>) = StreakDayLogModel(today, today, books) { _, _, _ -> null }
    private fun book(id: String, page: Long, total: Int = 300): LibraryBook {
        val book = APIBook(id = "book-$id", source = "google_books", title = id, pageCount = total)
        val userBook = APIUserBook(id, book = book)
        val record = APIReadingRecord("record-$id", id, status = ReadingStatus.reading, currentPage = page,
            totalPagesSnapshot = total.toLong(), book = book)
        return LibraryBook(userBook, record, listOf(record))
    }
}
