package com.bookclub.app.ui

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.bookclub.app.R
import com.bookclub.app.ui.theme.BookclubClubReactionCardColor
import com.bookclub.app.ui.theme.BookclubClubReactionCardMetric
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubShadows
import com.bookclub.app.ui.theme.BookclubThemeValues

internal fun clubReactionLabelOpacity(increasedContrast: Boolean): Float =
    if (increasedContrast) {
        BookclubClubReactionCardColor.opaqueLabelOpacity
    } else {
        BookclubClubReactionCardColor.labelOpacity
    }

/** Decorative Club-reaction artwork with a localized capsule label; the containing surface owns navigation. */
@Composable
internal fun ClubReactionsCard(
    label: String,
    modifier: Modifier = Modifier,
    artwork: Int = R.drawable.club_reactions_card,
    artworkAlignmentY: Float = BookclubClubReactionCardMetric.artworkAlignmentY,
) {
    val context = LocalContext.current
    val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val labelOpacity = clubReactionLabelOpacity(
        increasedContrast = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA &&
            accessibilityManager?.isHighContrastTextEnabled == true,
    )
    val cardShape = RoundedCornerShape(BookclubRadius.card)
    val labelShape = RoundedCornerShape(BookclubRadius.pill)
    val cardShadow = BookclubShadows.clubReactionCard()
    val labelShadow = BookclubShadows.clubReactionLabel()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = BookclubClubReactionCardMetric.minimumHeight)
            .graphicsLayer {
                shadowElevation = cardShadow.elevation.toPx()
                ambientShadowColor = cardShadow.color
                spotShadowColor = cardShadow.color
                shape = cardShape
                clip = false
            }
            .clip(cardShape)
            .background(BookclubClubReactionCardColor.fallback),
    ) {
        Image(
            painter = painterResource(artwork),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(
                horizontalBias = BookclubClubReactionCardMetric.artworkAlignmentX,
                verticalBias = artworkAlignmentY,
            ),
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    BookclubClubReactionCardColor.overlay.copy(
                        alpha = BookclubClubReactionCardColor.veilOpacity,
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            BookclubClubReactionCardMetric.fadeStartLocation to BookclubClubReactionCardColor.overlay.copy(
                                alpha = BookclubClubReactionCardColor.fadeStartOpacity,
                            ),
                            BookclubClubReactionCardMetric.fadeEndLocation to BookclubClubReactionCardColor.overlay.copy(
                                alpha = BookclubClubReactionCardColor.fadeEndOpacity,
                            ),
                        ),
                    ),
                ),
        )
        StaticClubReactionLabel(
            label = label,
            opacity = labelOpacity,
            shape = labelShape,
            shadowElevation = labelShadow.elevation,
            shadowColor = labelShadow.color,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = BookclubClubReactionCardMetric.labelInset,
                    bottom = BookclubClubReactionCardMetric.labelInset,
                ),
        )
    }
}

@Composable
private fun StaticClubReactionLabel(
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
