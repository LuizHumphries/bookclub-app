package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.create.ClubRuleInfoDetail
import com.bookclub.app.feature.clubs.create.ClubRulesInfoBlock
import com.bookclub.app.feature.clubs.sheets.ClubSheetColumn
import com.bookclub.app.app.BookclubActions
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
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
        ClubRulesInfoBlock(
            Icons.Outlined.AutoStories,
            copy.text("sharedReadingModeLabel", language),
            copy.text("clubRuleModeInfoBody", language),
            listOf(
                ClubRuleInfoDetail(
                    copy.text("clubRuleModeFreeInfoLabel", language),
                    copy.text("clubRuleModeFreeInfoExplanation", language),
                ),
                ClubRuleInfoDetail(
                    copy.text("clubRuleModeSharedInfoLabel", language),
                    copy.text("clubRuleModeSharedInfoExplanation", language),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.CalendarMonth,
            copy.text("sharedReadingDurationLabel", language),
            copy.text("clubRuleDurationInfoBody", language),
            listOf(
                ClubRuleInfoDetail(
                    copy.text("sharedReadingDurationLabel", language),
                    copy.text("clubRuleDurationInfoDetail", language),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.Groups,
            copy.text("sharedReadingLateJoinLabel", language),
            copy.text("clubRuleLateJoinInfoBody", language),
            listOf(
                ClubRuleInfoDetail(
                    copy.text("clubRuleLateJoinCurrentInfoLabel", language),
                    copy.text("clubRuleLateJoinCurrentInfoExplanation", language),
                ),
                ClubRuleInfoDetail(
                    copy.text("clubRuleLateJoinNextInfoLabel", language),
                    copy.text("clubRuleLateJoinNextInfoExplanation", language),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.FileDownload,
            copy.text("clubRuleImportInfoTitle", language),
            copy.text("clubRuleImportInfoBody", language),
            listOf(
                ClubRuleInfoDetail(
                    copy.text("clubRuleImportAllowedInfoLabel", language),
                    copy.text("clubRuleImportAllowedInfoExplanation", language),
                ),
                ClubRuleInfoDetail(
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
