import SwiftUI

/// A titled block of the club detail: the section header over its content. Slot
/// component, so every section shares one header-to-content rhythm.
struct ClubDetailSection<Content: View>: View {
    let title: String
    var count: Int?
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title, count: count)

            content()
        }
    }
}
