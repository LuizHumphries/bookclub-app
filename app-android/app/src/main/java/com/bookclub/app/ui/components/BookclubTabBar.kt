package com.bookclub.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookclub.app.app.AppTab
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubMotion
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
                    .background(colors.outlineVariant),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = BookclubSpace.tabBarHeight)
                    .navigationBarsPadding()
                    .padding(horizontal = BookclubSpace.s1, vertical = BookclubSpace.micro),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                items.forEach { item ->
                    val selected = item.tab == selection
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) {
                            BookclubLayout.fullAlpha
                        } else {
                            BookclubLayout.inactiveTabIconScale
                        },
                        animationSpec = tween(
                            durationMillis = BookclubMotion.baseMillis,
                            easing = BookclubMotion.pressEasing,
                        ),
                        label = "tab-icon-scale",
                    )
                    Column(
                        modifier = Modifier
                            .testTag("tab.${item.tab.name.lowercase()}")
                            .weight(1f)
                            .bookclubSelectable(
                                selected = selected,
                                role = Role.Tab,
                                shape = RoundedCornerShape(BookclubRadius.pill),
                                onClick = { onSelect(item.tab) },
                            ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(BookclubSpace.tabIndicatorWidth)
                                .height(BookclubSpace.tabIndicatorHeight)
                                .background(
                                    if (selected) colors.primaryFixed else Color.Transparent,
                                    RoundedCornerShape(BookclubRadius.pill),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) item.selectedIcon else item.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(BookclubIconSize.tab)
                                    .scale(iconScale),
                                tint = if (selected) colors.onPrimaryFixedVariant else colors.onSurfaceVariant,
                            )
                        }
                        Text(
                            item.label,
                            modifier = Modifier.fillMaxWidth(),
                            style = BookclubThemeValues.type.labelSmall,
                            color = if (selected) colors.primary else colors.onSurfaceVariant,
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
