package com.bookclub.app.feature.home.components

import androidx.activity.compose.BackHandler
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.network.ApiCallException
import com.bookclub.app.core.network.ApiFailure
import com.bookclub.app.feature.clubs.models.ClubSummary
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun HomeClubReopenSheet(club: ClubSummary, copy: BookclubCopy, onReopen: suspend (String, String) -> Unit) {
    var isWorking by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var mutationID by remember { mutableStateOf<String?>(null) }
    val scope = LocalBookclubTaskScope.current
    val auth = LocalAuthService.current
    val accountID = remember { auth.currentUser?.id }; val session = remember { auth.sessionGeneration }
    fun isCurrentSession() = auth.currentUser?.id == accountID && auth.sessionGeneration == session
    val dismiss = LocalDismiss.current
    val allowed = LocalBookclubSheetDismissAllowed.current
    SideEffect { allowed?.value = !isWorking }
    DisposableEffect(allowed) { onDispose { allowed?.value = true } }
    BackHandler(isWorking) {}
    val title = copy.text(if (isWorking) "clubLifecycleReopening" else if (errorMessage != null) "clubLifecycleRetry" else "clubReopenAction")
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.stackMd, bottomPadding = BookclubSpace.stackLg) {
        Text(copy.text("clubReopenTitle", parameters = mapOf("name" to club.visibleName(copy.text("clubRestrictedFallback")))), style = BookclubThemeValues.type.headlineMedium)
        Text(copy.text("clubReopenBody", parameters = mapOf("name" to club.visibleName(copy.text("clubRestrictedFallback")))), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        errorMessage?.let { BookclubNotice(it, true) }
        BookclubButton(title, {
            if (!isWorking && club.canReopen) {
                val id = mutationID ?: UUID.randomUUID().toString(); mutationID = id; errorMessage = null; isWorking = true
                scope.launch {
                    try { onReopen(club.id, id); if (isCurrentSession()) dismiss() }
                    catch (_: CancellationException) { mutationID = null }
                    catch (error: Throwable) {
                        if (!isCurrentSession()) return@launch
                        val connectivity = error is ApiCallException && error.failure is ApiFailure.Transport
                        if (!connectivity) mutationID = null
                        errorMessage = copy.text(if (connectivity) "clubLifecycleConnectivityFailed" else "clubLifecycleFailed")
                    } finally { isWorking = false }
                }
            }
        }, size = BookclubButtonSize.Large, isLoading = isWorking, enabled = !isWorking && club.canReopen)
        BookclubButton(copy.cancelAction, dismiss, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
