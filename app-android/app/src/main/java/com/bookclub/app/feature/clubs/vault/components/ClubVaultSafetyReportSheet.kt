package com.bookclub.app.feature.clubs.vault.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.models.*
import com.bookclub.app.feature.clubs.services.ClubService
import com.bookclub.app.feature.clubs.vault.models.*
import com.bookclub.app.ui.*
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*

import com.bookclub.app.feature.clubs.vault.SafetyReportSheet
import com.bookclub.app.feature.clubs.services.contract.SafetyReportTarget

@Composable
internal fun ClubVaultSafetyReportSheet(clubID: String, clubBookID: String, annotation: APIClubBookAnnotation?, service: ClubService) {
    if (annotation != null) SafetyReportSheet(SafetyReportTarget.SharedNote(clubID, clubBookID, annotation.membershipId, annotation.annotationId), service.contractService)
}
