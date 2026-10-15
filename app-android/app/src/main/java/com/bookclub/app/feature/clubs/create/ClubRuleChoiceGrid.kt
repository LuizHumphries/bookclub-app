package com.bookclub.app.feature.clubs.create

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import com.bookclub.app.feature.sharedreading.*
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Rule choices stack one per row at full width, so a label reads on a single line at any type
 * scale instead of wrapping inside a half-width cell, and the two options of a rule are compared
 * down a column the way a list is read. The mark sits at the trailing edge on the row's centre
 * line — where a list confirms the chosen row — rather than beside the first line of a label
 * that may wrap. The selected choice reads in cobalt: `primary-fixed` behind
 * `on-primary-fixed-variant`, the same pair the view-mode toggle uses, because cobalt carries
 * every active state.
 */
@Composable
internal fun ClubRuleChoiceGrid(
    title: String,
    options: List<Pair<String, String>>,
    selection: String?,
    onSelect: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
        Text(
            title,
            style = BookclubThemeValues.type.labelBold,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
        ) {
            options.forEach { (id, label) ->
                ClubRuleChoice(
                    label = label,
                    selected = selection == id,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onSelect(id) },
                )
            }
        }
    }
}
