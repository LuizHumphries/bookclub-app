package com.bookclub.app.feature.clubs.members

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.feature.clubs.detail.components.ClubDetailLoadingState
import com.bookclub.app.feature.clubs.detail.models.*
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.members.models.ClubMemberChange
import com.bookclub.app.feature.clubs.members.components.*
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ClubMembersView(clubID: String, service: ClubService, onDeparted: () -> Unit = {}, onMemberCountChanged: (Int) -> Unit = {}) {
    val copy = LocalProductCopy.current.bookclubCopy(LocalAppSettings.current.language)
    val auth = LocalAuthService.current
    val dismiss = LocalDismiss.current
    val toasts = LocalBookclubToasts.current
    val scope = rememberCoroutineScope()
    val projection = remember(clubID, service) { ClubDetailProjection(service.snapshot(clubID)) }
    var isRefreshing by remember { mutableStateOf(false) }
    val selectedMembership = remember { mutableStateOf<APIClubMembership?>(null) }
    val pendingSafetyReportTarget = remember { mutableStateOf<SafetyReportTarget?>(null) }
    val safetyReportTarget = remember { mutableStateOf<SafetyReportTarget?>(null) }
    val isShowingSafetyReport = remember { mutableStateOf(false) }
    val capabilities = ClubDetailSurfaceCapabilities.resolve(projection.club, projection.memberships, projection.clubBookPolicy, isRefreshing)
    fun canReport(membership: APIClubMembership): Boolean = projection.club?.viewerMembership?.id?.let {
        membership.id != it && (auth.currentUser?.id == null || membership.user?.id != auth.currentUser?.id)
    } == true
    suspend fun refresh() {
        isRefreshing = true
        try { projection.apply(service.store(service.fetchSnapshot(clubID)))
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) {
            if (ClubMemberChange.isClubGone(error)) { service.forgetSnapshot(clubID); onDeparted(); dismiss() }
            else projection.loadError = copy.text("clubLoadFailedTitle")
        } finally { isRefreshing = false }
    }
    LaunchedEffect(clubID) { refresh() }
    BookclubDetailScaffold("", copy.text("backAction"), dismiss) {
        ClubMembersSheets(clubID, service, copy, capabilities.allowsMutation(capabilities.canManageMembers), ::canReport,
            selectedMembership, pendingSafetyReportTarget, safetyReportTarget, isShowingSafetyReport,
            onMemberChanged = { previous, updated ->
                service.applyMemberChange(clubID, previous.id, updated)?.let(projection::apply)
                onMemberCountChanged(projection.memberships.count { it.state == "active" })
                ClubMemberChange.toast(previous, updated, copy)?.let { toasts.show(it) }
            }) {
            BookclubPage(flow = BookclubPageFlow.Page, backdrop = PageBackdrop.None, topPadding = BookclubSpace.zero,
                isRefreshing = isRefreshing, onRefresh = { scope.launch { refresh() } }, modifier = Modifier.testTag("club.members.screen")) {
                Text(copy.text("clubMembersTitle"), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
                projection.loadError?.let { BookclubNotice(it, true) }
                if (projection.club == null && projection.loadError == null) ClubDetailLoadingState(copy.text("clubLoading"))
                else if (projection.memberships.isEmpty()) Text(copy.text("clubNoMembers"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                else androidx.compose.foundation.layout.Box(Modifier.testTag("club.members.list")) {
                    ClubMembersList(projection.memberships, copy, capabilities.allowsMutation(capabilities.canManageMembers), ::canReport) { selectedMembership.value = it }
                }
            }
        }
    }
}
