package com.bookclub.app.app

import com.bookclub.app.feature.push.models.PushDestination
import com.bookclub.app.feature.push.models.PushSessionBinding

/** Cross-feature calls [AuthSessionLifecycle] needs, wired by the composition root. */
internal interface AuthSessionHost {
    val productHasLoaded: Boolean

    fun loadProduct(force: Boolean = false)

    fun loadBadges(force: Boolean = false)

    fun loadStreak(month: java.time.LocalDate? = null)

    fun loadReadingGoal(force: Boolean = false)

    fun loadEntitlements(force: Boolean = false)

    fun loadUnlockedRetrospectivaYears()

    fun clearPerkStores()

    fun loadEngagementSettings(force: Boolean = false)

    fun loadAge()

    fun synchronizePush(permissionGranted: Boolean)

    fun pushSessionBinding(accountID: String, generation: Long): PushSessionBinding

    fun isCurrentPushSession(accountID: String, generation: Long): Boolean

    fun setSubmitting(value: Boolean)

    fun clearPendingCompletionCorrections()

    fun invalidateSessionScopedCaches()

    fun resetFeatureStateForSignOut()

    fun openInvitation(token: String)

    fun openPush(destination: PushDestination)
}
