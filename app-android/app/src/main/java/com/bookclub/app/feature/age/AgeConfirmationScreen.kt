package com.bookclub.app.feature.age

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.app.BookclubUiState
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.feature.auth.components.BirthDatePicker
import com.bookclub.app.ui.components.BookclubAuthHeader
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageDecoration
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.PageBackdrop

/** Blocking "Confirm your birth date" gate for accounts whose server age status is required. */
@Composable
internal fun AgeConfirmationScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val age = state.age
    // The gate is not dismissible.
    BackHandler {}
    BookclubPage(
        modifier = Modifier.testTag("account.age-confirm"),
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
        decoration = BookclubPageDecoration.None,
        topPadding = BookclubSpace.s2,
    ) {
        if (age.isUnderMinimum) {
            Box(Modifier.testTag("account.age-confirm.under-minimum")) {
                BookclubAuthHeader(
                    copy.text("ageUnderTitle", language),
                    copy.text("ageUnderBody", language),
                )
            }
        } else {
            BookclubAuthHeader(
                copy.text("ageConfirmTitle", language),
                copy.text("ageConfirmBody", language),
            )
            BirthDatePicker(
                month = age.birthMonth,
                year = age.birthYear,
                onMonthChange = actions.selectBirthMonth,
                onYearChange = actions.selectBirthYear,
                copy = copy,
                language = language,
                idPrefix = "account.age-confirm",
            )
            age.errorCode?.let {
                BookclubNotice(
                    copy.apiErrorMessage(it, language, copy.text("apiErrorUnknown", language)),
                    isError = true,
                    modifier = Modifier.testTag("account.age-confirm.error"),
                )
            }
            BookclubButton(
                label = copy.text("ageConfirmAction", language),
                onClick = actions.submitBirthDate,
                modifier = Modifier.testTag("account.age-confirm.submit"),
                enabled = age.canSubmit,
                isLoading = age.isSubmitting,
            )
        }
        BookclubButton(
            label = copy.text("signOutAction", language),
            onClick = actions.signOut,
            modifier = Modifier.testTag("account.age-confirm.sign-out"),
            variant = BookclubButtonVariant.Tonal,
        )
    }
}

/** Shown while the first age lookup is pending, or when it failed and must be retried. */
@Composable
internal fun AgeLoadFailedScreen(
    state: BookclubUiState,
    copy: ProductCopy,
    actions: BookclubActions,
) {
    val language = state.language
    val age = state.age
    BackHandler {}
    BookclubPage(
        modifier = Modifier.testTag("account.age-load"),
        flow = BookclubPageFlow.Form,
        backdrop = PageBackdrop.None,
        decoration = BookclubPageDecoration.None,
        topPadding = BookclubSpace.s2,
    ) {
        if (age.loadFailed) {
            BookclubNotice(
                copy.apiErrorMessage("UNKNOWN", language, copy.text("apiErrorUnknown", language)),
                isError = true,
                modifier = Modifier.testTag("account.age-load.error"),
            )
        } else {
            Box(Modifier.fillMaxWidth().testTag("account.age-load.loading"), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        BookclubButton(
            label = copy.text("retryAction", language),
            onClick = actions.retryAgeLoad,
            modifier = Modifier.testTag("account.age-load.retry"),
            isLoading = age.isLoading,
        )
        BookclubButton(
            label = copy.text("signOutAction", language),
            onClick = actions.signOut,
            modifier = Modifier.testTag("account.age-load.sign-out"),
            variant = BookclubButtonVariant.Tonal,
        )
    }
}
