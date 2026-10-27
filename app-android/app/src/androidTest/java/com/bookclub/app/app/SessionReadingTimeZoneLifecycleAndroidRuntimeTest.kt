package com.bookclub.app.app

import android.os.Looper
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.feature.library.store.book
import java.time.LocalDate
import java.util.concurrent.ConcurrentLinkedQueue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the retained native session's real foreground and device-zone entry points. */
@RunWith(AndroidJUnit4::class)
class SessionReadingTimeZoneLifecycleAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Test
    fun initialReadingGoalWaitsForProfileStreakAndUsesItsAsOfYear() = runBlocking {
        val deviceYear = LocalDate.now().year
        val profileYear = deviceYear - 1
        val fixture = ReadingFixture(
            instrumentation.targetContext,
            existingRecord = true,
            failCompletion = false,
            initialReadingGoalTarget = 12,
            includeReadingGoalResponses = true,
            readingStatsAsOfDate = "$profileYear-10-08",
        )
        fixture.holdReadingStatsResponse()
        val owner = ViewModelStore()
        lateinit var vm: SessionViewModel
        instrumentation.runOnMainSync {
            vm = fixture.newViewModel()
            owner.put("session-initial-reading-order", vm)
        }
        try {
            withTimeout(20_000) {
                while (vm.state.value.session !is SessionState.Authenticated ||
                    vm.libraryStore.book(USER_BOOK_ID) == null
                ) delay(20)
            }
            assertTrue(
                "Authenticated startup should reach and hold the profile stats request",
                withContext(Dispatchers.IO) { fixture.awaitReadingStatsRequestStarted() },
            )

            instrumentation.waitForIdleSync()
            assertEquals(deviceYear, vm.streakStore.today.year)
            assertTrue(vm.readingGoalStore.loadingYears.isEmpty())
            assertTrue(vm.readingGoalStore.viewsByYear.isEmpty())
            assertEquals(0, fixture.requestCount("GET", "/v1/reading-goals/$profileYear"))
            assertEquals(0, fixture.requestCount("GET", "/v1/reading-goals/$deviceYear"))

            fixture.releaseReadingStatsResponse()
            withTimeout(20_000) {
                while (vm.streakStore.today.year != profileYear ||
                    profileYear !in vm.readingGoalStore.viewsByYear ||
                    vm.readingGoalStore.loadingYears.isNotEmpty()
                ) delay(20)
            }
            instrumentation.waitForIdleSync()

            assertEquals(profileYear, vm.streakStore.today.year)
            assertEquals(1, fixture.requestCount("GET", "/v1/reading-goals/$profileYear"))
            assertEquals(0, fixture.requestCount("GET", "/v1/reading-goals/$deviceYear"))
            assertTrue(vm.readingGoalStore.loadingYears.isEmpty())
            assertTrue(
                fixture.requestIndex("GET", "/v1/reading-stats") <
                    fixture.requestIndex("GET", "/v1/reading-goals/$profileYear"),
            )
        } finally {
            fixture.releaseReadingStatsResponse()
            instrumentation.runOnMainSync { owner.clear() }
            fixture.close()
        }
    }

    @Test
    fun appResumeKeepsFailedTimeZoneRecoverableAndRetriesTheOrderedStores() = runBlocking {
        verifyFailureThenRecovery { onAppResume(notificationPermissionGranted = false) }
    }

    @Test
    fun deviceTimeZoneChangeKeepsFailedTimeZoneRecoverableAndRetriesTheOrderedStores() = runBlocking {
        verifyFailureThenRecovery { onDeviceTimeZoneChanged() }
    }

    private suspend fun verifyFailureThenRecovery(refresh: SessionViewModel.() -> Unit) {
        val fixture = ReadingFixture(
            instrumentation.targetContext,
            existingRecord = true,
            failCompletion = false,
            initialReadingGoalTarget = 12,
            includeReadingGoalResponses = true,
            failReadingTimeZone = true,
        )
        val owner = ViewModelStore()
        val uncaught = ConcurrentLinkedQueue<Throwable>()
        val mainThread = Looper.getMainLooper().thread
        val previousHandler = mainThread.uncaughtExceptionHandler
        mainThread.uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, error -> uncaught.add(error) }
        lateinit var vm: SessionViewModel
        try {
            instrumentation.runOnMainSync {
                vm = fixture.newViewModel()
                owner.put("lifecycle-timezone", vm)
            }
            await("initial timezone failures are owned by the stores", uncaught) {
                vm.state.value.session is SessionState.Authenticated &&
                    vm.libraryStore.book(USER_BOOK_ID) != null &&
                    vm.streakStore.hasLoadFailure && !vm.streakStore.isLoadingMonth &&
                    vm.readingGoalStore.hasHomeLoadFailure && vm.readingGoalStore.loadingYears.isEmpty() &&
                    !vm.pushSettingsModel.isLoading
            }
            val generation = vm.authService.sessionGeneration
            val before = fixture.requestCount("GET", "/v1/engagement-settings")

            withContext(Dispatchers.Main) { vm.refresh() }

            await("failed lifecycle reaches both recoverable store owners", uncaught) {
                fixture.requestCount("GET", "/v1/engagement-settings") >= before + 3 &&
                    !vm.pushSettingsModel.isLoading &&
                    vm.streakStore.hasLoadFailure && !vm.streakStore.isLoadingMonth &&
                    vm.readingGoalStore.hasHomeLoadFailure && vm.readingGoalStore.loadingYears.isEmpty()
            }
            assertTrue(vm.state.value.session is SessionState.Authenticated)
            assertEquals("reader-1", vm.libraryStore.activeAccountID)
            assertEquals(generation, vm.authService.sessionGeneration)
            assertNotNull(vm.pushSettingsModel.errorMessage)
            assertEquals(0, fixture.requestCount("GET", "/v1/reading-stats"))

            fixture.setReadingTimeZoneFailure(false)
            withContext(Dispatchers.Main) { vm.refresh() }

            await("lifecycle retry recovers canonical Streak and Goal", uncaught) {
                vm.streakStore.stats?.currentStreak == 3 && !vm.streakStore.hasLoadFailure &&
                    vm.streakStore.isVisibleMonthLoaded &&
                    vm.readingGoalStore.currentView?.targetBooks == 12 &&
                    vm.readingGoalStore.loadingYears.isEmpty() && !vm.pushSettingsModel.isLoading
            }
            assertFalse(vm.readingGoalStore.hasHomeLoadFailure)
            assertNull(vm.pushSettingsModel.errorMessage)
            assertEquals("reader-1", vm.authService.currentUser?.id)
            assertEquals(generation, vm.authService.sessionGeneration)
            val prepared = fixture.requestIndex("GET", "/v1/engagement-settings", successfulOnly = true)
            val stats = fixture.requestIndex("GET", "/v1/reading-stats", successfulOnly = true)
            val calendar = fixture.requestIndex("GET", "/v1/reading-calendar", successfulOnly = true)
            val goal = fixture.requestIndex("GET", "/v1/reading-goals/${vm.streakStore.today.year}", successfulOnly = true)
            assertTrue("Timezone preparation precedes Streak", prepared >= 0 && stats > prepared)
            assertTrue("Streak calendar completes before Goal refresh", calendar > stats && goal > calendar)
            assertNoUncaught(uncaught)
        } finally {
            instrumentation.runOnMainSync { owner.clear() }
            fixture.close()
            mainThread.uncaughtExceptionHandler = previousHandler
        }
    }

    private suspend fun await(description: String, uncaught: ConcurrentLinkedQueue<Throwable>, predicate: () -> Boolean) {
        try {
            withTimeout(20_000) {
                while (true) {
                    assertNoUncaught(uncaught)
                    if (predicate()) return@withTimeout
                    delay(20)
                }
            }
        } catch (error: TimeoutCancellationException) {
            throw AssertionError("$description timed out", error)
        }
    }

    private fun assertNoUncaught(uncaught: ConcurrentLinkedQueue<Throwable>) {
        uncaught.peek()?.let { throw AssertionError("Lifecycle refresh escaped the Main coroutine failure boundary", it) }
    }
}
