import SwiftUI

/// The notes/reviews block: header with its add action, the tab picker, a preparation
/// error, and the list. Android counterpart: `ClubVaultNotesSection`.
struct ClubVaultNotesSection: View {
    let copy: BookclubCopy
    @Binding var tab: UserBookAnnotationKind
    let canAdd: Bool
    let addLabel: String
    let isPreparingFromHeader: Bool
    let preparationError: String?
    let isInitialLoad: Bool
    let errorMessage: String?
    let hasEntries: Bool
    let tabEntries: [APIClubBookShared]
    let isPreparingFromEmptyState: Bool
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    let onAddFromHeader: () -> Void
    let onAddFromEmptyState: () -> Void
    let onViewMore: () -> Void
    let onReport: (APIClubBookAnnotation) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            ClubVaultNotesHeader(
                copy: copy,
                tab: tab,
                canAdd: canAdd,
                addLabel: addLabel,
                isPreparing: isPreparingFromHeader,
                onAdd: onAddFromHeader
            )

            Picker(copy.bookNotesTitle, selection: $tab) {
                Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
                Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("club.annotations.tab")

            if let preparationError {
                BookclubNotice(text: preparationError, isError: true)
            }

            ClubVaultEntryList(
                copy: copy,
                tab: tab,
                isInitialLoad: isInitialLoad,
                errorMessage: errorMessage,
                hasEntries: hasEntries,
                tabEntries: tabEntries,
                canAdd: canAdd,
                addLabel: addLabel,
                isPreparingFromEmptyState: isPreparingFromEmptyState,
                viewerMembershipID: viewerMembershipID,
                viewerRating: viewerRating,
                viewerTrackedPages: viewerTrackedPages,
                onAdd: onAddFromEmptyState,
                onViewMore: onViewMore,
                onReport: onReport
            )
        }
    }
}
