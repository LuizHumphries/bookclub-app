package com.bookclub.app.core.product

import com.bookclub.app.core.network.OperationId

enum class ReadingTransition(val operation: OperationId) {
    Complete(OperationId.COMPLETE_READING_RECORD),
    Pause(OperationId.PAUSE_READING_RECORD),
    Resume(OperationId.RESUME_READING_RECORD),
    Abandon(OperationId.ABANDON_READING_RECORD),
    Reset(OperationId.RESET_READING_RECORD),
}
