package com.bookclub.app.feature.libraryimport.views

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.copy.libraryImportFileInvalid
import com.bookclub.app.core.copy.libraryImportFileReadFailed
import com.bookclub.app.core.copy.libraryImportFileTooLarge
import com.bookclub.app.core.copy.libraryImportGuidance
import com.bookclub.app.core.copy.libraryImportRowsFailed
import com.bookclub.app.core.copy.libraryImportRetryUpload
import com.bookclub.app.core.copy.libraryImportReviewTitle
import com.bookclub.app.core.copy.libraryImportSelectFile
import com.bookclub.app.core.copy.libraryImportStatusFailed
import com.bookclub.app.core.copy.libraryImportTitle
import com.bookclub.app.core.copy.libraryImportUploadFailed
import com.bookclub.app.core.copy.libraryImportUploading
import com.bookclub.app.core.copy.libraryImportReconcileFailed
import com.bookclub.app.core.copy.libraryImportResolveFailed
import com.bookclub.app.core.copy.libraryImportShowMore
import com.bookclub.app.feature.libraryimport.components.LibraryImportBookResolver
import com.bookclub.app.feature.libraryimport.components.LibraryImportProgressCard
import com.bookclub.app.feature.libraryimport.components.LibraryImportReviewRow
import com.bookclub.app.feature.libraryimport.store.LibraryImportStore
import com.bookclub.app.feature.libraryimport.store.LibraryImportUiState
import com.bookclub.app.app.LocalPerkScreenDismiss
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubDetailScaffold
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch

@Composable
internal fun LibraryImportView(store: LibraryImportStore) {
    val productCopy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val resolvedCopy = productCopy.bookclubCopy(language)
    val dismiss = LocalPerkScreenDismiss.current
    val state by store.state.collectAsState()
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    val scope = rememberCoroutineScope()
    var attempt by remember { mutableStateOf<String?>(null) }
    var resolving by remember { mutableStateOf<com.bookclub.app.feature.libraryimport.models.LibraryImportRow?>(null) }
    val currentAttempt = rememberUpdatedState(attempt)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val startedAttempt = attempt
        attempt = null
        if (startedAttempt == null) return@rememberLauncherForActivityResult
        if (uri == null) store.cancelFileSelection(startedAttempt)
        else scope.launch { store.readSelectedFile(uri, startedAttempt, contentResolver) }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, store) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    store.setVisible(true)
                    scope.launch { store.restore(); store.refresh() }
                }
                Lifecycle.Event.ON_STOP -> store.setVisible(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            store.setVisible(true)
            scope.launch { store.restore() }
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            store.setVisible(false)
            store.cancelFileSelection(currentAttempt.value)
        }
    }

    val errorMessage = state.importErrorMessage(resolvedCopy)
    BookclubDetailScaffold(
        title = resolvedCopy.libraryImportTitle,
        backLabel = resolvedCopy.text("backAction"),
        onBack = dismiss,
    ) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.None,
            modifier = Modifier.testTag("library-import.content"),
        ) {
        Text(
            resolvedCopy.libraryImportGuidance,
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubButton(
            label = resolvedCopy.libraryImportSelectFile,
            onClick = {
                attempt = store.beginFileSelection()
                if (attempt != null) picker.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain"))
            },
            size = BookclubButtonSize.Medium,
            enabled = !state.isUploading && !state.isRefreshing && state.workingRowID == null,
            isLoading = state.isUploading,
            modifier = Modifier.testTag("library-import.choose-file"),
        )
        if (state.isUploading) {
            CircularProgressIndicator(
                modifier = Modifier.semantics { contentDescription = resolvedCopy.libraryImportUploading },
            )
        }
        state.snapshot?.let { snapshot ->
            LibraryImportProgressCard(
                snapshot = snapshot,
                isRefreshing = state.isRefreshing || state.isUploading || state.workingRowID != null,
                errorMessage = errorMessage,
                copy = resolvedCopy,
                onRefresh = { scope.launch { store.refresh() } },
            )
        } ?: errorMessage?.let { BookclubNotice(it, isError = true) }
        if (state.canRetryUpload) {
            BookclubButton(
                label = resolvedCopy.libraryImportRetryUpload,
                onClick = { scope.launch { store.retryUpload() } },
                size = BookclubButtonSize.Medium,
                variant = BookclubButtonVariant.Tonal,
                enabled = !state.isUploading,
                modifier = Modifier.testTag("library-import.retry-upload"),
            )
        }
        if (state.rows.isNotEmpty()) {
            Text(resolvedCopy.libraryImportReviewTitle, style = BookclubThemeValues.type.headlineSmall)
            state.rows.forEach { row ->
                LibraryImportReviewRow(
                    row = row,
                    isWorking = state.workingRowID != null || state.isUploading || state.isRefreshing,
                    copy = resolvedCopy,
                    onResolve = { store.clearSearch(); resolving = row },
                    onSkip = { scope.launch { store.updateRow(row) } },
                )
            }
        }
        if (state.rowsFailed) {
            BookclubNotice(resolvedCopy.libraryImportRowsFailed, isError = true)
            BookclubButton(
                resolvedCopy.retryAction,
                { scope.launch { store.loadRows(reset = true) } },
                modifier = Modifier.testTag("library-import.rows.retry"),
                size = BookclubButtonSize.Medium,
                variant = BookclubButtonVariant.Text,
            )
        }
        if (state.hasNextPage) {
            BookclubButton(
                resolvedCopy.libraryImportShowMore,
                { scope.launch { store.loadRows(reset = false) } },
                variant = BookclubButtonVariant.Tonal,
                size = BookclubButtonSize.Medium,
                enabled = !state.isLoadingRows,
                modifier = Modifier.testTag("library-import.rows.more"),
            )
        }
        }
    }

    resolving?.let { row ->
        LibraryImportBookResolver(
            row = row,
            results = state.results,
            isSearching = state.isSearching,
            searchFailed = state.searchFailed,
            isResolving = state.workingRowID != null,
            copy = resolvedCopy,
            onSearch = { query -> scope.launch { store.searchEditions(query) } },
            onSelect = { item -> scope.launch { store.updateRow(row, item); resolving = null } },
            onCancel = { resolving = null; store.clearSearch() },
        )
    }
}

private fun LibraryImportUiState.importErrorMessage(copy: com.bookclub.app.core.copy.BookclubCopy): String? = when (error) {
    "file_size" -> copy.libraryImportFileTooLarge
    "file_invalid" -> copy.libraryImportFileInvalid
    "file_read" -> copy.libraryImportFileReadFailed
    "upload" -> copy.libraryImportUploadFailed
    "status" -> copy.libraryImportStatusFailed
    "reconcile" -> copy.libraryImportReconcileFailed
    "resolve" -> copy.libraryImportResolveFailed
    else -> null
}
