package com.bookclub.app.feature.clubs.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Groups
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
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.overview.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun ClubRulesInfoSheet(language: ProductLanguage, copy: ProductCopy, actions: BookclubActions) {
    ClubSheetColumn {
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            Text(copy.text("clubRulesInfoTitle", language), style = BookclubThemeValues.type.headlineMedium)
            Text(
                copy.text("clubRulesInfoIntro", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        RulesBlock(
            Icons.Outlined.AutoStories,
            copy.text("sharedReadingModeLabel", language),
            copy.text("clubRuleModeInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleModeFreeInfoLabel", language),
                    copy.text("clubRuleModeFreeInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleModeSharedInfoLabel", language),
                    copy.text("clubRuleModeSharedInfoExplanation", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.CalendarMonth,
            copy.text("sharedReadingDurationLabel", language),
            copy.text("clubRuleDurationInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("sharedReadingDurationLabel", language),
                    copy.text("clubRuleDurationInfoDetail", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.Groups,
            copy.text("sharedReadingLateJoinLabel", language),
            copy.text("clubRuleLateJoinInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleLateJoinCurrentInfoLabel", language),
                    copy.text("clubRuleLateJoinCurrentInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleLateJoinNextInfoLabel", language),
                    copy.text("clubRuleLateJoinNextInfoExplanation", language),
                ),
            ),
        )
        RulesBlock(
            Icons.Outlined.FileDownload,
            copy.text("clubRuleImportInfoTitle", language),
            copy.text("clubRuleImportInfoBody", language),
            listOf(
                RuleFact(
                    copy.text("clubRuleImportAllowedInfoLabel", language),
                    copy.text("clubRuleImportAllowedInfoExplanation", language),
                ),
                RuleFact(
                    copy.text("clubRuleImportNotAllowedInfoLabel", language),
                    copy.text("clubRuleImportNotAllowedInfoExplanation", language),
                ),
            ),
        )
        BookclubButton(
            copy.text("closeAction", language),
            actions.dismissSheet,
            variant = BookclubButtonVariant.Text,
            size = BookclubButtonSize.Medium,
        )
    }
}

@Composable
private fun RulesBlock(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    facts: List<RuleFact>,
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

private data class RuleFact(
    val label: String,
    val explanation: String,
)
