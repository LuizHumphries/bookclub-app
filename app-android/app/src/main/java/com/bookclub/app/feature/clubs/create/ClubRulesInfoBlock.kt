package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun ClubRulesInfoBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    facts: List<ClubRuleInfoDetail>,
) {
    BookclubCard(
        contentPadding = BookclubSpace.cardPaddingLg,
        contentSpacing = BookclubSpace.stackMd,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(BookclubSpace.minimumTouchTarget)
                    .background(
                        BookclubThemeValues.colors.surfaceContainerHigh,
                        RoundedCornerShape(BookclubRadius.small),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = BookclubThemeValues.colors.onSurfaceVariant)
            }
            Text(title, style = BookclubThemeValues.type.headlineSmall)
        }
        Text(body, style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            facts.forEach { fact ->
                Text(
                    buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontFamily = BookclubThemeValues.type.bodyMediumStrong.fontFamily,
                                fontWeight = BookclubThemeValues.type.bodyMediumStrong.fontWeight,
                                color = BookclubThemeValues.colors.onSurface,
                            ),
                        ) {
                            append(fact.label)
                        }
                        append(": ")
                        withStyle(SpanStyle(color = BookclubThemeValues.colors.onSurfaceVariant)) {
                            append(fact.explanation)
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    style = BookclubThemeValues.type.bodyMedium,
                )
            }
        }
    }
}

data class ClubRuleInfoDetail(
    val label: String,
    val explanation: String,
)
