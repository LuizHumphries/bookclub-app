package com.bookclub.app.app

import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.feature.library.models.LibraryBook
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.library.store.setPage
import com.bookclub.app.feature.library.store.transition
import com.bookclub.app.feature.userbook.models.ReadingStatus
import com.bookclub.app.feature.userbook.models.ReadingTransition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Reaches the service instantiated by the real SessionViewModel, including its preparation closure. */
@RunWith(AndroidJUnit4::class)
class SessionReadingTimeZoneAndroidRuntimeTest {
    @Test fun progressCannotWriteUntilFailedInitialTimeZonePreparationRecovers() = runBlocking {
        withSession { fixture, vm ->
            assertBlockedThenRecovers(fixture, vm, "progress") {
                vm.libraryStore.setPage(EXPECTED_PAGE.toLong(), forID = USER_BOOK_ID)
            }
            assertEquals(EXPECTED_PAGE.toLong(), vm.libraryStore.book(USER_BOOK_ID)?.currentPage)
        }
    }

    @Test fun completionCannotWriteUntilFailedInitialTimeZonePreparationRecovers() = runBlocking {
        withSession { fixture, vm ->
            assertBlockedThenRecovers(fixture, vm, "complete") {
                vm.libraryStore.transition(USER_BOOK_ID, ReadingTransition.complete)
            }
            assertEquals(ReadingStatus.completed, vm.libraryStore.book(USER_BOOK_ID)?.status)
        }
    }

    private suspend fun assertBlockedThenRecovers(
        fixture: ReadingFixture,
        vm: SessionViewModel,
        suffix: String,
        mutation: suspend () -> LibraryBook?,
    ) {
        val path = "/v1/reading-records/$RECORD_ID/$suffix"
        val failed = withContext(Dispatchers.Main) { runCatching { mutation() } }
        assertTrue("A failed preparation must block the actual reading mutation", failed.isFailure)
        assertEquals(0, fixture.requestCount("POST", path))
        assertEquals(11L, vm.libraryStore.book(USER_BOOK_ID)?.currentPage)
        fixture.setReadingTimeZoneFailure(false)
        val result = withContext(Dispatchers.Main) { mutation() }
        assertNotNull(result)
        assertEquals(1, fixture.requestCount("POST", path))
        assertTrue(fixture.requestIndex("GET", "/v1/engagement-settings", successfulOnly = true) >= 0)
        assertTrue(fixture.requestIndex("GET", "/v1/engagement-settings", successfulOnly = true) < fixture.requestIndex("POST", path))
    }

    private suspend fun withSession(block: suspend (ReadingFixture, SessionViewModel) -> Unit) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val fixture = ReadingFixture(instrumentation.targetContext, existingRecord = true,
            failCompletion = false, failReadingTimeZone = true)
        val owner = ViewModelStore()
        lateinit var vm: SessionViewModel
        instrumentation.runOnMainSync { vm = fixture.newViewModel(); owner.put("session-timezone", vm) }
        try {
            withTimeout(20_000) {
                while (vm.state.value.session !is SessionState.Authenticated || vm.libraryStore.book(USER_BOOK_ID) == null)
                    delay(20)
            }
            block(fixture, vm)
        } finally {
            instrumentation.runOnMainSync { owner.clear() }
            fixture.close()
        }
    }
}
