package com.bookclub.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.Club
import com.bookclub.app.core.product.ClubBook
import com.bookclub.app.core.product.ClubInvitation
import com.bookclub.app.core.product.ClubMembership
import com.bookclub.app.core.product.ClubReading
import com.bookclub.app.core.product.ClubSnapshot
import com.bookclub.app.core.product.LibraryEntry
import com.bookclub.app.core.product.ReadingStatus
import com.bookclub.app.core.product.SharedClubBookEntry
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubBackHeader
import com.bookclub.app.ui.components.BookclubBadge
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.components.BookclubChip
import com.bookclub.app.ui.components.BookclubClubMark
import com.bookclub.app.ui.components.BookclubCover
import com.bookclub.app.ui.components.BookclubEmptyState
import com.bookclub.app.ui.components.BookclubField
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.components.BookclubProgressDial
import com.bookclub.app.ui.components.BookclubRating
import com.bookclub.app.ui.components.BookclubSectionTitle
import com.bookclub.app.ui.components.BookclubSkeletonRows
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun ClubsScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val library = state.product.library
    val clubsState = state.product.clubs
    Box(Modifier.fillMaxSize()) {
        BookclubPage {
            Text(copy.text("clubsTitle", language), style = BookclubThemeValues.type.headlineLarge)
            clubsState.mutationMessage?.takeIf { !clubsState.mutationFailed }?.let { BookclubNotice(it, false) }
            when {
                library.clubs.isEmpty() && (clubsState.isLoadingList || library.isInitialLoad) ->
                    BookclubSkeletonRows(copy.text("clubsLoading", language), rows = 3)
                library.clubs.isEmpty() && clubsState.listError != null -> BookclubEmptyState(
                    title = copy.text("clubsLoadFailed", language),
                    body = copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadProduct(true) },
                )
                library.clubs.isEmpty() -> BookclubEmptyState(
                    title = copy.text("noClubsTitle", language),
                    body = copy.text("noClubsBody", language),
                    icon = Icons.Outlined.Groups,
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    library.clubs.forEach { club ->
                        ClubListRow(club, clubsState.snapshots[club.id], copy, language) {
                            actions.openDetail(AppRoute.Club(club.id))
                        }
                    }
                }
            }
            Spacer(Modifier.height(112.dp))
        }
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            SmallFloatingActionButton(
                onClick = { actions.showSheet(ProductSheet.EnterClub) },
                containerColor = BookclubThemeValues.colors.primaryFixed,
                contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = copy.text("clubsEnterAccessibility", language))
            }
            FloatingActionButton(
                onClick = { actions.openDetail(AppRoute.CreateClub) },
                containerColor = BookclubThemeValues.colors.primary,
                contentColor = BookclubThemeValues.colors.onPrimary,
            ) {
                Icon(Icons.Outlined.Add, contentDescription = copy.text("clubsCreateAccessibility", language))
            }
        }
    }
}

@Composable
private fun ClubListRow(
    club: Club,
    snapshot: ClubSnapshot?,
    copy: ProductCopy,
    language: ProductLanguage,
    onOpen: () -> Unit,
) {
    val viewerReading = latestViewerReading(snapshot)
    val book = viewerReading?.let { row -> snapshot?.books?.firstOrNull { it.id == row.clubBookId } }
    val members = snapshot?.memberships?.count { it.state == "active" } ?: 0
    BookclubCard(onClick = onOpen) {
        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
            if (book == null) BookclubCover("Bookclub", null, width = 58.dp)
            else BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = 58.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(club.name, style = BookclubThemeValues.type.headlineSmall)
                Text(
                    when {
                        members > 0 && club.viewerMembership?.role == "owner" ->
                            "${memberCount(copy, language, members)} · ${copy.text("clubOwnerBadge", language)}"
                        members > 0 -> memberCount(copy, language, members)
                        club.state == "open" -> copy.text("clubOpen", language)
                        else -> copy.text("clubClosed", language)
                    },
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                Text(
                    book?.book?.title ?: copy.text("clubNoBookYet", language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun CreateClubScreen(state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val clubs = state.product.clubs
    val language = state.language
    var advanced by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            bytes?.let(actions.selectCreateClubImage)
        }
    }
    BookclubPage {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubCreateTitle", language), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubCreateSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        ClubImagePicker(
            name = clubs.createName.ifBlank { copy.text("clubNamePlaceholder", language) },
            imageReference = clubs.createImageReference,
            error = clubs.imageErrors[CREATE_IMAGE_KEY],
            copy = copy,
            language = language,
            onPick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onRemove = actions.removeCreateClubImage,
        )
        BookclubField(
            label = copy.text("clubNameLabel", language),
            placeholder = copy.text("clubNamePlaceholder", language),
            value = clubs.createName,
            onValueChange = actions.updateCreateClubName,
            errorMessage = clubs.createError?.takeIf { clubs.createName.isBlank() },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("clubDescriptionLabel", language), style = BookclubThemeValues.type.labelBold)
            OutlinedTextField(
                value = clubs.createDescription,
                onValueChange = actions.updateCreateClubDescription,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(copy.text("clubDescriptionPlaceholder", language)) },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(BookclubRadius.input),
            )
        }
        BookclubCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(copy.text("clubRulesTitle", language), style = BookclubThemeValues.type.labelBold)
                    Text(
                        copy.text("clubRulesSubtitle", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { actions.showSheet(ProductSheet.ClubRulesInfo) }) {
                    Icon(Icons.Outlined.Info, contentDescription = copy.text("clubRulesInfoTitle", language))
                }
            }
            TextButton(onClick = { advanced = !advanced }, modifier = Modifier.fillMaxWidth()) {
                Text(if (advanced) "⌃" else "⌄")
            }
            if (advanced) {
                HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                ClubPolicyPicker(
                    copy.text("clubRuleImportLabel", language),
                    listOf(
                        "forbidden" to copy.text("clubRuleImportForbidden", language),
                        "after_import" to copy.text("clubRuleImportAfterImport", language),
                        "full_record" to copy.text("clubRuleImportFullRecord", language),
                    ),
                    clubs.createImportPolicy,
                ) { actions.setCreateClubPolicies(it, clubs.createPointPolicy) }
                ClubPolicyPicker(
                    copy.text("clubRulePointsLabel", language),
                    listOf(
                        "eligible" to copy.text("clubRulePointsEligible", language),
                        "not_eligible" to copy.text("clubRulePointsNotEligible", language),
                    ),
                    clubs.createPointPolicy,
                ) { actions.setCreateClubPolicies(clubs.createImportPolicy, it) }
            }
        }
        clubs.createError?.let { BookclubNotice(it, true) }
        BookclubButton(
            copy.text("clubCreateSubmit", language),
            actions.createClub,
            isLoading = clubs.isCreating,
        )
    }
}

