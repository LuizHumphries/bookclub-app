package com.bookclub.app.feature.readinginsights.views

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.app.LocalPerkScreenDismiss
import com.bookclub.app.core.copy.retrospectivaLoadFailed
import com.bookclub.app.core.copy.retrospectivaLoading
import com.bookclub.app.core.copy.retrospectivaNextPage
import com.bookclub.app.core.copy.retrospectivaNotAvailable
import com.bookclub.app.core.copy.retrospectivaPagePosition
import com.bookclub.app.core.copy.retrospectivaPreviousPage
import com.bookclub.app.core.copy.retrospectivaTitle
import com.bookclub.app.feature.readinginsights.components.RetrospectivaShareSection
import com.bookclub.app.feature.readinginsights.components.RetrospectivaStoryPage
import com.bookclub.app.feature.readinginsights.components.RetrospectivaYearPicker
import com.bookclub.app.feature.readinginsights.models.RetrospectivaStoryPageKind
import com.bookclub.app.feature.readinginsights.store.ReadingInsightsStore
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubDetailScaffold
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubSkeletonLine
import com.bookclub.app.ui.theme.BookclubPerksMetric
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.ui.theme.PageBackdrop
import kotlinx.coroutines.launch
import java.io.File

@Composable
internal fun RetrospectivaView(store: ReadingInsightsStore, shareIdentity: String?) {
    val productCopy = LocalProductCopy.current
    val language = LocalProductLanguage.current
    val copy = productCopy.bookclubCopy(language)
    val dismiss = LocalPerkScreenDismiss.current
    val state by store.state.collectAsState()
    val scope = rememberCoroutineScope()
    val pages = remember { RetrospectivaStoryPageKind.entries }
    val pager = rememberPagerState(pageCount = { pages.size })
    val isDarkTheme = BookclubThemeValues.isDarkTheme
    var includeIdentity by remember { mutableStateOf(false) }
    var isRendering by remember { mutableStateOf(false) }
    var shareFailed by remember { mutableStateOf(false) }
    var shareFile by remember { mutableStateOf<File?>(null) }
    val context = LocalContext.current
    val shareLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        shareFile?.let(RetrospectivaShareRenderer::scheduleCleanup)
        shareFile = null
    }

    DisposableEffect(Unit) {
        onDispose {
            shareFile?.let(RetrospectivaShareRenderer::scheduleCleanup)
            shareFile = null
        }
    }

    LaunchedEffect(store) {
        store.refreshUnlockedYears()
        store.openRetrospectiva()
    }

    BookclubDetailScaffold(
        title = copy.retrospectivaTitle,
        backLabel = copy.text("backAction"),
        onBack = dismiss,
    ) {
        BookclubPage(
            flow = BookclubPageFlow.Page,
            backdrop = PageBackdrop.Achievements,
            modifier = Modifier.testTag("retrospectiva.content"),
        ) {
        RetrospectivaYearPicker(store.years, state.selectedYear, copy) { year ->
            scope.launch { pager.scrollToPage(0); store.openRetrospectiva(year) }
        }
        val snapshot = state.retrospectiva
        when {
            snapshot != null -> {
                state.retrospectivaErrorCode?.let { RetrospectivaRetry(store, copy, scope, it == "RETROSPECTIVA_LOCKED") }
                HorizontalPager(
                    state = pager,
                    modifier = Modifier.fillMaxWidth().height(BookclubPerksMetric.storyHeight).testTag("retrospectiva.story"),
                ) { index -> RetrospectivaStoryPage(pages[index], snapshot, copy) }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookclubButton(
                        copy.retrospectivaPreviousPage,
                        onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
                        enabled = pager.currentPage > 0,
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                        modifier = Modifier.testTag("retrospectiva.page.previous"),
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        copy.retrospectivaPagePosition(pager.currentPage + 1, pages.size),
                        modifier = Modifier.testTag("retrospectiva.page.position"),
                        style = BookclubThemeValues.type.labelSmall,
                    )
                    Spacer(Modifier.weight(1f))
                    BookclubButton(
                        copy.retrospectivaNextPage,
                        onClick = { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(pages.lastIndex)) } },
                        enabled = pager.currentPage < pages.lastIndex,
                        variant = BookclubButtonVariant.Text,
                        size = BookclubButtonSize.Small,
                        fullWidth = false,
                        modifier = Modifier.testTag("retrospectiva.page.next"),
                    )
                }
                RetrospectivaShareSection(
                    snapshot = snapshot,
                    includeIdentity = includeIdentity,
                    identity = shareIdentity?.trim()?.takeIf(String::isNotEmpty),
                    isRendering = isRendering,
                    shareFailed = shareFailed,
                    copy = copy,
                    onIncludeIdentityChange = { includeIdentity = it },
                    onShare = {
                        if (!isRendering) {
                            isRendering = true
                            shareFailed = false
                            scope.launch {
                                val file = runCatching {
                                    val image = RetrospectivaShareRenderer.render(
                                        context = context,
                                        snapshot = snapshot,
                                        identity = if (includeIdentity) shareIdentity?.trim()?.takeIf(String::isNotEmpty) else null,
                                        copy = copy,
                                        darkTheme = isDarkTheme,
                                    )
                                    RetrospectivaShareRenderer.writeTemporaryPNG(context, image)
                                }.getOrNull()
                                if (file != null) {
                                    shareFile?.let(RetrospectivaShareRenderer::scheduleCleanup)
                                    shareFile = file
                                    runCatching { shareLauncher.launch(RetrospectivaShareRenderer.chooserIntent(context, file)) }
                                        .onFailure { file.delete(); shareFile = null }
                                    shareFailed = shareFile == null
                                } else {
                                    shareFailed = true
                                }
                                isRendering = false
                            }
                        }
                    },
                )
            }
            state.retrospectivaErrorCode != null || state.yearsFailed -> RetrospectivaRetry(
                store,
                copy,
                scope,
                state.retrospectivaErrorCode == "RETROSPECTIVA_LOCKED",
            )
            else -> {
                BookclubSkeletonLine(BookclubThemeValues.type.headlineSmall, label = copy.retrospectivaLoading)
            }
        }
        }
    }
}

@Composable
private fun RetrospectivaRetry(
    store: ReadingInsightsStore,
    copy: com.bookclub.app.core.copy.BookclubCopy,
    scope: kotlinx.coroutines.CoroutineScope,
    locked: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubNotice(
            if (locked) copy.retrospectivaNotAvailable else copy.retrospectivaLoadFailed,
            isError = false,
        )
        BookclubButton(
            copy.retryAction,
            { scope.launch { store.refreshUnlockedYears(); store.openRetrospectiva() } },
            variant = BookclubButtonVariant.Tonal,
            size = BookclubButtonSize.Medium,
            modifier = Modifier.testTag("retrospectiva.retry"),
        )
    }
}
