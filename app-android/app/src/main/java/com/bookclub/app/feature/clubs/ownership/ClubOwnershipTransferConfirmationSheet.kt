package com.bookclub.app.feature.clubs.ownership

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubOwnershipTransferConfirmationSheet(
    sheet: ProductSheet.TransferConfirmation,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[sheet.clubId] ?: return
    val candidate = snapshot.memberships.firstOrNull { it.id == sheet.candidateMembershipId } ?: return
    val name = candidate.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    val preview = state.product.clubs.transferPreviews[sheet.clubId]
    ClubSheetColumn {
        Text(
            copy.text(
                "clubTransferConfirmationTitle",
                language,
                parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
            ),
            style = BookclubThemeValues.type.headlineLarge,
        )
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            (1..4).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubTransferConfirmationConsequences",
                            language,
                            variant = variant,
                            parameters = mapOf("candidateName" to name, "clubName" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
            preview?.policy?.let { policy ->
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
                    style = BookclubThemeValues.type.labelSmall,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubTransferConfirm", language),
            onClick = { actions.transferOwnership(sheet.clubId, sheet.candidateMembershipId) },
            variant = BookclubButtonVariant.Danger,
            enabled = preview?.eligible == true,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}
