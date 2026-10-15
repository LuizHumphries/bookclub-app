package com.bookclub.app.feature.clubs.lifecycle

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubMutationNotice
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.feature.clubs.detail.models.clubCapabilities
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ClubLeaveSheet(clubId: String, state: BookclubUiState, copy: ProductCopy, actions: BookclubActions) {
    val language = state.language
    val snapshot = state.product.clubs.snapshots[clubId] ?: return
    val canLeave = clubCapabilities(snapshot).canLeave && snapshot.club.viewerMembership?.role != "owner"
    ClubSheetColumn {
        Text(
            copy.text("clubLeaveTitle", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.headlineMedium,
        )
        Text(
            copy.text("clubLeaveBody", language, parameters = mapOf("name" to snapshot.club.displayName(copy, language))),
            style = BookclubThemeValues.type.bodyMedium,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.gutter)) {
            (1..5).forEach { variant ->
                Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = BookclubThemeValues.colors.primary)
                    Text(
                        copy.text(
                            "clubLeaveFacts",
                            language,
                            variant = variant,
                            parameters = mapOf("name" to snapshot.club.displayName(copy, language)),
                        ),
                        modifier = Modifier.weight(1f),
                        style = BookclubThemeValues.type.bodyMedium,
                    )
                }
            }
        }
        ClubMutationNotice(state, copy)
        BookclubButton(
            copy.text("clubLeaveAction", language),
            onClick = { actions.leaveClub(clubId) },
            variant = BookclubButtonVariant.Danger,
            enabled = canLeave,
            isLoading = state.product.clubs.isMutating,
        )
        CancelSheet(language, copy, actions, enabled = !state.product.clubs.isMutating)
    }
}
