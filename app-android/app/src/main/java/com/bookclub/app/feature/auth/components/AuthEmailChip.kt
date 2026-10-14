package com.bookclub.app.feature.auth.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.bookclub.app.ui.theme.BookclubRadius
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** The address the verification mail went to, in a pill. Stateless leaf. */
@Composable
internal fun AuthEmailChip(email: String) {
    Surface(
        shape = RoundedCornerShape(BookclubRadius.pill),
        color = BookclubThemeValues.colors.primaryFixed,
        contentColor = BookclubThemeValues.colors.onPrimaryFixedVariant,
    ) {
        Text(
            email,
            modifier = Modifier.padding(
                horizontal = BookclubSpace.cardPadding,
                vertical = BookclubSpace.stackSm,
            ),
            style = BookclubThemeValues.type.labelBold,
        )
    }
}
