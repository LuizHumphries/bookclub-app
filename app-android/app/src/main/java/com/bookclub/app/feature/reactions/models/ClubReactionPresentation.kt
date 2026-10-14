package com.bookclub.app.feature.reactions.models

import com.bookclub.app.ui.theme.BookclubClubReactionCardColor

internal fun clubReactionLabelOpacity(increasedContrast: Boolean): Float =
    if (increasedContrast) {
        BookclubClubReactionCardColor.opaqueLabelOpacity
    } else {
        BookclubClubReactionCardColor.labelOpacity
    }
