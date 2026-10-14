import SwiftUI

struct HomeReadingCarousel: View {
    let readings: [LibraryBook]
    let store: LibraryStore
    let copy: BookclubCopy
    var namespace: Namespace.ID?
    let onNavigateToSearch: () -> Void
    let onOpenBook: (String) -> Void
    let onFinish: (BookclubCompletionStats) -> Void

    @State private var selectedID: String?

    private var itemIDs: [String] { readings.map(\.id) }

    private var selectedIndex: Int {
        guard let selectedID, let index = itemIDs.firstIndex(of: selectedID) else { return 0 }
        return index
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            header
            content
        }
        .onAppear(perform: reconcileSelection)
        .onChange(of: itemIDs) { _, _ in reconcileSelection() }
    }

    private var header: some View {
        let adjust: ((AccessibilityAdjustmentDirection) -> Void)? = readings.count > 1
            ? { direction in moveSelection(direction) }
            : nil
        return HomeCarouselHeader(
            title: copy.homeReadingSection,
            count: readings.count,
            pageIndex: readings.count > 1 ? selectedIndex : nil,
            pageCount: readings.count > 1 ? readings.count : nil,
            pageAccessibility: readings.count > 1
                ? copy.homeCarouselPageAccessibility(selectedIndex + 1, readings.count)
                : nil,
            onAdjust: adjust
        )
    }

    @ViewBuilder
    private var content: some View {
        if readings.isEmpty {
            BookclubEmptyState(
                title: copy.homeNoReadingTitle,
                message: copy.homeNoReadingBody,
                glyph: "book.closed",
                accent: .cobalt
            ) {
                Button(copy.addFirstBook, action: onNavigateToSearch)
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md)
                    )
            }
            .withSideArt(.reading)
        } else if readings.count == 1, let reading = readings.first {
            readingCard(reading)
        } else {
            readingPager
        }
    }

    private func readingCard(_ reading: LibraryBook) -> some View {
        ReadingCard(
            reading: reading,
            store: store,
            copy: copy,
            namespace: namespace,
            onOpen: { onOpenBook(reading.id) },
            onFinish: onFinish
        )
    }

    private var readingPager: some View {
        HomeCarouselPager(items: readings, selectedID: $selectedID) { item in
            readingCard(item)
        }
    }

    private func reconcileSelection() {
        guard !itemIDs.isEmpty else {
            selectedID = nil
            return
        }
        if let selectedID, itemIDs.contains(selectedID) { return }
        selectedID = itemIDs[0]
    }

    private func moveSelection(_ direction: AccessibilityAdjustmentDirection) {
        guard itemIDs.count > 1 else { return }
        let next: Int
        switch direction {
        case .increment:
            next = min(selectedIndex + 1, itemIDs.count - 1)
        case .decrement:
            next = max(selectedIndex - 1, 0)
        @unknown default:
            return
        }
        selectedID = itemIDs[next]
    }
}