@Composable
internal fun ClubImagePicker(
    name: String,
    imageReference: String?,
    error: String?,
    copy: ProductCopy,
    language: ProductLanguage,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    BookclubCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            if (imageReference == null) {
                Box(
                    Modifier.size(56.dp).background(BookclubThemeValues.colors.primaryFixed, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, tint = BookclubThemeValues.colors.primary) }
            } else {
                BookclubClubMark(name, imageReference, size = 56.dp)
            }
            Column(Modifier.weight(1f)) {
                Text(copy.text("clubImageLabel", language), style = BookclubThemeValues.type.labelBold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onPick) {
                        Text(copy.text(if (imageReference == null) "clubImageAdd" else "clubImageChange", language))
                    }
                    if (imageReference != null) {
                        TextButton(onClick = onRemove) { Text(copy.text("clubImageRemove", language)) }
                    }
                }
            }
        }
        error?.let { Text(it, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.error) }
    }
}

@Composable
internal fun ClubPolicyPicker(
    title: String,
    options: List<Pair<String, String>>,
    selection: String,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Row {
            Text(title, modifier = Modifier.weight(1f), style = BookclubThemeValues.type.labelBold)
            Text(
                options.firstOrNull { it.first == selection }?.second.orEmpty(),
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.primary,
            )
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            options.forEach { (id, label) ->
                BookclubChip(label, selection == id, onClick = { onSelect(id) })
            }
        }
    }
}

@Composable
fun EnterClubScreen(
    invitationToken: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    LaunchedEffect(invitationToken) {
        if (invitationToken.isNotBlank() && state.product.clubs.invitationToken != invitationToken) {
            actions.updateInvitationToken(invitationToken)
        }
    }
    BookclubPage {
        BookclubBackHeader(copy.text("backAction", state.language), actions.closeDetail)
        EnterClubContent(invitationToken, state, copy, actions)
    }
}

@Composable
internal fun EnterClubContent(
    initialToken: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubs = state.product.clubs
    Text(copy.text("clubEnterTitle", language), style = BookclubThemeValues.type.headlineLarge)
    Text(
        copy.text(if (initialToken.isEmpty()) "clubEnterSubtitle" else "clubInviteJoinBody", language),
        style = BookclubThemeValues.type.bodyLarge,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
    BookclubField(
        label = copy.text("clubEnterTokenLabel", language),
        placeholder = copy.text("clubEnterTokenPlaceholder", language),
        value = clubs.invitationToken,
        onValueChange = actions.updateInvitationToken,
        errorMessage = clubs.invitationError,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { actions.acceptInvitation(initialToken.takeIf(String::isNotBlank)) }),
    )
    BookclubButton(
        copy.text(if (initialToken.isEmpty()) "clubEnterAction" else "clubInviteJoinAction", language),
        onClick = { actions.acceptInvitation(initialToken.takeIf(String::isNotBlank)) },
        enabled = clubs.invitationToken.trim().isNotEmpty() && !clubs.isAcceptingInvitation,
        isLoading = clubs.isAcceptingInvitation,
    )
}

@Composable
fun ClubDetailScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val clubsState = state.product.clubs
    val snapshot = clubsState.snapshots[clubId]
    val isLoading = clubId in clubsState.loadingClubIds
    LaunchedEffect(clubId) { actions.loadClub(clubId, false) }

    if (snapshot == null) {
        BookclubPage {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (isLoading || clubsState.detailErrors[clubId] == null) {
                BookclubSkeletonRows(copy.text("clubLoading", language), rows = 4)
            } else {
                BookclubEmptyState(
                    title = copy.text("clubLoadFailedTitle", language),
                    body = clubsState.detailErrors[clubId] ?: copy.text("clubLoadFailed", language),
                    icon = Icons.Outlined.Groups,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            }
        }
        return
    }

    val capabilities = clubCapabilities(snapshot)
    Box(Modifier.fillMaxSize()) {
        BookclubPage(
            isRefreshing = isLoading,
            onRefresh = { actions.loadClub(clubId, true) },
        ) {
            ClubDetailTopBar(snapshot, capabilities, state, copy, actions)
            ClubIdentity(snapshot, copy, language)
            if (snapshot.club.state != "open") {
                BookclubNotice(
                    copy.text(
                        if (snapshot.club.state == "closed") "clubClosedNotice" else "clubUnknownStateNotice",
                        language,
                    ),
                    false,
                )
            }
            if (isLoading) {
                BookclubNotice(copy.text("clubLifecycleRefreshing", language), false)
            }
            clubsState.mutationMessage?.let { BookclubNotice(it, clubsState.mutationFailed) }
            ClubStats(snapshot, copy, language)

            BookclubSectionTitle(copy.text("clubBooksTitle", language))
            ClubBooksSection(snapshot, state.product.library.entries, capabilities, copy, language, actions)

            BookclubSectionTitle(copy.text("clubCompetitionTitle", language))
            ClubLeaderboard(snapshot, copy, language)

            BookclubSectionTitle(copy.text("clubMembersTitle", language))
            ClubMembersSection(snapshot, capabilities, copy, language, actions)

            if (snapshot.club.viewerMembership?.role in setOf("owner", "admin")) {
                BookclubSectionTitle(copy.text("clubReadingsTitle", language))
                ClubReadingsSection(snapshot, copy, language)
            }
            Spacer(Modifier.height(112.dp))
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(BookclubSpace.containerMargin),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            if (capabilities.canInvite) {
                SmallFloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubInvite(clubId)) },
                    containerColor = BookclubThemeValues.colors.primaryFixed,
                    contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
                ) {
                    Icon(Icons.Outlined.PersonAdd, contentDescription = copy.text("clubInviteAction", language))
                }
            }
            if (capabilities.canAddBook) {
                FloatingActionButton(
                    onClick = { actions.showSheet(ProductSheet.ClubBookPicker(clubId)) },
                    containerColor = BookclubThemeValues.colors.primary,
                    contentColor = BookclubThemeValues.colors.onPrimary,
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = copy.text("clubAddBookAction", language))
                }
            }
        }
    }
}

