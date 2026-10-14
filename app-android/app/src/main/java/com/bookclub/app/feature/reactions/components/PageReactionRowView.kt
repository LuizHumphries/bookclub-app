package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.reactions.PageReactionRow
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.feature.reactions.components.ReactionActionButton
import com.bookclub.app.feature.reactions.models.PageReactionMediaSource
import com.bookclub.app.feature.reactions.models.pageReactionAudienceIcon
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.components.BookclubDropdownMenuItem
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun PageReactionRowView(
    row: PageReactionRow,
    scope: ReactionsScope,
    copy: ProductCopy,
    language: ProductLanguage,
    onDelete: () -> Unit,
    onAudience: () -> Unit,
    mediaSource: PageReactionMediaSource?,
    onHide: (() -> Unit)?,
    onReport: () -> Unit,
    canMutateViewer: Boolean,
    viewerIdentityKnown: Boolean,
    viewerName: String?,
    viewerImage: String?,
) {
    val authorName = when {
        scope == ReactionsScope.Yours -> copy.text("reactionsYou", language)
        row.profileRestricted || row.authorName.isNullOrBlank() -> copy.text("clubMemberRestrictedFallback", language)
        row.isViewer -> copy.text("reactionsYou", language)
        else -> row.authorName
    }
    val isOwned = scope == ReactionsScope.Yours || row.isViewer
    val memberIdentityName = when {
        scope == ReactionsScope.Yours -> viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer && !row.profileRestricted -> row.authorName ?: viewerName ?: authorName
        scope == ReactionsScope.Club && row.isViewer -> authorName
        else -> authorName
    }
    val accent = BookclubThemeValues.accents.forKey(memberIdentityName)
    val canManage = canMutateViewer && isOwned && row.content != null && !row.contentRestricted &&
        (scope != ReactionsScope.Club || !row.profileRestricted)
    var menuOpen by remember(row.reactionId, scope) { mutableStateOf(false) }
    val pageLabel = if (row.bookPageEnd == null) {
        copy.text("reactionsPage", language, parameters = mapOf("page" to row.bookPage.toString()))
    } else {
        copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to row.bookPage.toString(), "end" to row.bookPageEnd.toString()),
        )
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (scope == ReactionsScope.Club) {
                BookclubReactionsPageMetric.clubRowMinHeight
            } else {
                BookclubReactionsPageMetric.yoursRowMinHeight
            })
            .padding(vertical = BookclubSpace.s1)
            .then(if (canManage) Modifier.clickable { menuOpen = true } else Modifier)
            .semantics(mergeDescendants = true) {
                contentDescription = listOf(authorName, pageLabel).joinToString(", ")
                stateDescription = when {
                    row.contentRestricted -> copy.text("reactionsContentRestricted", language)
                    row.content == null -> copy.text("reactionsContentRestricted", language)
                    else -> pageLabel
                }
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(accent.messageFill, RoundedCornerShape(BookclubRadius.reactionMessage))
                .padding(BookclubReactionsPageMetric.messageCardInset),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            if (row.isViewer || scope == ReactionsScope.Yours) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
                ) {
                    Spacer(Modifier.weight(1f))
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = if (row.profileRestricted) null else if (row.isViewer || scope == ReactionsScope.Yours) viewerImage ?: row.authorImage else row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                }
            } else if (scope == ReactionsScope.Club) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BookclubAvatar(
                        name = memberIdentityName,
                        localPath = null,
                        remoteReference = row.authorImage,
                        size = BookclubSpace.avatarDefault,
                    )
                    Text(
                        authorName,
                        modifier = Modifier.weight(1f).padding(start = BookclubSpace.stackSm),
                        style = BookclubThemeValues.type.bodyMedium,
                        color = accent.ink,
                    )
                    if (viewerIdentityKnown && row.membershipId != null && !row.profileRestricted && !row.contentRestricted && row.content != null) {
                        ReactionActionButton(
                            icon = Icons.Outlined.Flag,
                            contentDescription = copy.text("reactionsReport", language),
                            onClick = onReport,
                            tint = accent.ink,
                            background = accent.messageFill,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubReactionsPageMetric.reactionGlyphBox),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            ) {
                if (isOwned) Spacer(Modifier.weight(1f))
                Column(
                    modifier = if (isOwned) Modifier.wrapContentWidth(Alignment.End) else Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    horizontalAlignment = if (isOwned) Alignment.End else Alignment.Start,
                ) {
                    PageReactionContentView(
                        content = row.content,
                        restricted = row.contentRestricted,
                        mediaSource = mediaSource,
                        copy = copy,
                        language = language,
                        owned = isOwned,
                    )
                }
            }
        }
        if (menuOpen) {
            DropdownMenu(
                expanded = true,
                onDismissRequest = { menuOpen = false },
            ) {
                if (scope == ReactionsScope.Yours) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsChangePrivacy", language),
                        icon = pageReactionAudienceIcon(row.visibility),
                        onClick = { menuOpen = false; onAudience() },
                    )
                }
                if (scope == ReactionsScope.Club && onHide != null) {
                    BookclubDropdownMenuItem(
                        label = copy.text("reactionsHide", language),
                        icon = Icons.Outlined.VisibilityOff,
                        onClick = { menuOpen = false; onHide() },
                    )
                }
                BookclubDropdownMenuItem(
                    label = copy.text("reactionsDeleteAction", language),
                    icon = Icons.Outlined.Delete,
                    destructive = true,
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}
