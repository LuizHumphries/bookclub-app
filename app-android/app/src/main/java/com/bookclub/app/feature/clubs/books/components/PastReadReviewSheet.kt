package com.bookclub.app.feature.clubs.books.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.bookclub.app.core.copy.BookclubCopy
import com.bookclub.app.feature.clubs.services.contract.APIPastReadReview
import com.bookclub.app.ui.LocalBookclubTaskScope
import com.bookclub.app.ui.LocalDismiss
import com.bookclub.app.ui.components.*
import com.bookclub.app.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PastReadReviewSheet(reviews: List<APIPastReadReview>, copy: BookclubCopy, isLoading: Boolean,
    errorMessage: String?, resolvingReviewID: String?, onRetry: () -> Unit, onResolve: suspend (APIPastReadReview, String) -> Unit) {
    val dismiss = LocalDismiss.current
    val scope = LocalBookclubTaskScope.current
    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(copy.text("clubPastReadReviewTitle"), style = BookclubThemeValues.type.labelBold) },
        actions = { TextButton(onClick = dismiss) { Text(copy.cancelAction, style = BookclubThemeValues.type.labelBold) } }) }) { insets ->
        Box(Modifier.padding(insets)) {
            BookclubPage(flow = BookclubPageFlow.Form, backdrop = PageBackdrop.None, topPadding = BookclubSpace.s2) {
                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                    Text(copy.text("clubPastReadReviewTitle"), style = BookclubThemeValues.type.headlineLarge)
                    Text(copy.text("clubPastReadReviewSubtitle"), style = BookclubThemeValues.type.bodyMedium, color = BookclubThemeValues.colors.onSurfaceVariant)
                }
                when {
                    isLoading && reviews.isEmpty() -> Column { CircularProgressIndicator(color = BookclubThemeValues.colors.primary); Text(copy.text("clubPastReadReviewLoading")) }
                    errorMessage != null && reviews.isEmpty() -> {
                        BookclubNotice(errorMessage, true)
                        BookclubButton(copy.text("clubPastReadReviewRetry"), onRetry, size = BookclubButtonSize.Medium, enabled = !isLoading, isLoading = isLoading)
                    }
                    reviews.isEmpty() -> BookclubEmptyState(copy.text("clubPastReadReviewEmpty"), copy.text("clubPastReadReviewSubtitle"), Icons.Outlined.CheckCircle, accent = BookclubThemeValues.accents.lagoon)
                    else -> {
                        if (errorMessage != null) {
                            BookclubNotice(errorMessage, true)
                            BookclubButton(copy.text("clubPastReadReviewRetry"), onRetry, variant = BookclubButtonVariant.Text, size = BookclubButtonSize.Medium, enabled = !isLoading, isLoading = isLoading)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                            reviews.forEach { review -> BookclubCard(contentPadding = BookclubSpace.cardPadding) {
                                Column(verticalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.gutter), verticalAlignment = Alignment.Top) {
                                        BookclubCover(review.book.title, review.book.coverURL, width = BookclubCoverMetric.mediumWidth)
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BookclubSpace.micro)) {
                                            Text(review.book.title, style = BookclubThemeValues.type.headlineSmall)
                                            Text(review.book.authorLine, style = BookclubThemeValues.type.labelSmall, color = BookclubThemeValues.colors.onSurfaceVariant)
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(BookclubSpace.stackSm)) {
                                        BookclubButton(copy.text("clubPastReadReviewRead"), { scope.launch { onResolve(review, "read") } }, Modifier.weight(1f),
                                            variant = if (review.isRead) BookclubButtonVariant.Solid else BookclubButtonVariant.Tonal,
                                            size = BookclubButtonSize.Medium, isLoading = resolvingReviewID == review.id, enabled = resolvingReviewID == null)
                                        BookclubButton(copy.text("clubPastReadReviewNotRead"), { scope.launch { onResolve(review, "not_read") } }, Modifier.weight(1f),
                                            variant = if (review.isRead) BookclubButtonVariant.Tonal else BookclubButtonVariant.Solid,
                                            size = BookclubButtonSize.Medium, isLoading = resolvingReviewID == review.id, enabled = resolvingReviewID == null)
                                    }
                                }
                            } }
                        }
                    }
                }
            }
        }
    }
}
