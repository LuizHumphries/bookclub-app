package com.bookclub.app.feature.communitynotes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import com.bookclub.app.ui.LocalBookCommunityServices

@Composable
internal fun BookCommunityNotesSection(bookID: String) {
    LocalBookCommunityServices.current?.let { services ->
        key(bookID) { CommunityNotesSection(bookID, services) }
    }
}
