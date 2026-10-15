package com.bookclub.app.ui

import android.Manifest
import android.graphics.Rect
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bookclub.app.MainActivity
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.app.ProductSheetHost
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.ui.theme.BookclubTheme
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

private const val OPEN_NOTE = "Open note"
private const val CLUB_TAB = "Clubs tab"
private const val CLUB_ACTION = "Club action"
private const val NOTE_TITLE = "Add note for The Quiet Atlas"
private const val NOTE_INPUT = "Note input"
private const val CANCEL_NOTE = "Cancel note"
private const val SAVE_NOTE = "Save note"
private const val CONFIRM_DISCARD = "Discard note"
private const val CLOSE_SHEET = "Close sheet"
private const val DRAG_HANDLE = "Drag handle"

@RunWith(AndroidJUnit4::class)
class ClubVaultNoteDismissalAndroidRuntimeTest {
    @Test
    fun dirtyBackScrimAndDragRequireDiscardAndLeaveClubControlsReachableWithoutSaving() {
        val harness = launchHarness()
        try {
            harness.openNote()
            harness.enterDraft("A private draft")

            harness.pressBack()
            harness.assertSheetVisible()
            harness.pressBack()
            harness.assertSheetVisible()
            harness.tapScrim()
            harness.assertSheetVisible()
            harness.dragDown()
            harness.assertSheetVisible()
            // Repeated attempts after the rejected transition cannot leave a hidden modal host.
            harness.pressBack()
            harness.assertSheetVisible()

            harness.clickDescription(CANCEL_NOTE)
            harness.clickDescription(CONFIRM_DISCARD)
            harness.awaitSheetClosed()
            harness.assertCounts(saveRequests = 0, savedNotes = emptyList())

            harness.clickDescription(CLUB_TAB)
            harness.awaitText("Tab selections: 1")
            harness.clickDescription(CLUB_ACTION)
            harness.awaitText("Club actions: 1")
        } finally {
            harness.close()
        }
    }

    @Test
    fun delayedSaveFailureRetainsDraftAndSuccessfulRetryPersistsOnce() {
        val harness = launchHarness()
        try {
            harness.openNote()
            harness.enterDraft("A note that is still saving")

            harness.clickDescription(SAVE_NOTE)
            harness.assertCounts(saveRequests = 1, savedNotes = emptyList())
            harness.pressBack()
            harness.tapScrim()
            harness.dragDown()
            harness.assertSheetVisible()
            harness.assertCounts(saveRequests = 1, savedNotes = emptyList())

            harness.finishSave(succeeded = false)
            harness.assertInputText("A note that is still saving")
            harness.awaitText("Save failed")
            harness.assertCounts(saveRequests = 1, savedNotes = emptyList())

            harness.clickDescription(SAVE_NOTE)
            harness.assertCounts(saveRequests = 2, savedNotes = emptyList())
            harness.pressBack()
            harness.assertSheetVisible()
            harness.finishSave(succeeded = true)

            harness.awaitSheetClosed()
            harness.assertCounts(
                saveRequests = 2,
                savedNotes = listOf("A note that is still saving"),
            )
        } finally {
            harness.close()
        }
    }

    @Test
    fun cleanSheetDismissesByBackScrimAndDrag() {
        val harness = launchHarness()
        try {
            harness.openNote()
            harness.pressBack()
            harness.awaitSheetClosed()

            harness.openNote()
            harness.tapScrim()
            harness.awaitSheetClosed()

            harness.openNote()
            harness.dragDown()
            harness.awaitSheetClosed()

            harness.clickDescription(CLUB_TAB)
            harness.awaitText("Tab selections: 1")
            harness.clickDescription(CLUB_ACTION)
            harness.awaitText("Club actions: 1")
        } finally {
            harness.close()
        }
    }

