package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.MergedReactionsSection
import com.bookclub.app.feature.reactions.models.reactionsCountLabel
import com.bookclub.app.ui.components.bookclubPress
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubReactionsPageMetric
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun MergedReactionSectionHeader(
    section: MergedReactionsSection,
    expanded: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    val title = when {
        section.page == null -> copy.text("reactionsWholeBook", language)
        section.pageEnd == null -> copy.text("reactionsPage", language, parameters = mapOf("page" to section.page.toString()))
        else -> copy.text(
            "reactionsPageRange",
            language,
            variant = 2,
            parameters = mapOf("start" to section.page.toString(), "end" to section.pageEnd.toString()),
        )
    }
    Column(modifier = modifier) {
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubReactionsPageMetric.groupHeaderMinHeight)
                .bookclubPress(role = Role.Button, onClick = onToggle)
                .semantics {
                    this.role = Role.Button
                    stateDescription = listOf(
                        reactionsCountLabel(section.count, copy, language),
                        copy.text("reactionsGroupAccessibility", language, variant = if (expanded) 1 else 2),
                    ).joinToString(", ")
                }
                .padding(vertical = BookclubSpace.stackSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap)) {
                Text(
                    title,
                    modifier = Modifier.semantics { heading() },
                    style = BookclubThemeValues.type.headlineLarge,
                )
                Text(
                    reactionsCountLabel(section.count, copy, language),
                    style = BookclubThemeValues.type.bodyMedium,
                    color = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.size(BookclubReactionsPageMetric.rowActionBox),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(BookclubIconSize.medium),
                    tint = BookclubThemeValues.colors.onSurfaceVariant,
                )
            }
        }
        HorizontalDivider(color = BookclubThemeValues.colors.outlineVariant)
    }
}
