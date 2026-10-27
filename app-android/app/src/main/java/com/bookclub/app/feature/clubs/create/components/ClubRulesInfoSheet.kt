package com.bookclub.app.feature.clubs.create.components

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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.create.components.ClubRulesInfoBlock
import com.bookclub.app.ui.LocalDismiss
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material.icons.outlined.Close
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.components.BookclubPage
import com.bookclub.app.ui.theme.BookclubPageFlow
import com.bookclub.app.ui.theme.PageBackdrop
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.components.BookclubButtonSize
import com.bookclub.app.ui.components.BookclubButtonVariant
import com.bookclub.app.ui.components.BookclubCard
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

data class ClubRuleInfoDetail(val id: String, val label: String, val explanation: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ClubRulesInfoSheet(copy: BookclubCopy) {
    val dismiss = LocalDismiss.current
    Scaffold(topBar = {
        CenterAlignedTopAppBar(
            title = { Text(copy.text("clubRulesInfoTitle"), style = BookclubThemeValues.type.labelBold) },
            actions = { BookclubIconButton(Icons.Outlined.Close, copy.text("closeAction"), dismiss) },
        )
    }) { insets ->
        Box(Modifier.padding(insets)) {
        BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
        BookclubCard(contentPadding = BookclubSpace.cardPaddingLg) {
            Text(copy.text("clubRulesInfoTitle"), style = BookclubThemeValues.type.headlineMedium)
            Text(
                copy.text("clubRulesInfoIntro"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        ClubRulesInfoBlock(
            Icons.Outlined.AutoStories,
            copy.text("sharedReadingModeLabel"),
            copy.text("clubRuleModeInfoBody"),
            listOf(
                ClubRuleInfoDetail(
                    "free-choice", copy.text("clubRuleModeFreeInfoLabel"),
                    copy.text("clubRuleModeFreeInfoExplanation"),
                ),
                ClubRuleInfoDetail(
                    "shared-reading", copy.text("clubRuleModeSharedInfoLabel"),
                    copy.text("clubRuleModeSharedInfoExplanation"),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.CalendarMonth,
            copy.text("sharedReadingDurationLabel"),
            copy.text("clubRuleDurationInfoBody"),
            listOf(
                ClubRuleInfoDetail(
                    "duration", copy.text("sharedReadingDurationLabel"),
                    copy.text("clubRuleDurationInfoDetail"),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.Groups,
            copy.text("sharedReadingLateJoinLabel"),
            copy.text("clubRuleLateJoinInfoBody"),
            listOf(
                ClubRuleInfoDetail(
                    "join-current", copy.text("clubRuleLateJoinCurrentInfoLabel"),
                    copy.text("clubRuleLateJoinCurrentInfoExplanation"),
                ),
                ClubRuleInfoDetail(
                    "wait-next", copy.text("clubRuleLateJoinNextInfoLabel"),
                    copy.text("clubRuleLateJoinNextInfoExplanation"),
                ),
            ),
        )
        ClubRulesInfoBlock(
            Icons.Outlined.FileDownload,
            copy.text("clubRuleImportInfoTitle"),
            copy.text("clubRuleImportInfoBody"),
            listOf(
                ClubRuleInfoDetail(
                    "imports-allowed", copy.text("clubRuleImportAllowedInfoLabel"),
                    copy.text("clubRuleImportAllowedInfoExplanation"),
                ),
                ClubRuleInfoDetail(
                    "imports-not-allowed", copy.text("clubRuleImportNotAllowedInfoLabel"),
                    copy.text("clubRuleImportNotAllowedInfoExplanation"),
                ),
            ),
        )
        }
        }
    }
}
