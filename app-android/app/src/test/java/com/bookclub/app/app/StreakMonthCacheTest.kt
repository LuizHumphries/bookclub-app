package com.bookclub.app.app

import com.bookclub.app.core.product.ReadingCalendarDay
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class StreakMonthCacheTest {
    private val june = LocalDate.of(2026, 6, 1)
    private val july = LocalDate.of(2026, 7, 1)
    private val days = mapOf("2026-06-03" to ReadingCalendarDay(date = "2026-06-03", pagesAdvanced = 10))

    @Test
    fun cachedMonthIsReturnedWithoutRefetch() {
        val cache = StreakMonthCache()
        assertNull(cache[june])
        cache.put(june, days, cache.epoch)
        assertSame(days, cache[june])
        assertNull(cache[july])
    }

    @Test
    fun invalidateClearsEveryMonthAndBumpsEpoch() {
        val cache = StreakMonthCache()
        cache.put(june, days, cache.epoch)
        cache.put(july, emptyMap(), cache.epoch)
        val before = cache.epoch
        cache.invalidate()
        assertNull(cache[june])
        assertNull(cache[july])
        assertEquals(before + 1, cache.epoch)
    }

    @Test
    fun inFlightFetchStartedBeforeInvalidationIsNotStored() {
        val cache = StreakMonthCache()
        val epochAtStart = cache.epoch
        cache.invalidate() // reading mutation or session change while the request is in flight
        cache.put(june, days, epochAtStart)
        assertNull(cache[june])
        cache.put(june, days, cache.epoch)
        assertSame(days, cache[june])
    }

    @Test
    fun retainOnlyKeepsJustTheVisibleMonth() {
        val cache = StreakMonthCache()
        cache.put(june, days, cache.epoch)
        cache.put(july, emptyMap(), cache.epoch)
        cache.retainOnly(july)
        assertNull(cache[june])
        assertSame(emptyMap<String, ReadingCalendarDay>(), cache[july])
    }
}
