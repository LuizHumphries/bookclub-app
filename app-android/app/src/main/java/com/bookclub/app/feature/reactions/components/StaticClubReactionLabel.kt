package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.ui.theme.BookclubClubReactionCardColor
import com.bookclub.app.ui.theme.BookclubClubReactionCardMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun StaticClubReactionLabel(
    label: String,
    opacity: Float,
    shape: RoundedCornerShape,
    shadowElevation: androidx.compose.ui.unit.Dp,
    shadowColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                this.shadowElevation = shadowElevation.toPx()
                ambientShadowColor = shadowColor
                spotShadowColor = shadowColor
                this.shape = shape
                clip = false
            }
            .background(
                BookclubClubReactionCardColor.labelFill.copy(alpha = opacity),
                shape,
            )
            .heightIn(min = BookclubClubReactionCardMetric.labelMinimumHeight)
            .padding(horizontal = BookclubClubReactionCardMetric.labelHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.micro),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = BookclubThemeValues.type.clubReactionAction,
                color = BookclubClubReactionCardColor.labelInk,
                textAlign = TextAlign.Center,
            )
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = BookclubClubReactionCardColor.labelInk,
                modifier = Modifier.size(BookclubIconSize.small),
            )
        }
    }
}
