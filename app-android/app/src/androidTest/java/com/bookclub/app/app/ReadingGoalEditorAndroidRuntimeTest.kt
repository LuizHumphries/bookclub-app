package com.bookclub.app.app

import android.os.Bundle
import android.os.SystemClock
import android.view.Choreographer
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.bookclub.app.ui.LocalBookclubTaskScope
import kotlinx.coroutines.delay
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.readinggoal.views.LocalReadingGoalDismiss
import com.bookclub.app.feature.readinggoal.views.ReadingGoalView
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.LocalProductLanguage
import com.bookclub.app.ui.theme.BookclubTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Exercises the actual goal editor while its store receives a new server snapshot. */
@RunWith(AndroidJUnit4::class)
class ReadingGoalEditorAndroidRuntimeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun draftSurvivesRefreshUpdatingInitialTargetWhileEditorIsOpen() = runBlocking {
        val fixture = ReadingFixture(
            context = context,
            existingRecord = true,
            failCompletion = false,
            initialReadingGoalTarget = 12,
            includeReadingGoalResponses = true,
        )
        instrumentation.uiAutomation.executeShellCommand(
            "pm grant ${context.packageName} android.permission.POST_NOTIFICATIONS",
        ).close()
        instrumentation.uiAutomation.executeShellCommand(
            "pm grant ${context.packageName} android.permission.ACCESS_LOCAL_NETWORK",
        ).close()
        val viewModelStore = ViewModelStore()
        lateinit var viewModel: SessionViewModel
        instrumentation.runOnMainSync {
            viewModel = fixture.newViewModel()
            viewModelStore.put("reading-goal-editor-test", viewModel)
        }
        var activity: ActivityScenario<MainActivity>? = null
        try {
            await(viewModel, "authenticated test session") {
                it.session is SessionState.Authenticated
            }
            val year = viewModel.readingGoalStore.currentYear
            await(viewModel, "initial reading goal") {
                viewModel.readingGoalStore.uiState.value.viewsByYear[year]?.targetBooks == 12 &&
                    year !in viewModel.readingGoalStore.uiState.value.loadingYears
            }

            val copy = ProductCopy.load(context)
            val scenario = ActivityScenario.launch(MainActivity::class.java)
            activity = scenario
            scenario.onActivity { host ->
                host.setContent {
                    androidx.compose.runtime.CompositionLocalProvider(
                        LocalProductCopy provides copy,
                        LocalProductLanguage provides ProductLanguage.EnglishUS,
                        LocalReadingGoalDismiss provides {},
                        LocalBookclubTaskScope provides viewModel.viewModelScope,
                    ) {
                        Box(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                            BookclubTheme(darkTheme = false) {
                                ReadingGoalView(viewModel.readingGoalStore, viewModel.libraryStore, onOpenBook = {})
                            }
                        }
                    }
                }
            }
            await(viewModel, "rendered reading goal") {
                viewModel.readingGoalStore.uiState.value.viewsByYear[year]?.targetBooks == 12 &&
                    year !in viewModel.readingGoalStore.uiState.value.loadingYears
            }

            val edit = awaitNode("reading-goal.edit")
            assertTrue("edit control is clickable", edit.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            edit.recycle()

            val field = awaitNode("reading-goal.editor.field")
            assertTrue("editor field accepts focus", field.performAction(AccessibilityNodeInfo.ACTION_FOCUS))
            val text = Bundle().apply {
                putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, "24")
            }
            assertTrue("editor field accepts text", field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, text))
            field.recycle()
            assertEquals("24", awaitNode("reading-goal.editor.field").useText())

            val goalPath = "/v1/reading-goals/$year"
            val readsBeforeRefresh = fixture.requestCount("GET", goalPath)
            fixture.setReadingGoalTarget(15)
            instrumentation.runOnMainSync { viewModel.onAppResume(notificationPermissionGranted = false) }
            await(viewModel, "refreshed reading goal target") {
                viewModel.readingGoalStore.uiState.value.viewsByYear[year]?.targetBooks == 15 &&
                    year !in viewModel.readingGoalStore.uiState.value.loadingYears
            }
            withTimeout(10_000) {
                viewModel.readingGoalStore.uiState.first {
                    it.viewsByYear[year]?.targetBooks == 15 && year !in it.loadingYears
                }
            }
            awaitRenderedFrames(scenario)
            instrumentation.uiAutomation.clearCache()

            assertTrue("foreground refresh requests the current goal", fixture.requestCount("GET", goalPath) > readsBeforeRefresh)
            assertEquals("editing a draft does not save it", 0, fixture.requestCount("PUT", goalPath))
            val fieldAfterRefresh = awaitNode("reading-goal.editor.field")
            assertTrue("accessibility node refreshes", fieldAfterRefresh.refresh())
            assertEquals("24", fieldAfterRefresh.useText())
        } finally {
            activity?.close()
            instrumentation.runOnMainSync { viewModelStore.clear() }
            fixture.close()
        }
    }

    private fun awaitNode(testTag: String): AccessibilityNodeInfo {
        val deadline = SystemClock.uptimeMillis() + 10_000
        while (SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            val root = instrumentation.uiAutomation.rootInActiveWindow
            val match = root?.let { findNodeWithViewId(it, testTag) }
            root?.recycle()
            match?.let { return it }
            SystemClock.sleep(100)
        }
        val root = instrumentation.uiAutomation.rootInActiveWindow
        val hierarchy = root?.let(::describeTree).orEmpty()
        root?.recycle()
        throw AssertionError("Timed out waiting for native resource id $testTag; hierarchy=$hierarchy")
    }

    private fun findNodeWithViewId(node: AccessibilityNodeInfo, viewId: String): AccessibilityNodeInfo? {
        if (node.viewIdResourceName == viewId) return AccessibilityNodeInfo.obtain(node)
        repeat(node.childCount) { index ->
            val child = node.getChild(index) ?: return@repeat
            val match = findNodeWithViewId(child, viewId)
            child.recycle()
            if (match != null) return match
        }
        return null
    }

    private fun describeTree(node: AccessibilityNodeInfo, depth: Int = 0): String = buildString {
        append("  ".repeat(depth))
        append("${node.className} id=${node.viewIdResourceName} text=${node.text} desc=${node.contentDescription}\n")
        repeat(node.childCount) { index ->
            node.getChild(index)?.let { child ->
                append(describeTree(child, depth + 1))
                child.recycle()
            }
        }
    }

    private fun awaitRenderedFrames(activity: ActivityScenario<MainActivity>) {
        val frame = CountDownLatch(1)
        activity.onActivity { host ->
            host.window.decorView.postOnAnimation {
                Choreographer.getInstance().postFrameCallback {
                    Choreographer.getInstance().postFrameCallback { frame.countDown() }
                }
            }
        }
        assertTrue("two Compose frames render after the refreshed target", frame.await(5, TimeUnit.SECONDS))
        instrumentation.waitForIdleSync()
    }

    private fun AccessibilityNodeInfo.useText(): String {
        val value = text?.toString().orEmpty()
        recycle()
        return value
    }

    private suspend fun await(
        viewModel: SessionViewModel,
        description: String,
        predicate: (BookclubUiState) -> Boolean,
    ): BookclubUiState = try {
        withTimeout(20_000) {
            while (!predicate(viewModel.state.value)) delay(25)
            viewModel.state.value
        }
    } catch (error: TimeoutCancellationException) {
        throw AssertionError("$description timed out; state=${viewModel.state.value}", error)
    }
}
