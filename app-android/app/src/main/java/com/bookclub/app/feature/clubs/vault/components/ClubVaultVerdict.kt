package com.bookclub.app.feature.clubs.vault.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.vault.models.ClubVaultVerdicts
import com.bookclub.app.feature.clubs.vault.models.formatClubRating
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt
import com.bookclub.app.feature.clubs.vault.models.vaultGradeColor

@Composable
internal fun ClubVaultVerdict(verdicts: ClubVaultVerdicts, copy: BookclubCopy) {
    val average = verdicts.average
    val spread = verdicts.spread
    val variant = when {
        verdicts.count == 0 -> 1
        verdicts.count == 1 -> 2
        spread == 0.0 -> 3
        spread >= 2.5 -> 4
        average >= 4.5 -> 5
        average >= 3.5 -> 6
        average >= 2.5 -> 7
        else -> 8
    }
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        if (verdicts.count == 0) {
            Text(
                copy.text("clubVaultUnrated"),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                Text(
                    formatClubRating(average),
                    style = BookclubThemeValues.type.displayLarge,
                    color = vaultGradeColor(average.roundToInt().coerceIn(1, 5)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
                    Text(copy.text("clubVaultOutOfFive"), style = BookclubThemeValues.type.labelSmall)
                    Text(
                        copy.text(
                            "clubVaultVerdicts",
                            variant = if (verdicts.count == 1) 1 else 2,
                            parameters = mapOf("count" to verdicts.count.toString()),
                        ),
                        style = BookclubThemeValues.type.labelBold,
                    )
                }
            }
        }
        Text(copy.text("clubVaultMood", variant = variant), style = BookclubThemeValues.type.headlineSmall)
        if (verdicts.count >= 2) {
            ClubVaultSpread(histogram = verdicts.histogram, copy = copy)
        }
    }
}
