package com.bookclub.app.feature.clubs.detail

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.bookclub.app.R
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubMembership
import com.bookclub.app.feature.clubs.models.displayName
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One standing in the club competition: rank, member and tracked pages, with the leader highlighted. */
@Composable
internal fun ClubCompetitionRow(
    rank: Int,
    pages: Int,
    membership: ClubMembership?,
    highlightsLeader: Boolean,
    copy: ProductCopy,
    language: ProductLanguage,
) {
    val name = membership?.user?.displayName(copy, language) ?: copy.text("clubMemberFallback", language)
    Box(modifier = Modifier.fillMaxWidth()) {
        if (highlightsLeader) {
            Box(modifier = Modifier.matchParentSize()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(BookclubSpace.clubArtworkWidth)
                        .fillMaxHeight(),
                ) {
                    Image(
                        painter = painterResource(R.drawable.club_reading_book),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                        alpha = BookclubLayout.leaderboardFirstRankAlpha,
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    0f to BookclubThemeValues.colors.surfaceContainerLowest,
                                    BookclubLayout.heroFadeStartFraction to Color.Transparent,
                                    1f to Color.Transparent,
                                )
                            )
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = BookclubSpace.cardPaddingLg,
                vertical = BookclubSpace.stackSm,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter),
        ) {
            Box(modifier = Modifier.size(BookclubSpace.avatarDefault), contentAlignment = Alignment.CenterStart) {
                Text(
                    "$rank",
                    modifier = Modifier.offset(x = -BookclubSpace.stackSm),
                    style = BookclubThemeValues.type.headlineMedium,
                    color = if (highlightsLeader) {
                        BookclubThemeValues.colors.primary.copy(alpha = BookclubLayout.leaderboardFirstRankAlpha)
                    } else {
                        BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = BookclubLayout.leaderboardRankAlpha)
                    },
                )
                BookclubAvatar(name, if (membership?.user?.isRestricted == true) "" else membership?.user?.id.orEmpty(), membership?.user?.visibleAvatarPreset, size = BookclubSpace.avatarDefault)
            }
            Text(
                name,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.bodyMedium,
                color = if (highlightsLeader && rank == 1) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
            )
            Text(
                copy.text("clubPages", language, parameters = mapOf("pages" to pages.toString())),
                style = BookclubThemeValues.type.labelBold.copy(fontFeatureSettings = "tnum"),
                color = if (highlightsLeader && rank == 1) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
            )
        }
    }
}
