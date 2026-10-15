package com.bookclub.app.feature.clubs.vault.models

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubThemeValues

internal const val CLUB_ENTRIES_PAGE_SIZE = 5

@Composable
internal fun vaultGradeColor(star: Int): Color = when (star) {
    1 -> BookclubThemeValues.grades.one
    2 -> BookclubThemeValues.grades.two
    3 -> BookclubThemeValues.grades.three
    4 -> BookclubThemeValues.grades.four
    else -> BookclubThemeValues.grades.goldDeep
}
