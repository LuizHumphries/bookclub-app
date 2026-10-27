package com.bookclub.app.feature.clubs.create.components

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
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The "Rules" header (title, info button, subtitle), then the rule fields. */
@Composable
internal fun ClubCreateRulesSection(
    copy: BookclubCopy,
    readingMode: MutableState<ClubReadingMode>,
    sharedReadingDurationDays: MutableState<Int>,
    lateJoinPolicy: MutableState<ClubLateJoinPolicy>,
    allowsReadingImport: MutableState<Boolean>,
    onShowInfo: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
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
            Text(
                copy.text("clubRulesSubtitle"),
                style = BookclubThemeValues.type.bodyMedium,
                color = BookclubThemeValues.colors.onSurfaceVariant,
            )
        }
        ClubRulesFields(
            copy, readingMode, sharedReadingDurationDays, lateJoinPolicy, allowsReadingImport,
        )
    }
}
