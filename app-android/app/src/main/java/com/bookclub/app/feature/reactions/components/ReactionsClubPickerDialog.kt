package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.feature.clubs.models.ClubBookAudienceOption
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun ReactionsClubPickerDialog(
    options: List<ClubBookAudienceOption>,
    selected: ClubBookAudienceOption?,
    copy: ProductCopy,
    language: ProductLanguage,
    onDismiss: () -> Unit,
    onSelect: (ClubBookAudienceOption) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(copy.text("reactionsChooseClub", language)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = BookclubSpace.minimumTouchTarget)
                            .clickable { onSelect(option) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = selected == option, onClick = null)
                        Text(option.clubName, style = BookclubThemeValues.type.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(copy.text("bookCancel", language)) }
        },
    )
}
