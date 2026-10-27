package com.bookclub.app.core.copy

import com.bookclub.app.feature.clubs.models.ClubBookPolicy
import com.bookclub.app.feature.clubs.books.management.models.*

internal fun BookclubCopy.clubBookManagementFailure(failure: ClubBookManagementFailure, policy: ClubBookPolicy?): String {
    val variant = when (failure) {
        ClubBookManagementFailure.Connectivity -> 1
        ClubBookManagementFailure.Refresh -> 2
        ClubBookManagementFailure.InUse -> return text("clubBookInUseBody")
        ClubBookManagementFailure.LimitReached -> if (policy?.availableClubBooks != null && policy.maxAvailableClubBooks != null) 3 else 4
        ClubBookManagementFailure.NotAvailable -> 5
        ClubBookManagementFailure.NotFound -> 6
        ClubBookManagementFailure.ClubClosed -> 7
        ClubBookManagementFailure.MembershipNotActive, ClubBookManagementFailure.Forbidden -> 8
        ClubBookManagementFailure.IdempotencyKeyReused -> 9
        ClubBookManagementFailure.ResponseMismatch -> 10
        is ClubBookManagementFailure.Unknown -> 11
    }
    return text("clubBookManagementFailure", variant, mapOf("available" to policy?.availableClubBooks.toString(), "maximum" to policy?.maxAvailableClubBooks.toString()))
}
