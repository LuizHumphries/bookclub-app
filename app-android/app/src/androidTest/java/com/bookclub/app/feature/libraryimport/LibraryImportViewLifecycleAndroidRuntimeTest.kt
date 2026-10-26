package com.bookclub.app.feature.libraryimport

import android.content.Context
import android.os.ParcelFileDescriptor
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.app.LocalPerkScreenDismiss
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.AppPreferences
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowAction
import com.bookclub.app.feature.libraryimport.models.LibraryImportRowsPage
import com.bookclub.app.feature.libraryimport.models.LibraryImportSnapshot
import com.bookclub.app.feature.libraryimport.services.LibraryImportServing
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.libraryimport.views.LibraryImportView
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.theme.BookclubTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Covers LibraryImportView's restore boundary against the real Activity lifecycle. */
@RunWith(AndroidJUnit4::class)
class LibraryImportViewLifecycleAndroidRuntimeTest {
    @Test
    fun routeAttachmentAndForegroundResumeEachRestoreOneSavedImport() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context: Context = instrumentation.targetContext
        val accountID = "import-lifecycle-${UUID.randomUUID()}"
        val preferences = AppPreferences(context)
        preferences.setLibraryImportID(accountID, IMPORT_ID)

        // Keep unrelated first-launch permission dialogs out of the Activity lifecycle proof.
        for (permission in listOf("POST_NOTIFICATIONS", "ACCESS_LOCAL_NETWORK")) {
            val command = instrumentation.uiAutomation.executeShellCommand(
                "pm grant ${context.packageName} android.permission.$permission",
            )
            ParcelFileDescriptor.AutoCloseInputStream(command).use { it.readBytes() }
        }

        val service = CountingImportService()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val store = LibraryImportStore(
            service = service,
            session = { "$accountID:runtime-test" },
            accountID = { accountID },
            preferences = preferences,
            scope = scope,
            search = { emptyList() },
            onLibraryChanged = { true },
            onPerkRejected = {},
        )
        val copy = ProductCopy.load(context)
        var scenario: ActivityScenario<MainActivity>? = null

        try {
            scenario = ActivityScenario.launch(MainActivity::class.java)
            scenario.onActivity { activity ->
                activity.setContent {
                    CompositionLocalProvider(
                        LocalProductCopy provides copy,
                        LocalProductLanguage provides ProductLanguage.EnglishUS,
                        LocalPerkScreenDismiss provides {},
                    ) {
                        BookclubTheme {
                            Box(Modifier.fillMaxSize()) {
                                LibraryImportView(store)
                            }
                        }
                    }
                }
            }

            awaitSettledRestore(store, service, expectedReads = 1)
            assertEquals(
                "Attaching the screen to an already-started Activity must restore its saved ID once",
                1,
                service.statusReads.get(),
            )

            scenario.moveToState(Lifecycle.State.CREATED)
            scenario.moveToState(Lifecycle.State.RESUMED)

            awaitSettledRestore(store, service, expectedReads = 2)
            assertEquals(
                "One foreground transition must produce one status refresh",
                2,
                service.statusReads.get(),
            )
        } finally {
            scenario?.close()
            store.setVisible(false)
            store.clearForSessionLoss()
            scope.cancel()
            preferences.removeLibraryImportID(accountID)
        }
    }

    private suspend fun awaitSettledRestore(
        store: LibraryImportStore,
        service: CountingImportService,
        expectedReads: Int,
    ) {
        withTimeout(5_000) {
            store.state.first {
                it.snapshot?.id == IMPORT_ID &&
                    !it.isRefreshing &&
                    service.activeRequests.get() == 0 &&
                    service.statusReads.get() >= expectedReads
            }
        }
        // Drain callbacks scheduled by ActivityScenario/LifecycleRegistry before taking the
        // count; a duplicate effect must not hide behind the first successful response.
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
    }

    private class CountingImportService : LibraryImportServing {
        val statusReads = AtomicInteger()
        val activeRequests = AtomicInteger()

        override suspend fun upload(data: ByteArray): LibraryImportSnapshot = error("not used")

        override suspend fun getImport(id: String): LibraryImportSnapshot {
            statusReads.incrementAndGet()
            activeRequests.incrementAndGet()
            try {
                delay(40)
                return LibraryImportSnapshot(
                    id = IMPORT_ID,
                    source = "goodreads",
                    status = "completed",
                    totalRows = 0,
                    processedRows = 0,
                    importedRows = 0,
                    skippedRows = 0,
                    unmatchedRows = 0,
                    createdAt = "2026-10-25T00:00:00Z",
                )
            } finally {
                activeRequests.decrementAndGet()
            }
        }

        override suspend fun rows(id: String, page: Int) = LibraryImportRowsPage(
            items = emptyList(),
            page = page,
            limit = 20,
            hasNextPage = false,
        )

        override suspend fun updateRow(
            importID: String,
            rowID: String,
            action: LibraryImportRowAction,
        ): LibraryImportSnapshot = error("not used")
    }

    private companion object {
        const val IMPORT_ID = "saved-import-lifecycle-proof"
    }
}
