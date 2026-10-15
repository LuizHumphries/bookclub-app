package com.bookclub.app.feature.clubs.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues
import com.bookclub.app.feature.clubs.vault.models.vaultGradeColor

/** Five bars, one per rung, in the rung's own gold. */
@Composable
internal fun ClubVaultSpread(histogram: List<Int>, copy: ProductCopy, language: ProductLanguage) {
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
