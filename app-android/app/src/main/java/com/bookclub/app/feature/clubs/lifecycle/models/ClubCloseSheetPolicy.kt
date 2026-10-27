package com.bookclub.app.feature.clubs.lifecycle.models

enum class ClubCloseSheetDismissal { AcceptedMutation, Manual }

class ClubCloseSheetPresentationPolicy {
    private var acceptedMutationDismissalPending = false
    fun markAcceptedMutationDismissal() { acceptedMutationDismissalPending = true }
    fun consumeDismissal(): ClubCloseSheetDismissal {
        val result = if (acceptedMutationDismissalPending) ClubCloseSheetDismissal.AcceptedMutation else ClubCloseSheetDismissal.Manual
        acceptedMutationDismissalPending = false
        return result
    }
}
