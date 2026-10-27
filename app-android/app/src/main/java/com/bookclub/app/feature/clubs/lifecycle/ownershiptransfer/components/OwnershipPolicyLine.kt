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

@Composable
internal fun OwnershipPolicyLine(policy: OwnershipTransferPolicy, copy: BookclubCopy) {
    Text(copy.text("clubTransferPolicy", parameters = mapOf("current" to policy.openOwnedClubs.toString(),
        "after" to policy.openOwnedClubsAfterTransfer.toString(), "max" to policy.maxOpenOwnedClubs.toString())),
        style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
}
