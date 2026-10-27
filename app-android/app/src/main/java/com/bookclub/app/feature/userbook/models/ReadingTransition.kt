package com.bookclub.app.feature.userbook.models

import com.bookclub.app.core.network.OperationId

enum class ReadingTransition(val rawValue: String, val legacyMutationValue: String) {
    complete("complete", "Complete"),
    pause("pause", "Pause"),
    resume("resume", "Resume"),
    abandon("abandon", "Abandon"),
    reset("reset", "Reset");

    val operation: OperationId
        get() = when (this) {
            complete -> OperationId.COMPLETE_READING_RECORD
            pause -> OperationId.PAUSE_READING_RECORD
            resume -> OperationId.RESUME_READING_RECORD
            abandon -> OperationId.ABANDON_READING_RECORD
            reset -> OperationId.RESET_READING_RECORD
        }
}