@Composable
private fun ClubDetailTopBar(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    var menuOpen by remember(snapshot.club.id) { mutableStateOf(false) }
    BookclubBackHeader(
        copy.text("backAction", language),
        actions.closeDetail,
        trailing = if (capabilities.hasMenu) {
            {
                Box {
                    IconButton(onClick = { menuOpen = true }, enabled = !state.product.clubs.isMutating) {
                        Icon(Icons.Outlined.MoreHoriz, contentDescription = copy.text("clubMoreActions", language))
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (capabilities.canInvite) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubInviteAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.PersonAdd, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubInvite(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canManageInvitations) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubInvitationsAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubInvitations(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canAddBook) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubAddBookAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookPicker(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canTransfer) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubTransferOwnershipAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.SwapHoriz, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.openDetail(AppRoute.ClubOwnershipTransfer(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canLeave && snapshot.club.viewerMembership?.role != "owner") {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubLeaveAction", language), color = BookclubThemeValues.colors.error) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLeave(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canSettings || capabilities.canDelete) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubSettingsAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubSettings(snapshot.club.id))
                                },
                            )
                        }
                        if (capabilities.canReopen) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubReopenAction", language)) },
                                leadingIcon = { Icon(Icons.Outlined.LockOpen, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.closeOrReopenClub(snapshot.club.id, true)
                                },
                            )
                        }
                        if (capabilities.canClose) {
                            DropdownMenuItem(
                                text = { Text(copy.text("clubCloseAction", language), color = BookclubThemeValues.colors.error) },
                                leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubLifecycle(snapshot.club.id, "close"))
                                },
                            )
                        }
                    }
                }
            }
        } else null,
    )
}

