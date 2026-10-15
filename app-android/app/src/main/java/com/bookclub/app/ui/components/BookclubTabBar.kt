package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AppTab
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
fun BookclubTabBar(
    items: List<BookclubTabItem>,
    selection: AppTab,
    onSelect: (AppTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = BookclubThemeValues.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerLowest,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(BookclubSpace.dividerHeight)
                    .background(colors.surfaceContainerHigh),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(
                        start = BookclubSpace.s1,
                        end = BookclubSpace.s1,
                        top = BookclubSpace.stackXs,
                        bottom = BookclubSpace.s1,
                    ),
                horizontalArrangement = Arrangement.spacedBy(BookclubSpace.tightGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val selected = item.tab == selection
                    val tint = if (selected) colors.primary else colors.onSurfaceVariant
                    Column(
                        modifier = Modifier
                            .testTag("tab.${item.tab.name.lowercase()}")
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .bookclubSelectable(
                                selected = selected,
                                role = Role.Tab,
                                shape = RoundedCornerShape(BookclubRadius.pill),
                                onClick = { onSelect(item.tab) },
                            )
                            .background(
                                if (selected) colors.primaryTint10 else Color.Transparent,
                                RoundedCornerShape(BookclubRadius.pill),
                            )
                            .padding(vertical = BookclubSpace.micro),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(
                            BookclubSpace.inlineIconLabel,
                            Alignment.CenterVertically,
                        ),
                    ) {
                        Icon(
                            imageVector = if (selected) item.selectedIcon else item.icon,
                            contentDescription = null,
                            modifier = Modifier.size(BookclubIconSize.large),
                            tint = tint,
                        )
                        Text(
                            item.label,
                            modifier = Modifier.fillMaxWidth(),
                            style = BookclubThemeValues.type.labelSmall,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
