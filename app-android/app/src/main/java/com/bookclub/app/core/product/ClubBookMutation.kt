package com.bookclub.app.core.product

import com.bookclub.app.core.network.OperationId

enum class ClubBookMutation(val operation: OperationId) {
    Archive(OperationId.ARCHIVE_CLUB_BOOK),
    Unarchive(OperationId.UNARCHIVE_CLUB_BOOK),
}
