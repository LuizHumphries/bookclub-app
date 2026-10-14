import SwiftUI

/// The inline part of the section: loading, not found, error with retry, empty, or the
/// first few notes (or the single review) with a "See more" row.
struct CommunityNotesInlineContent: View {
    let noteModel: CommunityNotesModel
    let reviewModel: CommunityNotesModel
    @Binding var tab: UserBookAnnotationKind
    let inlineCount: Int
    let copy: BookclubCopy
    let onSeeMore: () -> Void
    let onOpenReview: (CommunityNote) -> Void
    let onReport: (CommunityNote) -> Void

    private var model: CommunityNotesModel { tab == .review ? reviewModel : noteModel }

    var body: some View {
        switch model.phase {
        case .idle, .loading:
            BookclubNotice(text: copy.communityNotesLoading, tone: .info, leading: .progress)
                .accessibilityIdentifier("community-notes.loading")
        case .notFound:
            BookclubNotice(text: copy.communityNotesNotFound, isError: false)
                .accessibilityIdentifier("community-notes.not-found")
        case .failed:
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubNotice(text: copy.communityNotesError, isError: true)
                Button(copy.communityNotesRetry) { Task { await model.reload() } }
                    .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
                    .accessibilityIdentifier("community-notes.retry")
            }
            .accessibilityIdentifier("community-notes.error")
        case .loaded:
            if noteModel.notes.isEmpty && reviewModel.notes.isEmpty {
                emptyText
            } else {
                CommunityNotesKindPicker(tab: $tab, copy: copy)
                if model.notes.isEmpty {
                    emptyText
                }
                ForEach(model.notes.prefix(inlineCount)) { note in
                    CommunityNoteRow(note: note, copy: copy, onOpenReview: onOpenReview, onReport: onReport)
                }
                if model.notes.count > inlineCount || model.hasNextPage || (model.total ?? 0) > inlineCount {
                    CommunityNotesSeeMoreButton(copy: copy, action: onSeeMore)
                }
            }
        }
    }

    private var emptyText: some View {
        Text(copy.communityNotesEmpty)
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .accessibilityIdentifier("community-notes.empty")
    }
}
