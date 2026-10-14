package com.bookclub.app.feature.sharedreading

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.clubs.ClubBook
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

@Composable
internal fun SharedReadingPollSetupContent(candidates: List<ClubBook>, copy: ProductCopy, language: ProductLanguage, error: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd)) {
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s1)) {
            Text(copy.text("sharedReadingPollSetupTitle", language), style = BookclubThemeValues.type.headlineLarge, modifier = Modifier.semantics { heading() })
            Text(copy.text("sharedReadingPollSetupBody", language), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
        }
        if (error != null) BookclubNotice(error, true)
        if (candidates.size < 2) BookclubNotice(copy.text("sharedReadingPollNeedsBooks", language), false)
        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
            candidates.forEach { SharedReadingBookOption(it) }
        }
    }
}
