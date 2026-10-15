import SwiftUI

/// Every member's entry for the selected tab, five per page, so the club page itself
/// only ever shows one. The nested report and full-review sheets are attached by the
/// screen, which owns what they present. Android counterpart: `ClubEntriesSheet`.
struct ClubEntriesSheet: View {
    static let pageSize = 5

    let entries: [APIClubBookShared]
    let kind: UserBookAnnotationKind
    let copy: BookclubCopy
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    @Binding var page: Int
    let onOpenReview: (APIClubBookShared, APIClubBookAnnotation) -> Void
    let onReport: (APIClubBookAnnotation) -> Void
    let onDone: () -> Void

    private var pageCount: Int {
        max(1, (entries.count + Self.pageSize - 1) / Self.pageSize)
    }

    var body: some View {
        let current = min(max(page, 1), pageCount)
        let start = (current - 1) * Self.pageSize
        let pageEntries = Array(entries.dropFirst(start).prefix(Self.pageSize))
        NavigationStack {
            ScrollViewReader { proxy in
                BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                    VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                        Color.clear.frame(height: 0).id("club.entries.sheet.top")
                        ForEach(pageEntries) { entry in
                            ClubVaultEntry(
                                entry: entry,
                                kind: kind,
                                copy: copy,
                                isViewer: entry.membershipId == viewerMembershipID,
                                viewerRating: viewerRating,
                                viewerTrackedPages: viewerTrackedPages,
                                reviewDisplay: .preview(open: { annotation in
                                    onOpenReview(entry, annotation)
                                }),
                                onReport: onReport
                            )
                        }
                        if pageCount > 1 {
                            ClubEntriesPager(
                                copy: copy,
                                page: current,
                                pageCount: pageCount,
                                onPrevious: { page = current - 1 },
                                onNext: { page = current + 1 }
                            )
                        }
                    }
                }
                .onChange(of: page) {
                    proxy.scrollTo("club.entries.sheet.top", anchor: .top)
                }
            }
            .navigationTitle(kind == .review ? copy.bookTabReviews : copy.bookTabNotes)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { onDone() }
                }
            }
        }
    }
}
