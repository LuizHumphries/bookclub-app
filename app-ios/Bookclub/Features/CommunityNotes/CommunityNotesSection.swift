import SwiftUI

struct CommunityNotesSection: View {
    let services: BookCommunityServices

    @Environment(AppSettings.self) private var settings
    @State private var noteModel: CommunityNotesModel
    @State private var reviewModel: CommunityNotesModel
    @State private var tab: UserBookAnnotationKind = .note
    @State private var reportTarget: SafetyReportTarget?
    @State private var openedReview: CommunityNote?
    @State private var isShowingAll = false

    /// The page shows a handful of notes and a single review; the rest lives in a sheet so
    /// a popular book does not turn its own screen into a feed.
    static let previewCount = 3
    static let reviewPreviewCount = 1

    private var model: CommunityNotesModel { tab == .review ? reviewModel : noteModel }
    private var inlineCount: Int { tab == .review ? Self.reviewPreviewCount : Self.previewCount }

    init(bookID: String, services: BookCommunityServices) {
        self.services = services
        let notes = services.notes
        _noteModel = State(
            initialValue: CommunityNotesModel(bookID: bookID) { id, page, limit in
                try await notes.communityNotes(bookID: id, page: page, limit: limit, kind: .note)
            }
        )
        _reviewModel = State(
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
                noteModel: noteModel,
                reviewModel: reviewModel,
                tab: $tab,
                inlineCount: inlineCount,
                copy: copy,
                onSeeMore: { model.resetSheet(); isShowingAll = true },
                onOpenReview: { openedReview = $0 },
                onReport: report
            )
        }
        .accessibilityIdentifier("community-notes")
        .task {
            async let notes: Void = noteModel.reload()
            async let reviews: Void = reviewModel.reload()
            _ = await (notes, reviews)
        }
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
            tab: $tab,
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
