package com.bookclub.app.feature.clubs.vault.models

import com.bookclub.app.feature.clubs.models.APIClubBookShared
import kotlin.math.roundToInt

class ClubVaultVerdicts(shared: List<APIClubBookShared>, viewerRating: Double?) {
    private val ratings = shared.mapNotNull { it.rating } + listOfNotNull(viewerRating)
    val histogram = (1..5).map { rung -> ratings.count { it.roundToInt().coerceIn(1, 5) == rung } }
    val count = ratings.size
    val average = if (count == 0) 0.0 else ratings.average()
    val spread = if (count == 0) 0.0 else ratings.max() - ratings.min()
}
