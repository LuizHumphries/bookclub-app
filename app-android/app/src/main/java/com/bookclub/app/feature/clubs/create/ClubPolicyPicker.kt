package com.bookclub.app.feature.clubs.create

import androidx.compose.runtime.Composable
import com.bookclub.app.feature.sharedreading.*

@Composable
internal fun ClubPolicyPicker(
    title: String,
    options: List<Pair<String, String>>,
    selection: String?,
    onSelect: (String) -> Unit,
) {
    ClubRuleChoiceGrid(
        title = title,
        options = options,
        selection = selection,
        onSelect = onSelect,
    )
}
