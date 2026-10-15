import SwiftUI

/// What the club has said, opened up: the paged entries sheet, the full review over it,
/// and the report form. A report opens from whichever sheet is on top, since a sheet
/// cannot stack from its parent.
struct ClubVaultEntrySheets: ViewModifier {
    let clubID: String
    let clubBookID: String
    let service: ClubService
    let copy: BookclubCopy
    let entries: [APIClubBookShared]
    let kind: UserBookAnnotationKind
    let viewerMembershipID: String?
    let viewerRating: Double?
    let viewerTrackedPages: Int?
    let safetyReportAnnotation: APIClubBookAnnotation?
    @Binding var isShowingSafetyReport: Bool
    @Binding var isShowingAllEntries: Bool
    @Binding var openedReview: OpenedClubReview?
    @Binding var page: Int
    let onReport: (APIClubBookAnnotation) -> Void

    private func reportBinding(inEntriesSheet: Bool) -> Binding<Bool> {
        Binding(
            get: { isShowingSafetyReport && isShowingAllEntries == inEntriesSheet },
            set: { isShowingSafetyReport = $0 }
        )
    }

    private var reportSheet: some View {
        ClubVaultSafetyReportSheet(
            clubID: clubID,
            clubBookID: clubBookID,
            annotation: safetyReportAnnotation,
            service: service
        )
    }

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: reportBinding(inEntriesSheet: false)) {
                reportSheet
            }
            .sheet(isPresented: $isShowingAllEntries) {
                ClubEntriesSheet(
                    entries: entries,
                    kind: kind,
                    copy: copy,
                    viewerMembershipID: viewerMembershipID,
                    viewerRating: viewerRating,
                    viewerTrackedPages: viewerTrackedPages,
                    page: $page,
                    onOpenReview: { entry, annotation in
                        openedReview = OpenedClubReview(entry: entry, annotationID: annotation.id)
                    },
                    onReport: onReport,
                    onDone: { isShowingAllEntries = false }
                )
                .sheet(isPresented: reportBinding(inEntriesSheet: true)) {
                    reportSheet
                }
                .sheet(item: $openedReview) { opened in
                    ClubOpenedReviewSheet(
                        opened: opened,
                        copy: copy,
                        viewerMembershipID: viewerMembershipID,
                        viewerRating: viewerRating,
                        viewerTrackedPages: viewerTrackedPages,
                        onReport: onReport,
                        onDone: { openedReview = nil }
                    )
                }
                .bookclubSheet([.large])
                .accessibilityIdentifier("club.entries.sheet")
            }
    }
}
