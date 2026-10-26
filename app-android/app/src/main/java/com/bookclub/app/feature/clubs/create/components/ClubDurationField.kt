package com.bookclub.app.feature.clubs.create.components

import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.BookclubCopy
import androidx.compose.runtime.MutableState
import com.bookclub.app.ui.LocalProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.sharedreading.components.SharedReadingDurationControl

/** Shared-reading duration stepper (1-365 days) used by the club rules. */
@Composable
internal fun ClubDurationField(
    days: MutableState<Int>,
    copy: BookclubCopy,
) {
    SharedReadingDurationControl(
        value = days.value,
        copy = copy,
        onValueChange = { days.value = it },
    )
}
