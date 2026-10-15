package com.bookclub.app.feature.streak

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.ui.components.BookclubButton
import com.bookclub.app.ui.theme.BookclubReadingVolumeMarker
import com.bookclub.app.ui.theme.BookclubSpace
import com.bookclub.app.ui.theme.BookclubThemeValues

/** What the Some / More / Lots day markers mean: the marker art, its label and its page range. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun StreakInfoSheet(copy: ProductCopy, language: ProductLanguage, onDismiss: () -> Unit) {
    val colors = BookclubThemeValues.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        modifier = Modifier.testTag("home.streak.info.sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BookclubSpace.containerMargin)
                .padding(bottom = BookclubSpace.containerMargin),
            verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackMd),
        ) {
            Text(
                copy.text("streakInfoTitle", language),
                style = BookclubThemeValues.type.headlineSmall,
                color = colors.onSurface,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                copy.text("streakInfoIntro", language),
                style = BookclubThemeValues.type.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.s2)) {
                BookclubReadingVolumeMarker.entries.forEach { marker ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clearAndSetSemantics { contentDescription = streakLegendSpoken(marker, copy, language) }
                            .testTag("home.streak.info.${marker.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BookclubSpace.s1),
                    ) {
                        Image(
                            painter = painterResource(streakMarkerDrawable(marker, BookclubThemeValues.isDarkTheme)),
                            contentDescription = null,
                            modifier = Modifier.size(BookclubReadingVolumeMarker.SIZE_DP.dp),
                        )
                        Column {
                            Text(
                                copy.text("readingVolumeLabel", language, variant = marker.ordinal + 1),
                                style = BookclubThemeValues.type.labelBold,
                                color = colors.onSurface,
                            )
                            Text(
                                streakVolumeDetail(marker, copy, language),
                                style = BookclubThemeValues.type.bodyMedium,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            BookclubButton(
                copy.text("doneAction", language),
                onClick = onDismiss,
                modifier = Modifier.testTag("home.streak.info.done"),
            )
        }
    }
}
