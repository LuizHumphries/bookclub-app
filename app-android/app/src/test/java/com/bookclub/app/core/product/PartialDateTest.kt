package com.bookclub.app.core.product

import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.ProgressHistorySort
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartialDateTest {
    @Test
    fun wireValuesAreNormalisedToTheFirstOfThePeriod() {
        assertEquals("2026-03-19", PartialDate.of(2026, 3, 19)!!.wireValue)
        assertEquals("2026-03-01", PartialDate.of(2026, 3, 19, DatePrecision.Month)!!.wireValue)
        assertEquals("2026-01-01", PartialDate.of(2026, 3, 19, DatePrecision.Year)!!.wireValue)
        assertEquals("0900-01-01", PartialDate.of(900, 5, 5, DatePrecision.Year)!!.wireValue)
    }

    @Test
    fun invalidCalendarDaysAreRejected() {
        assertNull(PartialDate.of(2026, 2, 30))
        assertNull(PartialDate.of(2026, 13, 1))
        assertNull(PartialDate.parse("next week"))
        assertEquals(DatePrecision.Day, PartialDate.parse("2026-03-19", "weekly")!!.precision)
    }

    @Test
    fun todayIsTheDayInTheUsersZoneNotUtc() {
        val instant = Instant.parse("2026-03-19T01:30:00Z")
        assertEquals(LocalDate.of(2026, 3, 18), PartialDate.todayLocal(ZoneId.of("America/Sao_Paulo"), instant))
        assertEquals(LocalDate.of(2026, 3, 19), PartialDate.todayLocal(ZoneId.of("UTC"), instant))
        assertEquals(LocalDate.of(2026, 3, 19), PartialDate.todayLocal(ZoneId.of("Pacific/Kiritimati"), Instant.parse("2026-03-18T12:00:00Z")))
        assertEquals("2026-03-18", PartialDate.today(zone = ZoneId.of("America/Sao_Paulo"), now = instant).wireValue)
    }

    @Test
    fun selectableMeansNotAfterTodayAndNotBefore1900() {
        val today = LocalDate.of(2026, 3, 19)
        assertTrue(PartialDate.of(2026, 3, 19)!!.isSelectable(today))
        assertFalse(PartialDate.of(2026, 3, 20)!!.isSelectable(today))
        assertTrue(PartialDate.of(2026, 3, 1, DatePrecision.Month)!!.isSelectable(today))
        assertFalse(PartialDate.of(2026, 4, 1, DatePrecision.Month)!!.isSelectable(today))
        assertFalse(PartialDate.of(2027, 1, 1, DatePrecision.Year)!!.isSelectable(today))
        assertTrue(PartialDate.of(1900, 1, 1)!!.isSelectable(today))
        assertFalse(PartialDate.of(1899, 12, 31)!!.isSelectable(today))
    }

    @Test
    fun displayTextFollowsTheProductLanguageAtEachPrecision() {
        val date = PartialDate.of(2026, 3, 9)!!
        assertEquals("03/09/2026", date.displayText(ProductLanguage.EnglishUS))
        assertEquals("09/03/2026", date.displayText(ProductLanguage.PortugueseBR))
        val month = PartialDate.of(2026, 3, 9, DatePrecision.Month)!!
        assertEquals("March 2026", month.displayText(ProductLanguage.EnglishUS))
        assertEquals("março de 2026", month.displayText(ProductLanguage.PortugueseBR))
        assertEquals("2026", PartialDate.of(2026, 3, 9, DatePrecision.Year)!!.displayText(ProductLanguage.PortugueseBR))
    }

    @Test
    fun selectionClampsMonthAndDayIntoTheRange() {
        val today = LocalDate.of(2026, 3, 19)
        val future = PartialDateSelection(true, DatePrecision.Month, 2026, 8, 31).clamped(today)
        assertEquals(3, future.month)
        assertEquals(1, future.day)
        val laterDay = PartialDateSelection(true, DatePrecision.Day, 2026, 3, 31).clamped(today)
        assertEquals(19, laterDay.day)
        val shortMonth = PartialDateSelection(true, DatePrecision.Day, 2025, 2, 31).clamped(today)
        assertEquals(28, shortMonth.day)
        assertEquals(1900, PartialDateSelection(true, DatePrecision.Year, 1800, 1, 1).clamped(today).year)
    }

    @Test
    fun selectionSeedsFromTodayAndEmitsNullWhenNotSet() {
        val today = LocalDate.of(2026, 3, 19)
        val unset = PartialDateSelection.from(null, today)
        assertNull(unset.value)
        assertEquals("2026-03-19", unset.copy(isSet = true).value!!.wireValue)
        val known = PartialDateSelection.from(PartialDate.of(2020, 5, 1, DatePrecision.Month), today)
        assertEquals(DatePrecision.Month, known.precision)
        assertEquals("2020-05-01", known.value!!.wireValue)
    }

    @Test
    fun unknownIsAnExplicitChoiceAndTodayNeverBecomesAnotherDay() {
        val today = LocalDate.of(2026, 3, 19)
        // A picker seeded with today's date is a day-precision date for today, not unset.
        val seeded = PartialDateSelection.from(PartialDate.of(2026, 3, 19, DatePrecision.Day), today)
        assertEquals("2026-03-19", seeded.value!!.wireValue)
        assertEquals(DatePrecision.Day, seeded.value!!.precision)
        // Choosing unknown sends nothing; leaving it again restores exactly today.
        val unknown = seeded.copy(isSet = false)
        assertNull(unknown.value)
        assertEquals("2026-03-19", unknown.copy(isSet = true).value!!.wireValue)
        // Month precision keeps the chosen month and normalises to its first day.
        val month = seeded.copy(precision = DatePrecision.Month)
        assertEquals("2026-03-01", month.value!!.wireValue)
    }

    @Test
    fun sortWireValuesAreTheApiOrderParameter() {
        assertEquals("recorded", ProgressHistorySort.Recorded.wireValue)
        assertEquals("read", ProgressHistorySort.Read.wireValue)
    }

    @Test
    fun progressIntentKeyChangesWithTheReadDateAndPrecision() {
        val none = com.bookclub.app.app.readingProgressIntent("r", 10)
        val month = com.bookclub.app.app.readingProgressIntent("r", 10, PartialDate.of(2026, 3, 1, DatePrecision.Month))
        val day = com.bookclub.app.app.readingProgressIntent("r", 10, PartialDate.of(2026, 3, 1))
        assertNotEquals(none, month)
        assertNotEquals(month, day)
    }

    private val recordKey = ProgressHistoryLoadKey("record-1", ProgressHistorySort.Recorded, "t1")

    private fun history(vararg pages: Int, more: Boolean = false) =
        ProgressHistory(pages.map { ProgressEntry("p$it", it) }, more)

    @Test
    fun matchingResponsesReplaceOnResetAndAppendOnLoadMore() {
        val first = ProgressHistoryPages().applying(history(1, 2, more = true), 1, true, recordKey, recordKey)!!
        assertEquals(2, first.nextPage)
        assertTrue(first.hasMore)
        val second = first.applying(history(3), 2, false, recordKey, recordKey)!!
        assertEquals(listOf(1, 2, 3), second.entries.map { it.page })
        assertFalse(second.hasMore)
    }

    @Test
    fun staleResponsesAreDiscardedWhenRecordSortOrRefreshTokenChanged() {
        val pages = ProgressHistoryPages().applying(history(1, 2, more = true), 1, true, recordKey, recordKey)!!
        val response = history(9)
        listOf(
            recordKey.copy(recordId = "record-2"),
            recordKey.copy(order = ProgressHistorySort.Read),
            recordKey.copy(token = "t2"),
        ).forEach { current ->
            assertNull(pages.applying(response, 2, false, recordKey, current))
        }
        assertEquals(listOf(1, 2), pages.entries.map { it.page })
    }
}
