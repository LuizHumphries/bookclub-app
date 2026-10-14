package com.bookclub.app.feature.reactions.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.ui.Modifier
import com.bookclub.app.core.copy.ProductCopy
import com.bookclub.app.core.copy.ProductLanguage
import com.bookclub.app.core.product.reactions.ReactionsScope
import com.bookclub.app.ui.components.BookclubNotice
import com.bookclub.app.ui.components.BookclubRetryNotice
import com.bookclub.app.ui.theme.BookclubSpace

/** Club, owner-actions, personal and feed error notices shown above the feed. */
internal fun LazyListScope.reactionsErrorItems(
    copy: ProductCopy,
    language: ProductLanguage,
    scope: ReactionsScope,
    userBookId: String?,
    sharedError: String?,
    ownerActionsFailed: Boolean,
    personalError: String?,
    pageFeedError: String?,
    pageFeedErrorKey: String,
    onRetryOwnerActions: () -> Unit,
    onRetryFeed: () -> Unit,
) {
    sharedError?.let { error ->
        if (scope == ReactionsScope.Club) {
            item(key = "reactions-club-error") {
                BookclubNotice(
                    text = error,
                    isError = true,
                    modifier = Modifier.padding(top = BookclubSpace.stackSm),
                )
            }
        }
    }
    if (scope == ReactionsScope.Club && ownerActionsFailed) {
        item(key = "reactions-owner-actions-error-$userBookId") {
            BookclubRetryNotice(
                text = copy.text("reactionsLoadFailed", language),
                retryLabel = copy.text("libraryRetry", language),
                onRetry = onRetryOwnerActions,
                modifier = Modifier.padding(top = BookclubSpace.stackSm),
            )
        }
    }
    if (scope == ReactionsScope.Yours) {
        userBookId?.let { userBookID ->
            personalError?.let { error ->
                item(key = "reactions-personal-error-$userBookID") {
                    BookclubNotice(
                        text = error,
                        isError = true,
                        modifier = Modifier.padding(top = BookclubSpace.stackSm),
                    )
                }
            }
        }
    }
    pageFeedError?.let { error ->
        item(key = "page-reactions-feed-error-$pageFeedErrorKey") {
            BookclubRetryNotice(
                text = error,
                retryLabel = copy.text("libraryRetry", language),
                onRetry = onRetryFeed,
                modifier = Modifier.padding(top = BookclubSpace.stackSm),
            )
        }
    }
}
