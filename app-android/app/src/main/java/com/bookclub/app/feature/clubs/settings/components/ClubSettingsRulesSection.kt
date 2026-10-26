package com.bookclub.app.feature.clubs.settings.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.BookclubCopy
import androidx.compose.runtime.MutableState
import com.bookclub.app.feature.clubs.services.contract.ClubReadingMode
import com.bookclub.app.feature.clubs.detail.models.ClubLateJoinPolicy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.create.components.ClubRulesFields
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The "Rules" header with its info button, then the rule fields. */
@Composable
internal fun ClubSettingsRulesSection(copy: BookclubCopy, readingMode: MutableState<ClubReadingMode>,
    sharedReadingDurationDays: MutableState<Int>, lateJoinPolicy: MutableState<ClubLateJoinPolicy>,
    allowsReadingImport: MutableState<Boolean>, onShowInfo: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("clubRulesTitle"),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = copy.text("clubRulesInfoTitle"),
                onClick = onShowInfo,
                tint = BookclubThemeValues.colors.primary,
            )
        }
        ClubRulesFields(
            copy, readingMode, sharedReadingDurationDays, lateJoinPolicy, allowsReadingImport,
        )
    }
}