    @Test
    fun draftArrivingDuringHideAnimationReversesTransitionAndRemainsRecoverable() {
        val harness = launchHarness()
        try {
            harness.openNote()
            harness.beginDragThenSetDraft("Arrived during the transition")
            harness.assertSheetVisible()
            harness.assertInputText("Arrived during the transition")

            harness.pressBack()
            harness.assertSheetVisible()
            harness.clickDescription(CANCEL_NOTE)
            harness.clickDescription(CONFIRM_DISCARD)
            harness.awaitSheetClosed()
            harness.assertCounts(saveRequests = 0, savedNotes = emptyList())

            harness.clickDescription(CLUB_TAB)
            harness.awaitText("Tab selections: 1")
            harness.clickDescription(CLUB_ACTION)
            harness.awaitText("Club actions: 1")
        } finally {
            harness.close()
        }
    }

    private fun launchHarness(): NoteSheetHarness {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.uiAutomation.grantRuntimePermission(
            "com.bookclub.app.debug",
            Manifest.permission.POST_NOTIFICATIONS,
        )
        val scenario = ActivityScenario.launch(MainActivity::class.java)
        val state = NoteSheetHarnessState()
        scenario.onActivity { activity ->
            activity.setContent {
                BookclubTheme { NoteSheetHarness(state) }
            }
        }
        val harness = NoteSheetHarness(scenario, state)
        harness.awaitText(OPEN_NOTE)
        return harness
    }

