package com.bookclub.app.app

import com.bookclub.app.core.product.clubs.*

internal interface SafetyReportHost {
    fun updateClubsState(transform: (ClubsUiState) -> ClubsUiState): Unit
}
