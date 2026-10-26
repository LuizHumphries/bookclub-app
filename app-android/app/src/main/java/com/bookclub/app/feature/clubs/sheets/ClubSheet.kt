package com.bookclub.app.feature.clubs.sheets

import androidx.compose.runtime.Composable
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.app.ProductSheet
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.bookclubCopy
import com.bookclub.app.core.entitlements.models.AccountCapacityLimits
import com.bookclub.app.feature.clubs.books.ClubBookManagementSheet
import com.bookclub.app.feature.clubs.books.ClubBookPickerView
import com.bookclub.app.feature.clubs.books.ClubBooksDrawer
import com.bookclub.app.feature.clubs.books.PastReadReviewSheet
import com.bookclub.app.feature.clubs.create.EnterClubContent
import com.bookclub.app.feature.clubs.invitations.ClubInviteSheet
import com.bookclub.app.feature.clubs.lifecycle.ClubLeaveSheet
import com.bookclub.app.feature.clubs.lifecycle.ClubCloseSheet
import com.bookclub.app.feature.clubs.ownership.ClubOwnershipTransferConfirmationSheet
import com.bookclub.app.feature.clubs.members.ClubMemberActionsSheet
import com.bookclub.app.feature.clubs.members.SafetyReportSheet
import com.bookclub.app.feature.clubs.create.ClubRulesInfoSheet
import com.bookclub.app.feature.clubs.settings.ClubSettingsSheet
import com.bookclub.app.feature.clubs.settings.ClubReadingSetupSheet
import com.bookclub.app.feature.clubs.lifecycle.ClubReadingWithdrawalSheet
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.feature.clubs.list.components.ClubCreationLimitSheet
import com.bookclub.app.feature.clubs.sheets.CancelSheet
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn

@Composable
fun ClubSheet(
    sheet: ProductSheet,
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
    accountLimits: AccountCapacityLimits?,
) {
    when (sheet) {
        ProductSheet.ClubLimit -> ClubCreationLimitSheet(
            copy.bookclubCopy(state.language),
            accountLimits,
            actions.dismissSheet,
        )
        ProductSheet.EnterClub -> ClubSheetColumn {
            EnterClubContent(state.product.clubs.invitationIsInbound, state, copy, actions)
            CancelSheet(
                state.language,
                copy,
                actions,
                enabled = !state.product.clubs.isAcceptingInvitation,
            )
        }
        ProductSheet.ClubRulesInfo -> ClubRulesInfoSheet(state.language, copy, actions)
        is ProductSheet.ClubBooks -> ClubBooksDrawer(sheet.clubId, state, copy, actions)
        is ProductSheet.PastReadReviews -> PastReadReviewSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubReadingSetup -> ClubReadingSetupSheet(sheet, state, copy, actions)
        is ProductSheet.ClubSettings -> ClubSettingsSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookPicker -> ClubBookPickerView(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubInvite -> ClubInviteSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubMemberActions -> ClubMemberActionsSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLifecycle -> ClubCloseSheet(sheet, state, copy, actions)
        is ProductSheet.ClubLeave -> ClubLeaveSheet(sheet.clubId, state, copy, actions)
        is ProductSheet.ClubBookManagement -> ClubBookManagementSheet(sheet, state, copy, actions)
        is ProductSheet.ClubReadingWithdrawal -> ClubReadingWithdrawalSheet(sheet, state, copy, actions)
        is ProductSheet.TransferConfirmation -> ClubOwnershipTransferConfirmationSheet(sheet, state, copy, actions)
        is ProductSheet.SafetyReport -> SafetyReportSheet(sheet, state, copy, actions)
        else -> Unit
    }
}

/**
 * The Clubs-tab Free-tier explanation. The illustration is decorative and all copy/tag
 * content stays native for localization, font scaling, and TalkBack.
 */

/**
 * The Add to Club explanation shown when the available-book limit is reached.
 * The artwork is decorative; the localized tag and copy stay native for font scaling
 * and TalkBack.
 */
