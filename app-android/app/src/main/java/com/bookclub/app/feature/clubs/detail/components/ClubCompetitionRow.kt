package com.bookclub.app.feature.clubs.detail.components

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
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.core.copy.clubLeaderboardRank
import com.bookclub.app.feature.clubs.models.APIClubMembership
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.theme.BookclubLayout
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** One standing in the club competition: rank, member and tracked pages, with the leader highlighted. */
@Composable
internal fun ClubCompetitionRow(
    rank: Int,
    pages: Long,
    membership: APIClubMembership?,
    highlightsLeader: Boolean,
    copy: BookclubCopy,
) {
    val name = membership?.user?.let { if (it.isRestricted) copy.text("clubMemberRestrictedFallback") else it.name } ?: copy.text("clubMemberFallback")
    Box(modifier = Modifier.fillMaxWidth()) {
        if (highlightsLeader && rank == 1) {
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
            ClubAvatarSlot(rank, name, membership?.user?.id ?: membership?.id.orEmpty(), membership?.user?.avatarPreset.takeUnless { membership?.user?.isRestricted == true },
                copy.clubLeaderboardRank(rank), highlightsLeader)
            Text(
                name,
                modifier = Modifier.weight(1f),
                style = BookclubThemeValues.type.bodyMedium,
                color = if (highlightsLeader && rank == 1) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
            )
            Text(
                copy.text("clubPages", parameters = mapOf("pages" to pages.toString())),
                style = BookclubThemeValues.type.labelBold.copy(fontFeatureSettings = "tnum"),
                color = if (highlightsLeader && rank == 1) BookclubThemeValues.grades.goldDeep else BookclubThemeValues.colors.onSurface,
            )
        }
    }
}
