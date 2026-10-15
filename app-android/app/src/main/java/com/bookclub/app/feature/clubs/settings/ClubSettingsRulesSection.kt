package com.bookclub.app.feature.clubs.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.create.ClubRulesFields
import com.bookclub.app.ui.components.BookclubIconButton
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The "Rules" header with its info button, then the rule fields. */
@Composable
fun ClubSettingsRulesSection(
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
    onShowInfo: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.sectionContent)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                copy.text("clubRulesTitle", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.headlineSmall,
                color = BookclubThemeValues.colors.onSurface,
            )
            BookclubIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = copy.text("clubRulesInfoTitle", language),
                onClick = onShowInfo,
                tint = BookclubThemeValues.colors.primary,
            )
        }
        ClubRulesFields(
            copy, language, readingMode, sharedReadingDurationDays, lateJoinPolicy, allowsReadingImport,
            onReadingModeChange, onDurationChange, onLateJoinPolicyChange, onAllowsReadingImportChange,
        )
    }
}
