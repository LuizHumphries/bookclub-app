package com.bookclub.app.feature.clubs.models

import android.provider.Settings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import com.bookclub.app.app.PastReadReviewsLoadState
import com.bookclub.app.app.isClubCreationLimitReachedForFreeTier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.Club
import com.bookclub.app.core.product.clubs.ClubUser
import com.bookclub.app.core.product.clubs.PastReadReview
import com.bookclub.app.feature.sharedreading.*

internal fun Club.displayName(copy: ProductCopy, language: ProductLanguage): String =
    visibleName ?: copy.text("clubRestrictedFallback", language)

internal fun clubNoBookCopyKey(bookCount: Int): String =
    if (bookCount == 0) "clubNoBooksYet" else "clubNoBookYet"

internal fun hasPendingPastReadReview(reviews: List<PastReadReview>): Boolean =
    reviews.any(PastReadReview::pendingReview)

internal fun isPastReadReviewsLoading(state: PastReadReviewsLoadState): Boolean =
    state == PastReadReviewsLoadState.Loading || state == PastReadReviewsLoadState.Refreshing

/** The Clubs-tab create action is gated from the complete list already loaded: open owned Clubs and total Memberships. */
internal fun isClubCreationBlockedByFreeLimit(clubs: List<Club>): Boolean =
    isClubCreationLimitReachedForFreeTier(clubs)

internal fun ClubUser.displayName(copy: ProductCopy, language: ProductLanguage): String =
    visibleName ?: copy.text(
        if (isRestricted) "clubMemberRestrictedFallback" else "clubMemberFallback",
        language,
    )

@Composable
internal fun shouldAnimateClubRuleChanges(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

@Composable
internal fun shouldAnimateClubJoin(): Boolean {
    val view = LocalView.current
    return remember(view) {
        Settings.Global.getFloat(
            view.context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ) != 0f
    }
}

internal const val CREATE_IMAGE_KEY = "__create__"
