package com.bookclub.app.core.avatar

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * The 24 preset avatars plus "Use initials". Shared by the account sheet and the club forms.
 * `name` and `id` only feed the initials preview. Mirrors iOS `AvatarPresetPicker`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarPresetPicker(
    copy: ProductCopy,
    language: ProductLanguage,
    name: String,
    id: String,
    selected: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
    isDisabled: Boolean = false,
) {
    Column(
        modifier = modifier.fillMaxWidth().testTag("avatar-preset.picker"),
        verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2),
        ) {
            AvatarPreset.keys.forEachIndexed { index, key ->
                val isSelected = selected == key
                val label = copy.text("avatarPresetName", language, parameters = mapOf("number" to (index + 1).toString()))
                Box(
                    modifier = Modifier
                        .sizeIn(minWidth = BookclubSpace.minimumTouchTarget, minHeight = BookclubSpace.minimumTouchTarget)
                        .testTag("avatar-preset.$key")
                        .selectable(
                            selected = isSelected,
                            enabled = !isDisabled,
                            role = Role.RadioButton,
                            onClick = { onSelect(key) },
                        )
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    BookclubAvatar(
                        id = key,
                        preset = key,
                        size = BookclubSpace.minimumTouchTarget,
                        modifier = if (isSelected) {
                            Modifier.border(BookclubRadius.avatarRing, BookclubThemeValues.colors.primary, CircleShape)
                        } else Modifier,
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = BookclubSpace.minimumTouchTarget)
                .testTag("avatar-preset.initials")
                .selectable(
                    selected = selected == null,
                    enabled = !isDisabled,
                    role = Role.RadioButton,
                    onClick = { onSelect(null) },
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm),
        ) {
            BookclubAvatar(name = name, id = id, preset = null, size = BookclubSpace.minimumTouchTarget)
            Text(
                copy.text("avatarUseInitials", language),
                style = BookclubThemeValues.type.labelBold,
                color = BookclubThemeValues.colors.primary,
                modifier = Modifier.weight(1f),
            )
            if (selected == null) {
                Icon(
                    Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = BookclubThemeValues.colors.primary,
                )
            }
        }
    }
}