@Composable
private fun ClubIdentity(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val club = snapshot.club
    val memberCount = snapshot.memberships.count { it.state == "active" }
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
        BookclubClubMark(club.name, club.image, size = 72.dp)
        Text(club.name, style = BookclubThemeValues.type.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Icon(
                if (club.state == "open") Icons.Outlined.LockOpen else Icons.Outlined.Lock,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.small),
            )
            if (club.state == "closed") BookclubBadge(copy.text("clubClosed", language))
            else Text(
                copy.text(if (club.state == "open") "clubOpen" else "clubStateUnavailable", language),
                style = BookclubThemeValues.type.labelSmall,
            )
            Text("·", style = BookclubThemeValues.type.labelSmall)
            Text(memberCount(copy, language, memberCount), style = BookclubThemeValues.type.labelSmall)
        }
        club.description?.takeIf(String::isNotBlank)?.let {
            Text(it, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun ClubStats(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val pages = snapshot.readings.filter { it.outcome != "withdrawn" }.sumOf { it.trackedPages ?: 0 }
    val days = snapshot.club.createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() }
        ?.let { Duration.between(it.atZone(ZoneId.systemDefault()).toLocalDate().atStartOfDay(), LocalDate.now().atStartOfDay()).toDays().toInt() + 1 }
        ?.coerceAtLeast(1) ?: 1
    val values = listOf(
        snapshot.memberships.count { it.state == "active" } to copy.text("clubStatsMembers", language),
        snapshot.books.size to copy.text("clubStatsBooks", language),
        pages to copy.text("clubStatsPages", language),
        days to copy.text("clubStatsDays", language),
    )
    BookclubCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            values.forEachIndexed { index, (value, label) ->
                Column(Modifier.weight(1f)) {
                    Text(
                        value.toString(),
                        style = BookclubThemeValues.type.headlineMedium,
                        color = if (index == 2) BookclubThemeValues.colors.tertiary else BookclubThemeValues.colors.onSurface,
                    )
                    Text(label, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ClubBooksSection(
    snapshot: ClubSnapshot,
    library: List<LibraryEntry>,
    capabilities: ClubCapabilities,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    if (snapshot.books.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.AutoStories, copy.text("clubNoBooks", language))
        return
    }
    val latestByMember = latestOpenReadings(snapshot.readings)
    val counts = latestByMember.values.groupingBy(ClubReading::clubBookId).eachCount()
    val leaderId = counts.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
        .firstOrNull()?.key
    snapshot.books.sortedBy { if (it.state == "available") 0 else if (it.state == "archived") 2 else 1 }
        .forEach { book ->
            val viewerRows = snapshot.readings.filter {
                it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == book.id
            }
            val active = viewerRows.firstOrNull(ClubReading::isOpen)
            val latest = viewerRows.maxByOrNull { it.startedAt.orEmpty() }
            val personalStatus = library.firstOrNull {
                it.book.id == book.book.id ||
                    (!it.book.externalId.isNullOrBlank() && it.book.externalId == book.book.externalId)
            }?.status
            val badge = when {
                book.state == "archived" -> copy.text("clubArchivedBook", language) to false
                book.state != "available" -> copy.text("clubBookStateUnavailable", language) to false
                active != null && personalStatus == ReadingStatus.Paused -> copy.text("clubReadingPaused", language) to false
                active != null -> copy.text("clubReadingNow", language) to true
                latest?.outcome != null -> copy.text("clubReadingFinished", language) to false
                else -> copy.text("clubBookNotStarted", language) to false
            }
            BookclubCard(onClick = { actions.openDetail(AppRoute.ClubBook(snapshot.club.id, book.id)) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                    BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = 76.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                        Text(book.book.title, style = BookclubThemeValues.type.headlineSmall)
                        Text(
                            book.book.authorLine,
                            style = BookclubThemeValues.type.labelSmall,
                            color = BookclubThemeValues.colors.onSurfaceVariant,
                            maxLines = 2,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BookclubBadge(badge.first, progress = badge.second)
                            val readerCount = counts[book.id] ?: 0
                            if (readerCount > 0) {
                                Text(
                                    copy.text(
                                        "clubReadingNowCount",
                                        language,
                                        variant = if (readerCount == 1) 1 else 2,
                                        parameters = mapOf("count" to readerCount.toString()),
                                    ),
                                    style = BookclubThemeValues.type.labelSmall,
                                    color = BookclubThemeValues.colors.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (leaderId == book.id) Text("🔥", modifier = Modifier.padding(BookclubSpace.s1))
                }
                if (capabilities.canStartReading && active == null && book.state == "available") {
                    BookclubButton(
                        copy.text(if (latest == null) "clubStartReading" else "clubReadAgain", language),
                        onClick = { actions.showSheet(ProductSheet.ClubReadingSetup(snapshot.club.id, book.id)) },
                        variant = BookclubButtonVariant.Ghost,
                    )
                }
            }
        }
}

@Composable
private fun ClubLeaderboard(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    val open = snapshot.readings.filter(ClubReading::isOpen)
    val activeBookIds = open.mapTo(linkedSetOf(), ClubReading::clubBookId)
    val scopes = snapshot.books.filter { it.id in activeBookIds }
    var scope by remember(snapshot.club.id, activeBookIds) { mutableStateOf<String?>(null) }
    if (scope != null && scope !in activeBookIds) scope = null
    if (scopes.size > 1) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            BookclubChip(copy.text("clubLeaderboardAll", language), scope == null, onClick = { scope = null })
            scopes.forEach { book ->
                BookclubChip(book.book.title, scope == book.id, onClick = { scope = book.id })
            }
        }
    }
    val pages = open.filter { scope == null || it.clubBookId == scope }
        .groupBy(ClubReading::clubMembershipId)
        .mapValues { (_, values) -> values.sumOf { it.trackedPages ?: 0 } }
        .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
    if (pages.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.EmojiEvents, copy.text("clubCompetitionEmpty", language))
        return
    }
    BookclubCard {
        if (scopes.size == 1) Text(scopes.first().book.title, style = BookclubThemeValues.type.headlineSmall)
        pages.forEachIndexed { index, row ->
            val membership = snapshot.memberships.firstOrNull { it.id == row.key }
            val name = membership?.user?.name ?: copy.text("clubMemberFallback", language)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                Box(contentAlignment = Alignment.BottomStart) {
                    BookclubAvatar(name, null, membership?.user?.image, size = 44.dp)
                    Surface(shape = CircleShape, color = BookclubThemeValues.colors.surfaceContainerHigh) {
                        Text("${index + 1}", modifier = Modifier.padding(horizontal = 5.dp), style = BookclubThemeValues.type.labelSmall)
                    }
                }
                Text(
                    name,
                    modifier = Modifier.weight(1f),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = if (index == 0) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
                )
                Text(
                    copy.text("clubPages", language, parameters = mapOf("pages" to row.value.toString())),
                    style = BookclubThemeValues.type.labelBold,
                    color = if (index == 0) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
                )
            }
            if (index != pages.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        }
    }
}

@Composable
private fun ClubMembersSection(
    snapshot: ClubSnapshot,
    capabilities: ClubCapabilities,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    if (snapshot.memberships.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.Groups, copy.text("clubNoMembers", language))
        return
    }
    BookclubCard {
        snapshot.memberships.forEachIndexed { index, membership ->
            val name = membership.user?.name ?: copy.text("clubMemberFallback", language)
            Row(
                modifier = Modifier.fillMaxWidth().then(
                    if (capabilities.canManageMembers && !membership.availableActions.isNullOrEmpty()) {
                        Modifier.clickable(role = Role.Button) {
                            actions.showSheet(ProductSheet.ClubMemberActions(snapshot.club.id, membership.id))
                        }
                    } else Modifier
                ).padding(vertical = BookclubSpace.s1),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
            ) {
                BookclubAvatar(name, null, membership.user?.image, size = 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(name, style = BookclubThemeValues.type.bodyMedium)
                    Text(
                        membershipRole(copy, language, membership.role),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                if (membership.state == "blocked") BookclubBadge(copy.text("clubMemberBlocked", language))
                if (capabilities.canManageMembers && !membership.availableActions.isNullOrEmpty()) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            if (index != snapshot.memberships.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        }
    }
}

@Composable
private fun ClubReadingsSection(snapshot: ClubSnapshot, copy: ProductCopy, language: ProductLanguage) {
    if (snapshot.readings.isEmpty()) {
        ClubEmptyRow(Icons.Outlined.AutoStories, copy.text("clubNoReadings", language))
        return
    }
    BookclubCard {
        snapshot.readings.forEachIndexed { index, reading ->
            val book = snapshot.books.firstOrNull { it.id == reading.clubBookId }
            val member = snapshot.memberships.firstOrNull { it.id == reading.clubMembershipId }
            Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                BookclubCover(book?.book?.title.orEmpty(), book?.book?.normalizedCoverUrl, width = 46.dp)
                Column(Modifier.weight(1f)) {
                    Text(book?.book?.title.orEmpty(), style = BookclubThemeValues.type.bodyMedium)
                    Text(
                        member?.user?.name ?: copy.text("clubMemberFallback", language),
                        style = BookclubThemeValues.type.labelSmall,
                        color = BookclubThemeValues.colors.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    BookclubBadge(clubReadingOutcome(copy, language, reading), progress = reading.isOpen)
                    Text(
                        copy.text("clubPages", language, parameters = mapOf("pages" to (reading.trackedPages ?: 0).toString())),
                        style = BookclubThemeValues.type.labelSmall,
                    )
                }
            }
            if (index != snapshot.readings.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        }
    }
}

@Composable
private fun ClubEmptyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    BookclubCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            Icon(icon, contentDescription = null, tint = BookclubThemeValues.colors.primary)
            Text(text, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
    }
}

internal data class ClubCapabilities(
    val canInvite: Boolean,
    val canManageInvitations: Boolean,
    val canAddBook: Boolean,
    val canStartReading: Boolean,
    val canSettings: Boolean,
    val canManageMembers: Boolean,
    val canDelete: Boolean,
    val canClose: Boolean,
    val canReopen: Boolean,
    val canLeave: Boolean,
    val canTransfer: Boolean,
) {
    val hasMenu: Boolean
        get() = canInvite || canManageInvitations || canAddBook || canSettings || canDelete ||
            canClose || canReopen || canLeave || canTransfer
}

internal fun clubCapabilities(snapshot: ClubSnapshot): ClubCapabilities {
    val club = snapshot.club
    val viewer = club.viewerMembership
    val roster = viewer?.let { projection -> snapshot.memberships.filter { it.id == projection.id } }
    val coherent = roster?.singleOrNull()?.takeIf {
        it.role == viewer.role && it.state == viewer.state && viewer.role in setOf("owner", "admin", "member")
    }
    val active = coherent?.state == "active"
    val manager = active && coherent?.role in setOf("owner", "admin")
    val open = club.state == "open"
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") {
        snapshot.memberships.filter {
            it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
        }
    } else emptyList()
    return ClubCapabilities(
        canInvite = active && manager && open,
        canManageInvitations = active && manager && open,
        canAddBook = manager && open,
        canStartReading = active && open,
        canSettings = active && open && "edit_club" in club.availableActions,
        canManageMembers = manager && open,
        canDelete = active && open && "delete_club" in club.availableActions,
        canClose = active && "close_club" in club.availableActions,
        canReopen = active && "reopen_club" in club.availableActions,
        canLeave = club.state != "unknown" && viewer?.state in setOf("active", "blocked") &&
            viewer?.availableActions?.contains("leave_club") == true,
        canTransfer = active && candidates.isNotEmpty(),
    )
}

private fun latestOpenReadings(readings: List<ClubReading>): Map<String, ClubReading> = readings
    .filter(ClubReading::isOpen)
    .groupBy(ClubReading::clubMembershipId)
    .mapValues { (_, rows) -> rows.maxByOrNull { it.startedAt.orEmpty() }!! }

private fun latestViewerReading(snapshot: ClubSnapshot?): ClubReading? {
    snapshot ?: return null
    val viewerId = snapshot.club.viewerMembership?.id ?: return null
    return latestOpenReadings(snapshot.readings)[viewerId]
}

private fun membershipRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubMemberRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; else -> 3 },
)

private fun clubReadingOutcome(copy: ProductCopy, language: ProductLanguage, reading: ClubReading): String = copy.text(
    when (reading.outcome) {
        null -> "clubReading"
        "read", "completed" -> "clubReadingRead"
        "abandoned" -> "clubReadingAbandoned"
        "withdrawn" -> "clubReadingWithdrawn"
        else -> "clubReadingUnavailable"
    },
    language,
)

@Composable
fun ClubVaultScreen(
    clubId: String,
    clubBookId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    val book = snapshot?.books?.firstOrNull { it.id == clubBookId }
    val key = "$clubId:$clubBookId"
    val shared = state.product.clubs.sharedEntries[key]
    LaunchedEffect(clubId, clubBookId) {
        actions.loadClub(clubId, false)
        actions.loadSharedClubBook(clubId, clubBookId)
    }
    if (book == null) {
        BookclubPage {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            if (clubId in state.product.clubs.loadingClubIds || snapshot == null) {
                BookclubSkeletonRows(copy.text("clubVaultLoading", language), rows = 3)
            } else {
                BookclubEmptyState(
                    copy.text("clubLoadFailedTitle", language),
                    copy.text("clubLoadFailed", language),
                    Icons.Outlined.AutoStories,
                    action = copy.text("clubRetry", language),
                    onAction = { actions.loadClub(clubId, true) },
                )
            }
        }
        return
    }
    val local = state.product.library.entries.firstOrNull {
        it.book.id == book.book.id ||
            (!it.book.externalId.isNullOrBlank() && it.book.externalId == book.book.externalId)
    }
    val viewerReading = snapshot.readings.filter {
        it.clubMembershipId == snapshot.club.viewerMembership?.id && it.clubBookId == clubBookId && it.isOpen
    }.maxByOrNull { it.startedAt.orEmpty() }
    val canManage = clubCapabilities(snapshot).canAddBook
    var menuOpen by remember(clubId, clubBookId) { mutableStateOf(false) }

    BookclubPage(
        isRefreshing = (clubId in state.product.clubs.loadingClubIds ||
            key in state.product.clubs.sharedLoadingKeys) && shared != null,
        onRefresh = {
            actions.loadClub(clubId, true)
            actions.loadSharedClubBook(clubId, clubBookId)
        },
    ) {
        BookclubBackHeader(
            copy.text("backAction", language),
            actions.closeDetail,
            trailing = if (canManage && book.state in setOf("available", "archived")) {
                {
                    Box {
                        IconButton(onClick = { menuOpen = true }, enabled = !state.product.clubs.isMutating) {
                            Icon(Icons.Outlined.MoreHoriz, contentDescription = copy.text("clubMoreActions", language))
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            if (book.state == "available") {
                                DropdownMenuItem(
                                    text = { Text(copy.text("clubBookArchiveAction", language)) },
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "archive"))
                                    },
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text(copy.text("clubBookUnarchiveAction", language)) },
                                    onClick = {
                                        menuOpen = false
                                        actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "unarchive"))
                                    },
                                )
                            }
                            DropdownMenuItem(
                                text = { Text(copy.text("clubBookDeleteAction", language), color = BookclubThemeValues.colors.error) },
                                leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    actions.showSheet(ProductSheet.ClubBookManagement(clubId, clubBookId, "delete"))
                                },
                            )
                        }
                    }
                }
            } else null,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd), verticalAlignment = Alignment.Top) {
            BookclubCover(book.book.title, book.book.normalizedCoverUrl, width = 112.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                Text(book.book.title, style = BookclubThemeValues.type.headlineMedium)
                Text(
                    book.book.authorLine,
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
                if (book.state == "archived") BookclubBadge(copy.text("clubArchivedBook", language))
                else if (book.state != "available") BookclubBadge(copy.text("clubBookStateUnavailable", language))
            }
        }

        local?.let { entry ->
            BookclubCard(onClick = { actions.showSheet(ProductSheet.Page(entry.id)) }) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
                    BookclubProgressDial(
                        entry.fraction,
                        if (entry.currentRecord == null) "0%" else "${(entry.fraction * 100).roundToInt()}%",
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            copy.text(if (entry.currentRecord == null) "bookStartPrompt" else "bookUpdatePrompt", language),
                            style = BookclubThemeValues.type.headlineSmall,
                        )
                        if (entry.currentRecord != null) {
                            Text(
                                copy.text(
                                    "homePageOf",
                                    language,
                                    parameters = mapOf("page" to entry.currentPage.toString(), "total" to entry.pageCount.toString()),
                                ),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = BookclubThemeValues.colors.onSurfaceVariant,
                            )
                        }
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null)
                }
            }
        }
        if (viewerReading != null) {
            BookclubButton(
                copy.text("clubRemoveReadingAction", language),
                onClick = { actions.showSheet(ProductSheet.ClubReadingWithdrawal(clubId, viewerReading.id)) },
                variant = BookclubButtonVariant.Ghost,
                enabled = !state.product.clubs.isMutating,
            )
        }
        state.product.library.operationErrors[local?.id]?.let { BookclubNotice(it, true) }

        BookclubSectionTitle(copy.text("clubVaultVerdictTitle", language))
        val ratings = shared.orEmpty().mapNotNull(SharedClubBookEntry::rating) + listOfNotNull(local?.userBook?.rating)
        ClubVerdict(ratings, copy, language)

        BookclubSectionTitle(copy.text("clubVaultTitle", language))
        when {
            key in state.product.clubs.sharedLoadingKeys && shared == null ->
                BookclubSkeletonRows(copy.text("clubVaultLoading", language), rows = 2)
            state.product.clubs.sharedErrors[key] != null && shared == null ->
                BookclubNotice(state.product.clubs.sharedErrors.getValue(key), true)
            else -> {
                local?.let { ViewerVaultCard(it, copy, language, actions) }
                if (shared.isNullOrEmpty()) {
                    BookclubEmptyState(
                        copy.text("clubVaultEmptyTitle", language),
                        copy.text("clubVaultEmptyBody", language),
                        Icons.Outlined.AutoStories,
                    )
                } else {
                    shared.forEach { SharedVaultCard(it, copy, language) }
                }
            }
        }
    }
}

