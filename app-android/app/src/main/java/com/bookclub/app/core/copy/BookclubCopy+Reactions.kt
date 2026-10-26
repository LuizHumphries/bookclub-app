package com.bookclub.app.core.copy

/** The source copy property delegates to the same localized reactions title. */
internal val BookclubCopy.clubReactionsTitle: String
    get() = text("reactionsTitle")
