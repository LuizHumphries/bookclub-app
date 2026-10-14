package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.invitations.models.formatClubRating
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import kotlin.math.roundToInt
import com.bookclub.app.feature.clubs.vault.models.vaultGradeColor

@Composable
internal fun ClubVaultVerdict(ratings: List<Double>, copy: ProductCopy, language: ProductLanguage) {
    val average = if (ratings.isEmpty()) 0.0 else ratings.average()
    val spread = if (ratings.isEmpty()) 0.0 else ratings.max() - ratings.min()
    val variant = when {
        ratings.isEmpty() -> 1
        ratings.size == 1 -> 2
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
        if (ratings.isEmpty()) {
            Text(
                copy.text("clubVaultUnrated", language),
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
                    Text(copy.text("clubVaultOutOfFive", language), style = BookclubThemeValues.type.labelSmall)
                    Text(
                        copy.text(
                            "clubVaultVerdicts",
                            language,
                            variant = if (ratings.size == 1) 1 else 2,
                            parameters = mapOf("count" to ratings.size.toString()),
                        ),
                        style = BookclubThemeValues.type.labelBold,
                    )
                }
            }
        }
        Text(copy.text("clubVaultMood", language, variant = variant), style = BookclubThemeValues.type.headlineSmall)
        if (ratings.size >= 2) {
            ClubVaultSpread(histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }, copy = copy, language = language)
        }
    }
}
