package com.bookclub.app.feature.library.components

import com.bookclub.app.ui.theme.BookclubLibraryCardMetric

/** Android counterpart of iOS `libraryGridColumns`; Compose lays out those columns as weighted Rows. */
internal val libraryGridColumns: Int
    get() = BookclubLibraryCardMetric.gridColumnCount
