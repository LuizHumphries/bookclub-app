package com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.bookclub.app.core.copy.*
import com.bookclub.app.feature.clubs.lifecycle.ownershiptransfer.models.*
import com.bookclub.app.feature.clubs.services.contract.OwnershipTransferPolicy
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.ui.semantics.*

@Composable
internal fun ClubOwnershipTransferConfirmationSheet(clubName: String, candidate: OwnershipTransferCandidate,
    policy: OwnershipTransferPolicy, copy: BookclubCopy, isWorking: Boolean, confirm: () -> Unit, cancel: () -> Unit) {
    val candidateName = candidate.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback")
    val parameters = mapOf("clubName" to clubName, "candidateName" to candidateName)
    BackHandler(enabled = isWorking) {}
    BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
        Text(copy.text("clubTransferConfirmationTitle", parameters = parameters), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                (1..4).forEach { variant -> Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(BookclubIconSize.medium))
                    Text(copy.text("clubTransferConfirmationConsequences", variant, parameters), style = BookclubThemeValues.type.bodyMedium)
                } }
                OwnershipPolicyLine(policy, copy)
            }
        }
        BookclubButton(copy.text("clubTransferConfirm"), confirm, variant = BookclubButtonVariant.Danger,
            size = BookclubButtonSize.Large, enabled = !isWorking, isLoading = isWorking,
            modifier = Modifier.semantics { contentDescription = copy.text(if (isWorking) "clubTransferCommitProgress" else "clubTransferConfirm") })
        BookclubButton(copy.text("clubTransferCancel"), cancel, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isWorking)
    }
}
