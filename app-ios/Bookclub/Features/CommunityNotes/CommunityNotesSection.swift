import SwiftUI

struct CommunityNotesSection: View {
    let services: BookCommunityServices

    @Environment(AppSettings.self) private var settings
    @State private var model: CommunityNotesModel
    @State private var reportTarget: SafetyReportTarget?
    @State private var openedReview: CommunityNote?
    @State private var isShowingAll = false

    /// The page shows the first review; the rest lives in a sheet so a popular book does not
    /// turn its own screen into a feed.
    static let reviewPreviewCount = 1

    init(bookID: String, services: BookCommunityServices) {
        self.services = services
        let notes = services.notes
        _model = State(
            initialValue: CommunityNotesModel(bookID: bookID) { id, page, limit in
                try await notes.communityNotes(bookID: id, page: page, limit: limit, kind: .review)
            }
        )
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.communityNotesTitle)
            Text(copy.communityNotesIntro)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            CommunityNotesInlineContent(
                model: model,
                inlineCount: Self.reviewPreviewCount,
                copy: copy,
                onSeeMore: { model.resetSheet(); isShowingAll = true },
                onOpenReview: { openedReview = $0 },
                onReport: report
            )
        }
        .accessibilityIdentifier("community-notes")
        .task { await model.reload() }
        .sheet(item: reportTargetBinding(inNotesSheet: false)) { target in
            SafetyReportSheet(target: target, service: services.safety)
        }
        .sheet(item: openedReviewBinding(inNotesSheet: false)) { note in
            openedReviewSheet(note)
        }
        .sheet(isPresented: $isShowingAll) {
            allNotesSheet
        }
    }

    private func report(_ note: CommunityNote) {
        reportTarget = .communityNote(bookID: model.bookID, noteID: note.noteID)
    }

    /// A report opens from whichever presenter is on top, since a sheet cannot stack from its parent.
    private func reportTargetBinding(inNotesSheet: Bool) -> Binding<SafetyReportTarget?> {
        Binding(
            get: { isShowingAll == inNotesSheet ? reportTarget : nil },
            set: { reportTarget = $0 }
        )
    }

    private func openedReviewBinding(inNotesSheet: Bool) -> Binding<CommunityNote?> {
        Binding(
            get: { isShowingAll == inNotesSheet ? openedReview : nil },
            set: { openedReview = $0 }
        )
    }

    private func openedReviewSheet(_ note: CommunityNote) -> some View {
        CommunityNotesReviewSheet(note: note, copy: copy, onDone: { openedReview = nil }, onReport: report)
    }

    private var allNotesSheet: some View {
        CommunityNotesAllSheet(
            model: model,
            copy: copy,
            onDone: { isShowingAll = false },
            onOpenReview: { openedReview = $0 },
            onReport: report
        )
        .sheet(item: reportTargetBinding(inNotesSheet: true)) { target in
            SafetyReportSheet(target: target, service: services.safety)
        }
        .sheet(item: openedReviewBinding(inNotesSheet: true)) { note in
            openedReviewSheet(note)
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("community-notes.sheet")
    }
}