    private class NoteSheetHarness(
        private val scenario: ActivityScenario<MainActivity>,
        private val state: NoteSheetHarnessState,
    ) {
        private val instrumentation = InstrumentationRegistry.getInstrumentation()
        private val uiAutomation = instrumentation.uiAutomation

        fun close() = scenario.close()

        fun openNote() {
            clickDescription(OPEN_NOTE)
            awaitText(NOTE_TITLE)
            idle()
            SystemClock.sleep(400)
        }

        fun enterDraft(value: String) {
            val field = awaitNode { it.isEditable }
            tapNode(field)
            scenario.onActivity { state.draft = value }
            idle()
            awaitInputText(value)
        }

        fun assertInputText(value: String) {
            awaitInputText(value)
        }

        fun assertSheetVisible() {
            awaitText(NOTE_TITLE)
            awaitNode { it.contentDescription?.toString() == CLOSE_SHEET }
        }

        fun awaitSheetClosed() {
            awaitCondition("sheet dismissed") {
                findNode { it.text?.toString() == NOTE_TITLE } == null &&
                    findNode { it.contentDescription?.toString() == CLOSE_SHEET } == null
            }
        }

        fun tapScrim() = clickDescription(CLOSE_SHEET)

        fun clickDescription(description: String) {
            val node = awaitNode { it.contentDescription?.toString() == description }
            assertTrue("$description click accepted", performActionOnClickableAncestor(node))
            idle()
        }

        fun pressBack() {
            instrumentation.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            idle()
        }

        fun dragDown() {
            val handle = awaitNode { it.contentDescription?.toString() == DRAG_HANDLE }
            val bounds = Rect().also(handle::getBoundsInScreen)
            val startX = bounds.centerX().toFloat()
            val startY = bounds.centerY().toFloat()
            val rootBounds = Rect().also(findAllNodes().first()::getBoundsInScreen)
            val screenHeight = rootBounds.height().toFloat()
            val endY = minOf(
                rootBounds.bottom - 32f,
                startY + (screenHeight * 0.75f),
            )
            injectDrag(startX, startY, endY)
            idle()
        }

        fun beginDragThenSetDraft(value: String) {
            val handle = awaitNode { it.contentDescription?.toString() == DRAG_HANDLE }
            val handleBounds = Rect().also(handle::getBoundsInScreen)
            val startX = handleBounds.centerX().toFloat()
            val startY = handleBounds.centerY().toFloat()
            val downTime = SystemClock.uptimeMillis()
            inject(MotionEvent.ACTION_DOWN, downTime, downTime, startX, startY)
            inject(MotionEvent.ACTION_MOVE, downTime, downTime + 35, startX, startY + handleBounds.height())
            // The draft changes while the drag is active, before release selects a target anchor.
            scenario.onActivity { state.draft = value }
            val endY = instrumentation.targetContext.resources.displayMetrics.heightPixels * 0.82f
            val remainingSteps = 10
            var eventTime = maxOf(SystemClock.uptimeMillis(), downTime + 70L)
            for (step in 1..remainingSteps) {
                val fraction = step.toFloat() / remainingSteps
                val y = startY + (endY - startY) * fraction
                inject(MotionEvent.ACTION_MOVE, downTime, eventTime, startX, y)
                eventTime += 35L
            }
            inject(MotionEvent.ACTION_UP, downTime, eventTime, startX, endY)
            idle()
        }

        fun finishSave(succeeded: Boolean) {
            scenario.onActivity {
                check(state.isSaving)
                state.isSaving = false
                if (succeeded) {
                    state.savedNotes = state.savedNotes + state.draft
                    state.isSheetOpen = false
                } else {
                    state.saveFailed = true
                }
            }
            idle()
        }

        fun assertCounts(saveRequests: Int, savedNotes: List<String>) {
            scenario.onActivity {
                assertEquals(saveRequests, state.saveRequests)
                assertEquals(savedNotes, state.savedNotes)
            }
        }

        fun awaitInputText(value: String) {
            awaitText("Draft content: $value")
        }

        fun awaitText(text: String) {
            awaitNode { it.text?.toString() == text }
        }

        private fun performActionOnClickableAncestor(node: AccessibilityNodeInfo): Boolean {
            var target: AccessibilityNodeInfo? = node
            while (target != null) {
                if (target.isClickable && performAction(target, AccessibilityNodeInfo.ACTION_CLICK)) return true
                target = target.parent
            }
            return performAction(node, AccessibilityNodeInfo.ACTION_CLICK)
        }

        private fun performAction(node: AccessibilityNodeInfo, action: Int): Boolean =
            node.performAction(action)

        private fun injectDrag(startX: Float, startY: Float, endY: Float) {
            val downTime = SystemClock.uptimeMillis()
            inject(MotionEvent.ACTION_DOWN, downTime, downTime, startX, startY)
            val steps = 12
            for (step in 1..steps) {
                val eventTime = downTime + step * 35L
                val fraction = step.toFloat() / steps
                val y = startY + (endY - startY) * fraction
                inject(MotionEvent.ACTION_MOVE, downTime, eventTime, startX, y)
            }
            inject(
                MotionEvent.ACTION_UP,
                downTime,
                downTime + (steps + 1) * 35L,
                startX,
                endY,
            )
        }

        private fun tapNode(node: AccessibilityNodeInfo) {
            val bounds = Rect().also(node::getBoundsInScreen)
            val x = bounds.centerX().toFloat()
            val y = bounds.centerY().toFloat()
            val downTime = SystemClock.uptimeMillis()
            inject(MotionEvent.ACTION_DOWN, downTime, downTime, x, y)
            inject(MotionEvent.ACTION_UP, downTime, downTime + 40L, x, y)
            idle()
        }

        private fun inject(action: Int, downTime: Long, eventTime: Long, x: Float, y: Float) {
            val event = MotionEvent.obtain(downTime, eventTime, action, x, y, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            try {
                assertTrue("touch event injected", uiAutomation.injectInputEvent(event, true))
            } finally {
                event.recycle()
            }
        }

        private fun idle() {
            instrumentation.waitForIdleSync()
            SystemClock.sleep(100)
            instrumentation.waitForIdleSync()
        }

        private fun awaitCondition(description: String, condition: () -> Boolean) {
            val deadline = SystemClock.uptimeMillis() + TimeUnit.SECONDS.toMillis(8)
            do {
                instrumentation.waitForIdleSync()
                if (condition()) return
                SystemClock.sleep(50)
            } while (SystemClock.uptimeMillis() < deadline)
            val nodes = findAllNodes().take(80).joinToString(" | ") { node ->
                "${node.className}:${node.text}:${node.contentDescription}:click=${node.isClickable}:edit=${node.isEditable}"
            }
            assertTrue("Timed out waiting for $description; accessibility nodes=$nodes", condition())
        }

        private fun awaitNode(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo =
            requireNotNull(awaitNodeOrNull(predicate)) { "Expected accessibility node not found" }

        private fun findNode(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? =
            findAllNodes().firstOrNull(predicate)

        private fun awaitNodeOrNull(predicate: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? {
            var result: AccessibilityNodeInfo? = null
            awaitCondition("accessibility node") {
                result = findNode(predicate)
                result != null
            }
            return result
        }

        private fun findAllNodes(): List<AccessibilityNodeInfo> {
            val roots = (uiAutomation.windows.mapNotNull { it.root } +
                listOfNotNull(uiAutomation.rootInActiveWindow))
                .filter { it.packageName?.toString() == "com.bookclub.app.debug" }
            val result = mutableListOf<AccessibilityNodeInfo>()
            roots.forEach { visit(it, result) }
            return result
        }

        private fun visit(node: AccessibilityNodeInfo, result: MutableList<AccessibilityNodeInfo>) {
            result += node
            for (index in 0 until node.childCount) {
                node.getChild(index)?.let { visit(it, result) }
            }
        }
    }

}

private class NoteSheetHarnessState {
    var isSheetOpen by mutableStateOf(false)
    var draft by mutableStateOf("")
    var isSaving by mutableStateOf(false)
    var saveFailed by mutableStateOf(false)
    var confirmingDiscard by mutableStateOf(false)
    var saveRequests by mutableStateOf(0)
    var savedNotes by mutableStateOf(emptyList<String>())
    var clubControlActions by mutableStateOf(0)
    var clubTabSelections by mutableStateOf(0)
}

@Composable
private fun NoteSheetHarness(state: NoteSheetHarnessState) {
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Quiet Atlas Club Vault")
            Button(
                onClick = {
                    state.draft = ""
                    state.isSaving = false
                    state.saveFailed = false
                    state.confirmingDiscard = false
                    state.isSheetOpen = true
                },
                modifier = Modifier.semantics { contentDescription = OPEN_NOTE },
            ) { Text(OPEN_NOTE) }
            Button(
                onClick = { state.clubTabSelections += 1 },
                modifier = Modifier.semantics { contentDescription = CLUB_TAB },
            ) { Text(CLUB_TAB) }
            Button(
                onClick = { state.clubControlActions += 1 },
                modifier = Modifier.semantics { contentDescription = CLUB_ACTION },
            ) { Text(CLUB_ACTION) }
            Text("Tab selections: ${state.clubTabSelections}")
            Text("Club actions: ${state.clubControlActions}")
            Text("Save requests: ${state.saveRequests}")
        }

        if (state.isSheetOpen) {
            ProductSheetHost(
                sheet = ProductSheet.NoteEditor("user-book", "club", "club-book"),
                blocksDismissal = state.draft.isNotBlank() || state.isSaving,
                onDismissRequest = { state.isSheetOpen = false },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(NOTE_TITLE)
                    BasicTextField(
                        value = state.draft,
                        onValueChange = { state.draft = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = NOTE_INPUT },
                    )
                    Text("Draft content: ${state.draft}")
                    if (state.saveFailed) Text("Save failed")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                if (state.draft.isBlank()) {
                                    state.isSheetOpen = false
                                } else {
                                    state.confirmingDiscard = true
                                }
                            },
                            modifier = Modifier.semantics { contentDescription = CANCEL_NOTE },
                        ) { Text("Cancel") }
                        Button(
                            onClick = {
                                state.saveRequests += 1
                                state.isSaving = true
                                state.saveFailed = false
                            },
                            modifier = Modifier.semantics { contentDescription = SAVE_NOTE },
                        ) { Text("Save") }
                    }
                }
            }
        }

        if (state.confirmingDiscard) {
            AlertDialog(
                onDismissRequest = { state.confirmingDiscard = false },
                title = { Text("Discard this note?") },
                text = { Text("Your unsaved note will be discarded.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            state.confirmingDiscard = false
                            state.draft = ""
                            state.isSheetOpen = false
                        },
                        modifier = Modifier.semantics { contentDescription = CONFIRM_DISCARD },
                    ) { Text("Discard note") }
                },
                dismissButton = {
                    TextButton(onClick = { state.confirmingDiscard = false }) { Text("Keep editing") }
                },
            )
        }
    }
}
