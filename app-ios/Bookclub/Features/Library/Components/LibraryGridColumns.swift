import SwiftUI

let libraryGridColumns = Array(
    repeating: GridItem(
        .flexible(),
        spacing: BookclubLibraryCardMetric.gridGap,
        alignment: .top
    ),
    count: BookclubLibraryCardMetric.gridColumnCount
)
