package com.bookclub.app.app

import com.bookclub.app.app.ProductSheet

/**
 * Long forms and collections must expose their primary and dismissal actions immediately.
 * Compact decisions retain Material's native partial opening, matching iOS medium sheets.
 */
internal val ProductSheet.opensExpanded: Boolean
    get() = when (this) {
        ProductSheet.EditName,
        ProductSheet.ChangePassword,
        ProductSheet.ClubLimit,
        ProductSheet.EnterClub,
        is ProductSheet.ClubInvite,
        is ProductSheet.ClubMemberActions,
        is ProductSheet.ClubLifecycle,
        is ProductSheet.ClubLeave,
        is ProductSheet.ClubReadingWithdrawal,
        is ProductSheet.TransferConfirmation,
        is ProductSheet.DeleteReading,
        is ProductSheet.RemoveBook -> false

        ProductSheet.DeleteAccount,
        is ProductSheet.Page,
        is ProductSheet.NoteEditor,
        is ProductSheet.AuthorBooks,
        ProductSheet.ClubRulesInfo,
        is ProductSheet.ClubBooks,
        is ProductSheet.PastReadReviews,
        is ProductSheet.ClubReadingSetup,
        is ProductSheet.ClubSettings,
        is ProductSheet.ClubBookPicker,
        is ProductSheet.ClubBookManagement,
        is ProductSheet.SafetyReport -> true

        // These are rendered by ClubConfirmationDialog before this extension is used.
        is ProductSheet.ClubDelete,
        is ProductSheet.ClubMemberConfirm,
        is ProductSheet.InvitationRevoke -> false
    }
