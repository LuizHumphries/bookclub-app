package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.*
import com.bookclub.app.core.product.PartialDate
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.feature.clubs.services.*
import com.bookclub.app.feature.search.models.BookSearchItem
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastReadSetupSheet(clubID: String, item: BookSearchItem, service: ClubService, copy: BookclubCopy,
    submissionErrorMessage: MutableState<String?>, onSubmit: suspend (String, List<String>, PartialDate?) -> Boolean) {
    val dismiss = LocalDismiss.current
    val scope = rememberCoroutineScope()
    var members by remember { mutableStateOf<List<APIClubMembership>>(emptyList()) }
    var notReadMembershipIDs by remember { mutableStateOf<Set<String>>(emptySet()) }
    var memberCompletion by remember { mutableStateOf("all_read") }
    var readOn by remember { mutableStateOf<PartialDate?>(PartialDate.today()) }
    var isLoadingMembers by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }
    var memberLoadErrorMessage by remember { mutableStateOf<String?>(null) }
    suspend fun loadMembers() {
        isLoadingMembers = true; memberLoadErrorMessage = null; submissionErrorMessage.value = null
        try { members = service.memberships(clubID).memberships.filter { it.state == "active" }; isLoadingMembers = false
        } catch (error: CancellationException) { throw error
        } catch (error: Throwable) { isLoadingMembers = false; memberLoadErrorMessage = localizedAPIErrorMessage(error, copy, copy.text("clubPastReadMembersFailed")) }
    }
    fun submit() {
        if (isSubmitting || (memberCompletion != "all_read" && notReadMembershipIDs.isEmpty())) return
        isSubmitting = true; submissionErrorMessage.value = null
        val completion = memberCompletion; val selected = notReadMembershipIDs.sorted(); val date = readOn
        service.scope.launch { try { if (onSubmit(completion, selected, date)) dismiss() } finally { isSubmitting = false } }
    }
    LaunchedEffect(Unit) { loadMembers() }
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("clubAddPastReadTitle"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = dismiss) { Text(copy.cancelAction, style = BookclubThemeValues.type.labelBold) } }) }) { insets ->
        Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Text(item.title, style = BookclubThemeValues.type.headlineLarge)
                    Text(item.authorLine, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                when {
                    isLoadingMembers -> Column { CircularProgressIndicator(color = BookclubThemeValues.colors.primary); Text(copy.text("clubPastReadMembersLoading")) }
                    memberLoadErrorMessage != null -> {
                        BookclubNotice(memberLoadErrorMessage!!, true)
                        BookclubButton(copy.text("clubPastReadReviewRetry"), { scope.launch { loadMembers() } }, size = BookclubButtonSize.Medium)
                    }
                    members.isEmpty() -> BookclubNotice(copy.text("clubPastReadNoMembers"), true)
                    else -> {
                        submissionErrorMessage.value?.let {
                            BookclubNotice(it, true)
                            BookclubButton(copy.text("clubPastReadReviewRetry"), ::submit, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                            Text(copy.text("clubPastReadMemberCompletionLabel"), style = BookclubThemeValues.type.headlineSmall)
                            SingleChoiceSegmentedButtonRow {
                                listOf("all_read", "some_not_read").forEachIndexed { index, option ->
                                    SegmentedButton(memberCompletion == option, { memberCompletion = option }, shape = SegmentedButtonDefaults.itemShape(index, 2)) {
                                        Text(copy.text(if (option == "all_read") "clubPastReadAllRead" else "clubPastReadSomeNotRead"))
                                    }
                                }
                            }
                            if (memberCompletion == "some_not_read") {
                                Text(copy.text("clubPastReadMemberSelectionLabel"), style = BookclubThemeValues.type.labelBold, color = BookclubThemeValues.colors.onSurfaceVariant)
                                members.forEach { member -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(member.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback"), Modifier.weight(1f))
                                    Switch(member.id in notReadMembershipIDs, { checked -> notReadMembershipIDs = if (checked) notReadMembershipIDs + member.id else notReadMembershipIDs - member.id })
                                } }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                            BookclubPartialDatePicker(title = copy.text("clubPastReadDateLabel"), unknownLabel = copy.text("clubPastReadDateUnknown"),
                                copy = LocalProductCopy.current, language = copy.language, identifier = "club.past-read.date", unknownIdentifier = "club.past-read.date-unknown",
                                value = readOn, onValueChange = { readOn = it })
                        }
                        BookclubButton(copy.text("clubPastReadSave"), ::submit, modifier = Modifier.testTag("club.past-read.save"),
                            size = BookclubButtonSize.Large, isLoading = isSubmitting, enabled = !isSubmitting && (memberCompletion == "all_read" || notReadMembershipIDs.isNotEmpty()))
                    }
                }
            }
        }
    }
}
