import SwiftUI
struct LibraryStatsAction: View {
    let copy: BookclubCopy
    let onOpen: () -> Void
    var body: some View {
        Button(action: onOpen) { Label(copy.advancedStatsTitle, systemImage: "chart.bar") }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md)).accessibilityIdentifier("library.stats.open")
    }
}
