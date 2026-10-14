import SwiftUI

/// The paged horizontal strip shared by the Home reading and club carousels. Each page
/// slot stays the full container width so paging keeps snapping cleanly; the card is inset
/// within it so its soft shadow blurs into the gutter instead of being clipped square by
/// the scroll bounds or covered by the next card's edge.
struct HomeCarouselPager<Item: Identifiable, Card: View>: View where Item.ID == String {
    let items: [Item]
    @Binding var selectedID: String?
    @ViewBuilder let card: (Item) -> Card

    var body: some View {
        ScrollView(.horizontal) {
            HStack(alignment: .top, spacing: BookclubSpace.zero) {
                ForEach(items) { item in
                    card(item)
                        .padding(.horizontal, BookclubSpace.gutter)
                        .containerRelativeFrame(.horizontal)
                        .accessibilityHidden(item.id != selectedID)
                        .id(item.id)
                }
            }
            .scrollTargetLayout()
        }
        .scrollIndicators(.hidden)
        // Let the card shadow render past the scroll frame; otherwise the blur is
        // clipped to a hard rectangle on every edge.
        .scrollClipDisabled()
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $selectedID, anchor: .leading)
        .accessibilityElement(children: .contain)
    }
}
