package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubSpace

/**
 * The three rules a club sets: reading mode, (for shared reading) duration and late-join policy,
 * and whether members may import a reading. Shared by Create and Settings.
 * iOS counterpart: `ClubRulesFields`.
 */
@Composable
fun ClubRulesFields(
    copy: ProductCopy,
    language: ProductLanguage,
    readingMode: String,
    sharedReadingDurationDays: Int,
    lateJoinPolicy: String,
    allowsReadingImport: Boolean,
    onReadingModeChange: (String) -> Unit,
    onDurationChange: (Int) -> Unit,
    onLateJoinPolicyChange: (String) -> Unit,
    onAllowsReadingImportChange: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
        ClubRulePicker(
            copy.text("sharedReadingModeLabel", language),
            listOf(
                "free_choice" to copy.text("sharedReadingModeFree", language),
                "shared_reading" to copy.text("sharedReadingModeShared", language),
            ),
            readingMode,
            onReadingModeChange,
        )
        ClubRuleVisibility(visible = readingMode == "shared_reading") {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                ClubDurationField(
                    days = sharedReadingDurationDays,
                    copy = copy,
                    language = language,
                    onDaysChange = onDurationChange,
                )
                ClubRulePicker(
                    copy.text("sharedReadingLateJoinLabel", language),
                    listOf(
                        "wait_for_next" to copy.text("sharedReadingLateJoinNext", language),
                        "join_current" to copy.text("sharedReadingLateJoinCurrent", language),
                    ),
                    lateJoinPolicy,
                    onLateJoinPolicyChange,
                )
            }
        }
        ClubRulePicker(
            copy.text("clubRuleImportLabel", language),
            listOf(
                "yes" to copy.text("clubRuleImportAllowed", language),
                "no" to copy.text("clubRuleImportNotAllowed", language),
            ),
            if (allowsReadingImport) "yes" else "no",
        ) { onAllowsReadingImportChange(it == "yes") }
    }
}
