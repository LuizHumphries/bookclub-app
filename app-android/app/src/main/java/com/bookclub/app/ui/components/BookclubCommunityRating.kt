package com.bookclub.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.font.FontWeight
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.communitynotes.CommunityRating
import com.bookclub.app.ui.theme.BookclubIconSize
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/**
 * What Bookclub readers think of a book, as its own element: a cobalt-tinted rounded
 * rectangle that opens with the book icon, then the star value and the voter count. It is not
 * a [BookclubStatusBadge]: that pill is reserved for status facts and the amber one beside
 * it is Google's rating. Drawn only when the API sent a rating; there is no zero state.
 * One accessibility element, because the label, value and count are one sentence.
 */
@Composable
fun BookclubCommunityRating(
    rating: CommunityRating,
    copy: ProductCopy,
    language: ProductLanguage,
    modifier: Modifier = Modifier,
    /** Reader dots, a star and the average with no fill, for rows that sit beside a tonal button. */
    inline: Boolean = false,
) {
    val colors = BookclubThemeValues.colors
    if (inline) {
        Row(
            modifier = modifier
                .heightIn(min = BookclubIconSize.small)
                .clearAndSetSemantics {
                    contentDescription = communityRatingAccessibility(rating, copy, language)
                    testTag = "community-rating"
                },
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Reader dots say "other readers" without a label; the count lives on the details view.
            Row(horizontalArrangement = Arrangement.spacedBy(-BookclubSpace.inlineIconLabel)) {
                listOf(colors.primaryFixed, colors.tertiaryContainer, colors.secondaryContainer).forEach { tint ->
                    Box(Modifier.size(BookclubIconSize.small).clip(CircleShape).background(tint))
                }
            }
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                modifier = Modifier.size(BookclubIconSize.extraSmall),
                tint = colors.primary,
            )
            Text(
                communityRatingAverageText(rating.average, language),
                style = BookclubThemeValues.type.labelBold,
                color = colors.onSurface,
            )
        }
        return
    }
    Row(
        modifier = modifier
            .heightIn(min = BookclubSpace.badgeHeight)
            .clip(RoundedCornerShape(BookclubRadius.small))
            .background(colors.primaryFixed)
            .padding(horizontal = BookclubSpace.stackSm, vertical = BookclubSpace.inlineIconLabel)
            .clearAndSetSemantics {
                contentDescription = communityRatingAccessibility(rating, copy, language)
                testTag = "community-rating"
            },
        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.inlineIconLabel),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = BookclubThemeValues.type.labelSmall
        val color = colors.onPrimaryFixedVariant
        Text(
            copy.text("communityRatingMark", language),
            style = style,
            color = color,
            fontWeight = FontWeight.Bold,
        )
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = null,
            modifier = Modifier.size(BookclubIconSize.extraSmall),
            tint = color,
        )
        Text(
            "${communityRatingAverageText(rating.average, language)} \u00B7 ${communityRatingVotersText(rating.count, copy, language)}",
            style = style,
            color = color,
        )
    }
}

internal fun communityRatingAverageText(average: Double, language: ProductLanguage): String =
    java.text.NumberFormat.getNumberInstance(java.util.Locale.forLanguageTag(language.tag)).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 1
    }.format(average)

internal fun communityRatingVotersText(count: Int, copy: ProductCopy, language: ProductLanguage): String =
    copy.text(
        "communityRatingVoters",
        language,
        variant = if (count == 1) 1 else 2,
        parameters = mapOf("count" to count.toString()),
    )

internal fun communityRatingAccessibility(
    rating: CommunityRating,
    copy: ProductCopy,
    language: ProductLanguage,
): String = copy.text(
    "communityRatingAccessibility",
    language,
    parameters = mapOf(
        "value" to communityRatingAverageText(rating.average, language),
        "communityRatingVoters(count)" to communityRatingVotersText(rating.count, copy, language),
    ),
)
