package com.bookclub.app.feature.communitynotes

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.userbook.AnnotationKind

@Composable
internal fun CommunityKindTabs(
    selected: String,
    copy: ProductCopy,
    language: ProductLanguage,
    onSelect: (String) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().testTag("community-notes.tab")) {
        listOf(AnnotationKind.NOTE to "bookTabNotes", AnnotationKind.REVIEW to "bookTabReviews")
            .forEachIndexed { index, (kind, key) ->
                SegmentedButton(
                    selected = selected == kind,
                    onClick = { onSelect(kind) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                ) { Text(copy.text(key, language)) }
            }
    }
}
