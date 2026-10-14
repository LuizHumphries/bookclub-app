package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.invitations.models.formatClubRating
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubRadius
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
            val histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }
            val tallest = histogram.maxOrNull()?.coerceAtLeast(1) ?: 1
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1), verticalAlignment = Alignment.Bottom) {
                histogram.forEachIndexed { index, count ->
                    Column(
                        Modifier.weight(1f).clearAndSetSemantics {
                            contentDescription = copy.text(
                                "clubVaultStarCount",
                                language,
                                variant = if (count == 1) 1 else 2,
                                parameters = mapOf(
                                    "star" to (index + 1).toString(),
                                    "count" to count.toString(),
                                ),
                            )
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.height(BookclubSpace.minimumTouchTarget).fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(
                                    if (count == 0) {
                                        BookclubSpace.tightGap
                                    } else {
                                        BookclubSpace.minimumTouchTarget * (count.toFloat() / tallest)
                                    },
                                )
                                    .background(
                                        if (count == 0) BookclubThemeValues.colors.surfaceContainerHigh
                                        else vaultGradeColor(index + 1),
                                        RoundedCornerShape(BookclubRadius.small),
                                    )
                            )
                        }
                        Text("${index + 1}", style = BookclubThemeValues.type.labelSmall)
                    }
                }
            }
        }
    }
}
