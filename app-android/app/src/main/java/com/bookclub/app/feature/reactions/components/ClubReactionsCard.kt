package com.bookclub.app.feature.reactions.components

import android.content.Context
import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.bookclub.app.R
import com.bookclub.app.feature.reactions.models.clubReactionLabelOpacity
import com.bookclub.app.ui.theme.BookclubClubReactionCardColor
import com.bookclub.app.ui.theme.BookclubClubReactionCardMetric
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubShadows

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