@Composable
private fun ClubVerdict(ratings: List<Double>, copy: ProductCopy, language: ProductLanguage) {
    val average = if (ratings.isEmpty()) 0.0 else ratings.average()
    val spread = if (ratings.isEmpty()) 0.0 else ratings.max() - ratings.min()
    val variant = when {
        ratings.isEmpty() -> 1
        ratings.size == 1 -> 2
        spread == 0.0 -> 3
        spread >= 2.5 -> 4
        average >= 4.5 -> 5
        average >= 3.5 -> 6
        average >= 2.5 -> 7
        else -> 8
    }
    BookclubCard {
        if (ratings.isEmpty()) {
            Text(
                copy.text("clubVaultUnrated", language),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(formatClubRating(average), style = BookclubThemeValues.type.displayLarge, color = BookclubThemeValues.grades.goldDeep)
                Column {
                    Text(copy.text("clubVaultOutOfFive", language), style = BookclubThemeValues.type.labelSmall)
                    Text(
                        copy.text(
                            "clubVaultVerdicts",
                            language,
                            variant = if (ratings.size == 1) 1 else 2,
                            parameters = mapOf("count" to ratings.size.toString()),
                        ),
                        style = BookclubThemeValues.type.labelBold,
                    )
                }
            }
        }
        Text(copy.text("clubVaultMood", language, variant = variant), style = BookclubThemeValues.type.headlineSmall)
        if (ratings.size >= 2) {
            val histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }
            val tallest = histogram.maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.Bottom) {
                histogram.forEachIndexed { index, count ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(48.dp).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                            Box(
                                Modifier.fillMaxWidth().height(if (count == 0) 2.dp else (48f * count / tallest).dp)
                                    .background(BookclubThemeValues.grades.goldDeep, RoundedCornerShape(BookclubRadius.small))
                            )
                        }
                        Text("${index + 1}", style = BookclubThemeValues.type.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ViewerVaultCard(
    entry: LibraryEntry,
    copy: ProductCopy,
    language: ProductLanguage,
    actions: BookclubActions,
) {
    BookclubCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BookclubBadge(copy.text("clubVaultYou", language), progress = true)
            Spacer(Modifier.weight(1f))
            entry.userBook.rating?.let { RatingMark(it) }
        }
        if (entry.userBook.rating == null && entry.userBook.notes.isEmpty()) {
            Text(
                copy.text("clubVaultYouEmpty", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            entry.userBook.notes.forEach { VaultNote(it, null) }
        }
        BookclubButton(
            copy.text("clubVaultYourNotes", language),
            onClick = { actions.openDetail(AppRoute.PersonalBook(entry.id)) },
            variant = BookclubButtonVariant.Ghost,
        )
    }
}

@Composable
private fun SharedVaultCard(entry: SharedClubBookEntry, copy: ProductCopy, language: ProductLanguage) {
    val name = entry.user.name ?: copy.text("clubMemberFallback", language)
    val accent = BookclubThemeValues.accents.forKey(name)
    BookclubCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            BookclubAvatar(name, null, entry.user.image, size = 44.dp)
            Column(Modifier.weight(1f)) {
                Text(name, style = BookclubThemeValues.type.bodyMedium)
                Text(
                    copy.text("clubPages", language, parameters = mapOf("pages" to entry.trackedPages.toString())),
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            when {
                entry.rating != null -> RatingMark(entry.rating)
                entry.notes.isEmpty() -> BookclubBadge(copy.text("clubVaultStillReading", language), progress = true)
                else -> BookclubBadge(copy.text("clubVaultNotesOnly", language))
            }
        }
        entry.notes.forEach { VaultNote(it, accent.fill to accent.ink) }
    }
}

@Composable
private fun VaultNote(text: String, colors: Pair<Color, Color>?) {
    Text(
        text,
        modifier = Modifier.fillMaxWidth().background(
            colors?.first ?: BookclubThemeValues.colors.surfaceContainerHigh,
            RoundedCornerShape(BookclubRadius.small),
        ).padding(BookclubSpace.stackSm),
        style = BookclubThemeValues.type.bodyLarge,
        color = colors?.second ?: BookclubThemeValues.colors.onSurface,
    )
}

@Composable
private fun RatingMark(rating: Double) {
    Text(
        "★ ${formatClubRating(rating)}",
        style = BookclubThemeValues.type.labelBold,
        color = BookclubThemeValues.grades.goldDeep,
    )
}

@Composable
fun ClubInvitationsScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val rows = state.product.clubs.invitationRows[clubId]
    val snapshot = state.product.clubs.snapshots[clubId]
    val canRevoke = snapshot?.let(::clubCapabilities)?.canManageInvitations == true
    LaunchedEffect(clubId) {
        actions.loadClub(clubId, false)
        actions.loadInvitations(clubId)
    }
    BookclubPage(
        isRefreshing = clubId in state.product.clubs.invitationLoadingClubIds && rows != null,
        onRefresh = { actions.loadInvitations(clubId) },
    ) {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubInvitationsTitle", language), style = BookclubThemeValues.type.headlineLarge)
        state.product.clubs.invitationNotices[clubId]?.let { BookclubNotice(it, true) }
        val isLoading = clubId in state.product.clubs.invitationLoadingClubIds
        val loadNotice = state.product.clubs.invitationNotices[clubId]
        when {
            rows == null && isLoading -> BookclubSkeletonRows(copy.text("clubInvitationsLoading", language), rows = 3)
            rows == null && loadNotice != null -> BookclubEmptyState(
                copy.text("clubInvitationsInitialFailed", language),
                copy.text("clubInvitationsInitialFailureBody", language),
                Icons.Outlined.Email,
                action = copy.text("clubRetry", language),
                onAction = { actions.loadInvitations(clubId) },
            )
            rows == null -> BookclubSkeletonRows(copy.text("clubInvitationsLoading", language), rows = 3)
            rows.isEmpty() -> BookclubEmptyState(
                copy.text("clubInvitationsEmptyTitle", language),
                copy.text("clubInvitationsEmptyBody", language),
                Icons.Outlined.Email,
            )
            else -> BookclubCard {
                rows.forEachIndexed { index, invitation ->
                    ClubInvitationRow(invitation, canRevoke, copy, language) {
                        actions.showSheet(ProductSheet.InvitationRevoke(clubId, invitation.id))
                    }
                    if (index != rows.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun ClubInvitationRow(
    invitation: ClubInvitation,
    canRevoke: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onRevoke: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = BookclubSpace.stackSm),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        BookclubBadge(invitationStatusLabel(invitation.status, copy, language), progress = invitation.status == "open")
        Text(
            copy.text(
                "clubInvitationCreated",
                language,
                parameters = mapOf("date" to localizedDate(invitation.createdAt, language, copy)),
            ),
            style = BookclubThemeValues.type.bodyMedium,
        )
        if (invitation.status in setOf("open", "expired")) {
            Text(
                copy.text(
                    "clubInvitationExpires",
                    language,
                    parameters = mapOf("date" to localizedDate(invitation.expiresAt, language, copy)),
                ),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        invitationStatusExplanation(invitation.status)?.let { key ->
            Text(copy.text(key, language), style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (canRevoke && invitation.isOpen) {
            TextButton(onClick = onRevoke) { Text(copy.text("clubInvitationRevokeAction", language)) }
        }
    }
}

@Composable
fun OwnershipTransferScreen(
    clubId: String,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId]
    LaunchedEffect(clubId) { actions.loadClub(clubId, false) }
    if (snapshot == null) {
        BookclubPage {
            BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
            BookclubSkeletonRows(copy.text("clubLoading", language))
        }
        return
    }
    val viewer = snapshot.club.viewerMembership
    val candidates = if (viewer?.role == "owner" && viewer.state == "active") snapshot.memberships.filter {
        it.id != viewer.id && it.availableActions?.contains("transfer_ownership") == true
    } else emptyList()
    val selected = state.product.clubs.selectedTransferCandidate
    val preview = state.product.clubs.transferPreviews[clubId]
    BookclubPage {
        BookclubBackHeader(copy.text("backAction", language), actions.closeDetail)
        Text(copy.text("clubTransferOwnershipTitle", language), style = BookclubThemeValues.type.headlineLarge)
        Text(
            copy.text("clubTransferOwnershipSubtitle", language),
            style = BookclubThemeValues.type.bodyLarge,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        BookclubSectionTitle(copy.text("clubTransferCandidatesTitle", language))
        if (candidates.isEmpty()) {
            BookclubNotice(copy.text("clubTransferNoCandidates", language), false)
        } else {
            BookclubCard {
                candidates.forEachIndexed { index, membership ->
                    OwnershipCandidateRow(
                        membership,
                        membership.id == selected,
                        selected == membership.id && preview == null && !state.product.clubs.mutationFailed,
                        copy,
                        language,
                    ) { actions.previewOwnershipTransfer(clubId, membership.id) }
                    if (index != candidates.lastIndex) HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
                }
            }
        }
        when {
            state.product.clubs.mutationMessage != null && state.product.clubs.mutationFailed ->
                BookclubNotice(state.product.clubs.mutationMessage, true)
            selected == null -> BookclubNotice(copy.text("clubTransferSelectHint", language), false)
            preview == null -> BookclubNotice(copy.text("clubTransferPreviewing", language), false)
            !preview.eligible -> {
                BookclubNotice(
                    copy.text(
                        when (preview.rejectionReason) {
                            "MEMBERSHIP_NOT_FOUND" -> "clubTransferMembershipNotFound"
                            "MEMBERSHIP_NOT_ACTIVE" -> "clubTransferMembershipNotActive"
                            "MEMBERSHIP_ROLE_CONFLICT" -> "clubTransferMembershipRoleConflict"
                            "USER_CLUB_LIMIT_REACHED" -> "clubTransferRejection"
                            else -> "clubTransferUnknownReason"
                        },
                        language,
                    ),
                    true,
                )
                preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
            }
            else -> {
                BookclubNotice(copy.text("clubTransferEligible", language), false)
                preview.policy?.let { OwnershipPolicyLine(it, copy, language) }
                BookclubButton(
                    copy.text("clubTransferConfirm", language),
                    onClick = { actions.showSheet(ProductSheet.TransferConfirmation(clubId, selected)) },
                )
            }
        }
    }
}

@Composable
private fun OwnershipCandidateRow(
    membership: ClubMembership,
    selected: Boolean,
    previewing: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: () -> Unit,
) {
    val name = membership.user?.name ?: copy.text("clubMemberFallback", language)
    Row(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onSelect)
            .padding(vertical = BookclubSpace.stackSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
    ) {
        BookclubAvatar(name, null, membership.user?.image, size = 44.dp)
        Column(Modifier.weight(1f)) {
            Text(name, style = BookclubThemeValues.type.bodyLarge)
            Text(
                "${transferRole(copy, language, membership.role)} · ${transferState(copy, language, membership.state)}",
                style = BookclubThemeValues.type.labelSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        if (previewing) CircularProgressIndicator(Modifier.size(22.dp), color = BookclubThemeValues.colors.primary)
        else Icon(
            if (selected) Icons.Outlined.Check else Icons.Outlined.Groups,
            contentDescription = null,
            tint = if (selected) BookclubThemeValues.colors.primary else BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun OwnershipPolicyLine(
    policy: com.bookclub.app.core.product.OwnershipTransferPolicy,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    Text(
        copy.text(
            "clubTransferPolicy",
            language,
            parameters = mapOf(
                "current" to policy.openOwnedClubs.toString(),
                "after" to policy.openOwnedClubsAfterTransfer.toString(),
                "max" to policy.maxOpenOwnedClubs.toString(),
            ),
        ),
        style = BookclubThemeValues.type.bodyMedium,
        color = BookclubThemeValues.colors.onSurfaceVariant,
    )
}

private fun invitationStatusLabel(status: String, copy: ProductCopy, language: ProductLanguage): String = copy.text(
    when (status) {
        "open" -> "clubInvitationStatusOpen"
        "accepted" -> "clubInvitationStatusAccepted"
        "revoked" -> "clubInvitationStatusRevoked"
        "capacity_rejected" -> "clubInvitationStatusCapacityRejected"
        "creator_blocked" -> "clubInvitationStatusCreatorBlocked"
        "expired" -> "clubInvitationStatusExpired"
        else -> "clubInvitationStatusUnavailable"
    },
    language,
)

private fun invitationStatusExplanation(status: String): String? = when (status) {
    "accepted" -> "clubInvitationStatusAcceptedExplanation"
    "revoked" -> "clubInvitationStatusRevokedExplanation"
    "capacity_rejected" -> "clubInvitationStatusCapacityRejectedExplanation"
    "creator_blocked" -> "clubInvitationStatusCreatorBlockedExplanation"
    "expired" -> "clubInvitationStatusExpiredExplanation"
    else -> null
}

private fun localizedDate(value: String, language: ProductLanguage, copy: ProductCopy): String {
    val instant = runCatching { Instant.parse(value) }.getOrNull()
        ?: return copy.text("clubInvitationDateUnavailable", language)
    val locale = if (language == ProductLanguage.PortugueseBR) Locale.forLanguageTag("pt-BR") else Locale.US
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)
        .format(instant.atZone(ZoneId.systemDefault()))
}

private fun transferRole(copy: ProductCopy, language: ProductLanguage, role: String): String = copy.text(
    "clubTransferRole",
    language,
    variant = when (role) { "owner" -> 1; "admin" -> 2; "member" -> 3; else -> 4 },
)

private fun transferState(copy: ProductCopy, language: ProductLanguage, state: String): String = copy.text(
    "clubTransferState",
    language,
    variant = when (state) { "active" -> 1; "blocked" -> 2; else -> 3 },
)

private fun memberCount(copy: ProductCopy, language: ProductLanguage, count: Int): String = copy.text(
    "clubMemberCount",
    language,
    variant = if (count == 1) 1 else 2,
    parameters = mapOf("count" to count.toString()),
)

private fun formatClubRating(value: Double): String = if (value % 1.0 == 0.0) {
    value.toInt().toString()
} else String.format("%.1f", value)

private const val CREATE_IMAGE_KEY = "__create__"
