package com.bookclub.app.feature.clubs.lifecycle.withdrawal.models

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubButtonSize

enum class ClubReadingWithdrawalPhase { Idle, Confirming, Withdrawing, Refreshing, RetryableFailure, DeterministicFailure, Succeeded }
sealed interface ClubReadingWithdrawalFailure {
    data object Connectivity : ClubReadingWithdrawalFailure
    data object Refresh : ClubReadingWithdrawalFailure
    data object NotActive : ClubReadingWithdrawalFailure
    data object NotFound : ClubReadingWithdrawalFailure
    data object ClubClosed : ClubReadingWithdrawalFailure
    data object MembershipNotActive : ClubReadingWithdrawalFailure
    data object Forbidden : ClubReadingWithdrawalFailure
    data object IdempotencyKeyReused : ClubReadingWithdrawalFailure
    data class Unknown(val code: String) : ClubReadingWithdrawalFailure
}
enum class ClubReadingWithdrawalRetryTarget { None, Mutation, Refresh }
enum class ClubReadingWithdrawalEvent { Succeeded, Converged, RefreshFailed, Failed }
sealed class ClubReadingWithdrawalError : Exception() {
    data object ResponseIdentityMismatch : ClubReadingWithdrawalError()
    data object ResponseStillActive : ClubReadingWithdrawalError()
}

@Composable
internal fun ClubReadingWithdrawalAction(bookTitle: String, copy: BookclubCopy, action: () -> Unit) {
    BookclubButton(copy.text("clubRemoveReadingAction"), action,
        variant = BookclubButtonVariant.Ghost, size = BookclubButtonSize.Medium,
        modifier = Modifier.semantics { contentDescription = copy.text("clubRemoveReadingAccessibility", parameters = mapOf("bookTitle" to bookTitle)); onClick(label = copy.text("clubRemoveReadingHint"), action = null) })
}
