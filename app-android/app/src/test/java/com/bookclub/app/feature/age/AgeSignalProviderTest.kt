package com.bookclub.app.feature.age

import com.bookclub.app.core.auth.models.AccountAge
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AgeSignalProviderTest {
    private val adultSelfDeclared = AccountAge(
        ageStatus = "complete", ageBand = "18_plus", ageAssurance = "self_declared",
    )

    private class FakeProvider(val result: AgeSignalResult?) : AgeSignalProviding {
        var calls = 0
        override suspend fun requestAdultSignal(): AgeSignalResult? { calls++; return result }
    }

    @Test
    fun mapsOnlyTheEighteenBoundary() {
        assertEquals(AgeSignalResult.Adult, adultSignalFor(18, null))
        assertEquals(AgeSignalResult.Adult, adultSignalFor(21, 65))
        assertEquals(AgeSignalResult.Minor, adultSignalFor(13, 15))
        assertEquals(AgeSignalResult.Minor, adultSignalFor(null, 17))
        assertNull(adultSignalFor(16, 20))
        assertNull(adultSignalFor(null, null))
    }

    @Test
    fun asksOnlyForCompleteAdultSelfDeclaredAccounts() {
        val coordinator = AgeSignalCoordinator(FakeProvider(null))
        assertTrue(coordinator.shouldAsk(adultSelfDeclared, "a"))
        assertFalse(coordinator.shouldAsk(adultSelfDeclared.copy(ageStatus = "required"), "a"))
        assertFalse(coordinator.shouldAsk(adultSelfDeclared.copy(ageBand = "16_17"), "a"))
        assertFalse(coordinator.shouldAsk(adultSelfDeclared.copy(ageAssurance = "store_signal_adult"), "a"))
        assertFalse(coordinator.shouldAsk(null, "a"))
        assertFalse(coordinator.shouldAsk(adultSelfDeclared, null))
    }

    @Test
    fun runsOncePerAccountAndPostsTheSignal() = runBlocking {
        val provider = FakeProvider(AgeSignalResult.Adult)
        val coordinator = AgeSignalCoordinator(provider)
        val posted = mutableListOf<Pair<String, String>>()
        repeat(2) { coordinator.run(adultSelfDeclared, "a") { s, r -> posted += s to r } }
        coordinator.run(adultSelfDeclared, "b") { s, r -> posted += s to r }
        assertEquals(2, provider.calls)
        assertEquals(listOf("google_play_age_signals" to "adult", "google_play_age_signals" to "adult"), posted)
    }

    @Test
    fun postsNothingWhenTheProviderIsUnavailable() = runBlocking {
        val coordinator = AgeSignalCoordinator(FakeProvider(null))
        var posted = false
        coordinator.run(adultSelfDeclared, "a") { _, _ -> posted = true }
        assertFalse(posted)
    }
}
