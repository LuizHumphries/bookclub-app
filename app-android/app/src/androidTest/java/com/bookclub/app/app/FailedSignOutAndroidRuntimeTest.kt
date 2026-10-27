package com.bookclub.app.app

import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.library.store.book
import com.bookclub.app.feature.userbook.state.UserBookModel
import com.bookclub.app.ui.theme.AccessibilityAnnouncing
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** A failed shell sign-out must leave the still-authenticated Library usable. */
@RunWith(AndroidJUnit4::class)
class FailedSignOutAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun failedSignOutKeepsAccountBoundAndAllowsSubsequentProgress() = runBlocking {
        val fixture = ReadingFixture(
            context,
            existingRecord = true,
            failCompletion = false,
            failSignOut = true,
        )
        val viewModelStore = ViewModelStore()
        lateinit var vm: SessionViewModel
        try {
            runOnMain {
                vm = fixture.newViewModel()
                viewModelStore.put("failed-sign-out-test", vm)
            }
            await("authenticated initial Library") {
                vm.state.value.session is SessionState.Authenticated &&
                    vm.libraryStore.activeAccountID == "reader-1" &&
                    vm.libraryStore.book(USER_BOOK_ID)?.currentPage == 11L &&
                    !vm.libraryStore.isLoading && !vm.libraryStore.isInitialLoad
            }
            val generation = vm.authService.sessionGeneration

            withContext(Dispatchers.Main) { vm.signOutAccount() }

            assertEquals(1, fixture.requestCount("POST", "/v1/auth/sign-out"))
            assertTrue(vm.state.value.session is SessionState.Authenticated)
            assertEquals("reader-1", vm.authService.currentUser?.id)
            assertEquals(generation, vm.authService.sessionGeneration)
            assertEquals("reader-1", vm.libraryStore.activeAccountID)
            assertFalse(vm.accountTabViewModel.isSigningOut)
            assertNotNull(vm.accountTabViewModel.errorMessage)

            val saved = withContext(Dispatchers.Main) {
                val model = UserBookModel(USER_BOOK_ID, vm.libraryStore).also {
                    it.bind(
                        ProductCopy.load(context).bookclubCopy(vm.appSettings.language),
                        BookclubToastCenter(AccessibilityAnnouncing {}, vm.taskScope),
                        {},
                    )
                }
                model.save(EXPECTED_PAGE.toLong(), null, finishing = false)
            }

            assertTrue("Progress remains available without rebinding or restoring the session", saved)
            assertEquals(1, fixture.requestCount("POST", "/v1/reading-records/$RECORD_ID/progress"))
            assertEquals(EXPECTED_PAGE, fixture.progressRequestPage())
            await("accepted progress in the canonical Library") {
                vm.libraryStore.book(USER_BOOK_ID)?.currentPage == EXPECTED_PAGE.toLong()
            }
            assertEquals("reader-1", vm.libraryStore.activeAccountID)
        } finally {
            runOnMain { viewModelStore.clear() }
            fixture.close()
        }
    }

    private suspend fun await(description: String, predicate: () -> Boolean) {
        try {
            withTimeout(20_000) { while (!predicate()) delay(25) }
        } catch (error: TimeoutCancellationException) {
            throw AssertionError("$description timed out", error)
        }
    }

    private fun runOnMain(block: () -> Unit) {
        instrumentation.runOnMainSync(block)
        instrumentation.waitForIdleSync()
    }
}
