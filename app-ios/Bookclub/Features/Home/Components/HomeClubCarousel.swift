import SwiftUI

struct HomeClubCarousel: View {
    let clubs: [ClubSummary]
    let copy: BookclubCopy
    let onNavigateToCreate: () -> Void
    let onOpenClub: (String) -> Void
    let onRequestReopen: (ClubSummary) -> Void

    @State private var selectedID: String?

    private var itemIDs: [String] { clubs.map(\.id) }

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
        let adjust: ((AccessibilityAdjustmentDirection) -> Void)? = clubs.count > 1
            ? { direction in moveSelection(direction) }
            : nil
        return HomeCarouselHeader(
            title: copy.homeClubSection,
            count: clubs.count,
            pageIndex: clubs.count > 1 ? selectedIndex : nil,
            pageCount: clubs.count > 1 ? clubs.count : nil,
            pageAccessibility: clubs.count > 1
                ? copy.homeCarouselPageAccessibility(selectedIndex + 1, clubs.count)
                : nil,
            onAdjust: adjust
        )
    }

    @ViewBuilder
    private var content: some View {
        if clubs.isEmpty {
            BookclubEmptyState(
                title: copy.noClubsTitle,
                message: copy.noClubsBody,
                glyph: "person.2",
                accent: .lagoon
            ) {
                Button(copy.clubsCreateAction, action: onNavigateToCreate)
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md)
                    )
            }
            .withSideArt(.club)
        } else if clubs.count == 1, let club = clubs.first {
            clubCard(club)
        } else {
            clubPager
        }
    }

    private func clubCard(_ club: ClubSummary) -> some View {
        ClubPaceCard(
            club: club,
            copy: copy,
            onOpen: { onOpenClub(club.id) },
            onRequestReopen: { onRequestReopen(club) }
        )
    }

    private var clubPager: some View {
        HomeCarouselPager(items: clubs, selectedID: $selectedID) { item in
            clubCard(item)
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
