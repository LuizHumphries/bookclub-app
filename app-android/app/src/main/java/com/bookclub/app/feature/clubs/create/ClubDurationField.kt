package com.bookclub.app.feature.clubs.create

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.sharedreading.components.SharedReadingDurationControl

/** Shared-reading duration stepper (1-365 days) used by the club rules. */
@Composable
fun ClubDurationField(
    days: Int,
    copy: ProductCopy,
    language: ProductLanguage,
    onDaysChange: (Int) -> Unit,
) {
    SharedReadingDurationControl(
        value = days,
        copy = copy,
        language = language,
        onValueChange = onDaysChange,
    )
}
