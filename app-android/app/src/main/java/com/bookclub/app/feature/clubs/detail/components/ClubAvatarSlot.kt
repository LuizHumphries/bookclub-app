package com.bookclub.app.feature.clubs.detail.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.bookclub.app.ui.components.BookclubAvatar
import com.bookclub.app.ui.theme.*

@Composable
internal fun ClubAvatarSlot(rank: Int?, name: String, id: String, preset: String?, rankLabel: String?, highlightsLeader: Boolean) {
    Box(Modifier.size(BookclubSpace.tapTarget), contentAlignment = Alignment.CenterStart) {
        if (rank != null) Text(rank.toString(), style = BookclubThemeValues.type.headlineMedium,
            color = if (highlightsLeader && rank == 1) BookclubThemeValues.colors.primary.copy(alpha = BookclubLayout.leaderboardFirstRankAlpha) else BookclubThemeValues.colors.onSurfaceVariant.copy(alpha = BookclubLayout.leaderboardRankAlpha),
            modifier = Modifier.width(BookclubSpace.stackMd).offset(x = -BookclubSpace.stackSm).graphicsLayer {
                scaleX = BookclubTypeScale.leaderboardRank; scaleY = BookclubTypeScale.leaderboardRank; transformOrigin = TransformOrigin(0f, 0.5f)
            }.semantics { contentDescription = rankLabel.orEmpty() }, maxLines = 1)
        BookclubAvatar(name, id, preset, size = BookclubSpace.tapTarget)
    }
}
