package com.bookclub.app.app

import com.bookclub.app.app.AppRoute
import com.bookclub.app.app.AppTab
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.settings.BookclubAppIcon
import com.bookclub.app.core.settings.BookclubAppearance

data class BookclubActions(
    val navigate: (AppRoute) -> Unit = {},
    val backToLanding: () -> Unit = {},
    val updateName: (String) -> Unit = {},
    val updateEmail: (String) -> Unit = {},
    val updatePassword: (String) -> Unit = {},
    val updateConfirmPassword: (String) -> Unit = {},
    val togglePasswordVisibility: () -> Unit = {},
    val signIn: () -> Unit = {},
    val createAccount: () -> Unit = {},
    val loadCurrentTermsPolicy: (ProductLanguage, Boolean) -> Unit = { _, _ -> },
    val setTermsAcceptance: (Boolean) -> Unit = {},
    val requestPasswordReset: () -> Unit = {},
    val resetPassword: () -> Unit = {},
    val retryEmailVerification: () -> Unit = {},
    val selectTab: (AppTab) -> Unit = {},
    val signOut: () -> Unit = {},
    val retryAgeLoad: () -> Unit = {},
    val selectBirthMonth: (Int?) -> Unit = {},
    val selectBirthYear: (Int?) -> Unit = {},
    val submitBirthDate: () -> Unit = {},
    val selectSignUpBirthMonth: (Int?) -> Unit = {},
    val selectSignUpBirthYear: (Int?) -> Unit = {},
    val completeBirthStep: () -> Unit = {},
    val setLanguage: (ProductLanguage) -> Unit = {},
    val setAppearance: (BookclubAppearance) -> Unit = {},
    val setAppIcon: (BookclubAppIcon) -> Unit = {},
    val openDetail: (AppRoute) -> Unit = {},
    val closeDetail: () -> Unit = {},
    val loadProduct: (Boolean) -> Unit = {},
    val reconcileExpiredMutation: () -> Unit = {},
    val dismissMutationReconciliation: () -> Unit = {},
    val loadBadges: (Boolean) -> Unit = {},
    val badgeAwardDidAppear: (String) -> Unit = {},
    val dismissBadgeAward: () -> Unit = {},
    val dismissBadgeAwardBatch: (List<String>) -> Unit = {},
    val advanceBadgeAward: () -> Unit = {},
    val selectBadge: (String) -> Unit = {},
    val closeBadgesDetail: () -> Unit = {},
    val resendEmailVerification: () -> Unit = {},
)
