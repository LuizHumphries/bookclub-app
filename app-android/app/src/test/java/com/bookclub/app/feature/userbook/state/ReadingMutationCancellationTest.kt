package com.bookclub.app.feature.userbook.state

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingMutationCancellationTest {
    @Test
    fun sameSessionTimezoneCancellationReleasesBusyBookAndRemainsCancellation() = runBlocking {
        var isMutating = true
        var wasCancelled = false

        try {
            withReadingMutationCancellationCleanup(
                isCurrentSession = { true },
                clearBusyState = { isMutating = false },
            ) {
                throw CancellationException("device timezone changed during sync")
            }
        } catch (_: CancellationException) {
            wasCancelled = true
        }

        assertTrue(wasCancelled)
        assertFalse(isMutating)
    }

    @Test
    fun cancellationFromOlderSessionDoesNotClearTheNewSessionBusyState() = runBlocking {
        val capturedGeneration = 1L
        val currentGeneration = 2L
        var isMutating = true
        var wasCancelled = false

        try {
            withReadingMutationCancellationCleanup(
                isCurrentSession = { capturedGeneration == currentGeneration },
                clearBusyState = { isMutating = false },
            ) {
                throw CancellationException("account changed during sync")
            }
        } catch (_: CancellationException) {
            wasCancelled = true
        }

        assertTrue(wasCancelled)
        assertTrue(isMutating)
    }
}
