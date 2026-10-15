package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * Plain switch, off by default. The help line says what it does and that it can be turned
 * off again; turning it off is the whole of the undo.
 */
@Composable
fun ShareWithCommunityToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    identifier: String,
    copy: ProductCopy,
    language: ProductLanguage,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .testTag(identifier)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Switch,
                    onValueChange = onCheckedChange,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            Text(
                copy.text("shareWithCommunityLabel", language),
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.labelBold,
            )
            Switch(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        Text(
            copy.text("shareWithCommunityHelp", language),
            style = BookclubThemeValues.type.labelSmall,
            color = BookclubThemeValues.colors.onSurfaceVariant,
        )
    }
}
