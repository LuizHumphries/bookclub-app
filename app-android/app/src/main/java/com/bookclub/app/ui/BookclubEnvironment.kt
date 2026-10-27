package com.bookclub.app.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.MutableState
import com.bookclub.app.AppSettings
import com.bookclub.app.app.AppRoute
import com.bookclub.app.core.auth.AuthService
import com.bookclub.app.core.entitlements.models.AccountCapacityLimits
import com.bookclub.app.ui.theme.BookclubToastCenter
import kotlinx.coroutines.CoroutineScope
import com.bookclub.app.feature.communitynotes.models.BookCommunityServices
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage

/** SwiftUI Environment equivalents for app-wide copy and the reader's selected language. */
internal val LocalProductCopy = staticCompositionLocalOf<ProductCopy> {
    error("Bookclub copy was not provided")
}

internal val LocalProductLanguage = staticCompositionLocalOf { ProductLanguage.EnglishUS }

internal val LocalAppSettings = staticCompositionLocalOf<AppSettings> {
    error("App settings were not provided")
}

/** Native equivalents of SwiftUI NavigationLink, dismiss(), and typed environment services. */
internal val LocalNavigation = staticCompositionLocalOf<(AppRoute) -> Unit> {
    error("Navigation was not provided")
}
internal val LocalDismiss = staticCompositionLocalOf<() -> Unit> {
    error("Dismissal was not provided")
}
internal val LocalAuthService = staticCompositionLocalOf<AuthService> {
    error("Auth service was not provided")
}
internal val LocalBookclubToasts = staticCompositionLocalOf<BookclubToastCenter> {
    error("Toast center was not provided")
}

internal val LocalAccountCapacityLimits = staticCompositionLocalOf<AccountCapacityLimits?> { null }

/** Swift button Tasks can outlive a dismissed sheet; the native session host owns their scope. */
internal val LocalBookclubTaskScope = staticCompositionLocalOf<CoroutineScope> {
    error("Bookclub task scope was not provided")
}

/** Native equivalent of a child SwiftUI view disabling its sheet's interactive dismissal. */
internal val LocalBookclubSheetDismissAllowed = staticCompositionLocalOf<MutableState<Boolean>?> { null }

internal val LocalBookCommunityServices = staticCompositionLocalOf<BookCommunityServices?> { null }
