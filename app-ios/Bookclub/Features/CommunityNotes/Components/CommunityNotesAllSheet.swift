import SwiftUI

/// Every note or review for the book, five per page. The report and review sheets that can
/// open from here are attached by the owner, so they present from this sheet.
struct CommunityNotesAllSheet: View {
    let model: CommunityNotesModel
    @Binding var tab: UserBookAnnotationKind
    let copy: BookclubCopy
    let onDone: () -> Void
    let onOpenReview: (CommunityNote) -> Void
    let onReport: (CommunityNote) -> Void

    var body: some View {
        NavigationStack {
            ScrollViewReader { proxy in
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    // A new page starts at its first note, not where the Next button was.
                    Color.clear.frame(height: 0).id("community-notes.sheet.top")
                    CommunityNotesKindPicker(tab: $tab, copy: copy)
                        .onChange(of: tab) { model.resetSheet() }
                    ForEach(model.sheetNotes) { note in
                        CommunityNoteRow(note: note, copy: copy, onOpenReview: onOpenReview, onReport: onReport)
                    }
                    if model.sheetFailed {
                        BookclubNotice(text: copy.communityNotesError, isError: true)
                    }
                    if model.sheetPageCount > 1 {
                        CommunityNotesPager(
                            page: model.sheetPage,
                            pageCount: model.sheetPageCount,
                            isLoading: model.isLoadingSheet,
                            copy: copy,
                            onPrevious: { Task { await model.showSheetPage(model.sheetPage - 1) } },
                            onNext: { Task { await model.showSheetPage(model.sheetPage + 1) } }
                        )
                    }
                }
            }
            .onChange(of: model.sheetPage) {
                proxy.scrollTo("community-notes.sheet.top", anchor: .top)
            }
            }
            .navigationTitle(copy.communityNotesTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone, action: onDone)
                }
            }
        }
    }
}
