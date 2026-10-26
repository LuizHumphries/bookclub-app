package com.bookclub.app.feature.clubs.create.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.create.ClubRuleVisibility
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import com.bookclub.app.feature.clubs.detail.models.ClubLateJoinPolicy
import com.bookclub.app.ui.theme.BookclubSpace

@Composable
internal fun ClubRulesFields(copy: BookclubCopy, readingMode: MutableState<ClubReadingMode>,
    sharedReadingDurationDays: MutableState<Int>, lateJoinPolicy: MutableState<ClubLateJoinPolicy>,
    allowsReadingImport: MutableState<Boolean>) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
        ClubRulePicker(copy.text("sharedReadingModeLabel"), ClubReadingMode.entries.map {
            ClubRuleChoiceOption(it.rawValue, copy.text(if (it == ClubReadingMode.SharedReading) "sharedReadingModeShared" else "sharedReadingModeFree"))
        }, readingMode.value.rawValue, copy) { raw -> ClubReadingMode.entries.firstOrNull { it.rawValue == raw }?.let { readingMode.value = it } }
        ClubRuleVisibility(visible = readingMode.value == ClubReadingMode.SharedReading) {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.relatedSiblings)) {
                ClubDurationField(sharedReadingDurationDays, copy)
                ClubRulePicker(copy.text("sharedReadingLateJoinLabel"), ClubLateJoinPolicy.entries.map {
                    ClubRuleChoiceOption(it.rawValue, copy.text(if (it == ClubLateJoinPolicy.JoinCurrent) "sharedReadingLateJoinCurrent" else "sharedReadingLateJoinNext"))
                }, lateJoinPolicy.value.rawValue, copy) { raw -> ClubLateJoinPolicy.entries.firstOrNull { it.rawValue == raw }?.let { lateJoinPolicy.value = it } }
            }
        }
        ClubRulePicker(copy.text("clubRuleImportLabel"), listOf(
            ClubRuleChoiceOption("yes", copy.text("clubRuleImportAllowed")),
            ClubRuleChoiceOption("no", copy.text("clubRuleImportNotAllowed"))),
            if (allowsReadingImport.value) "yes" else "no", copy) { allowsReadingImport.value = it == "yes" }
    }
}
