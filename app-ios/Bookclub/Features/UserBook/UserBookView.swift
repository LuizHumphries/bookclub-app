import SwiftUI

/// One book, as the reader owns it: the cover at size, where they are in it, what they
/// gave it and what they wrote about it.
///
/// Everything writable here is writable at the API: `rating` and `notes` are a PATCH on
/// the user-book, the page and the status are POSTs on the reading record. The screen
/// offers only the moves the current status allows, because the server rejects the rest.
struct UserBookView: View {
    let bookID: String
    let store: LibraryStore
    var namespace: Namespace.ID?

    @Environment(AppSettings.self) var settings
    @Environment(BookclubToastCenter.self) var toasts
    @Environment(\.dismiss) var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    @State var isEditingPage = false
    @State var isConfirmingRemove = false
    @State var isConfirmingReadingDelete = false
    @State var isConfirmingDidNotFinish = false
    @State var isConfirmingNoteDelete = false
    @State var noteToDelete: BookNoteDeletion?
    @State var readingRecordToDelete: APIReadingRecord?
    @State var composerTarget: NoteComposerTarget?
    @State var annotationTab = UserBookAnnotationKind.note
    @State var audienceOptions: [ClubBookAudienceOption] = []
    @State var isShowingAudiencePicker = false
    @State var isLoadingAudienceOptions = false
    @State var audiencePickerInitialSelection = UserBookAnnotationAudience.allClubs
    @State var audiencePickerAnnotationID: String?
    @State var audiencePickerInitialShared = false
    @State var isShowingAllNotes = false
    @State var isShowingReview = false
    @State var reviewFullHeight: CGFloat = 0
    @State var errorMessage: String?
    @State var isWorking = false
    @State var notesLoadFailed = false
    @State var isShowingFinishCelebration = false
    @State var finishStats: BookclubCompletionStats?

    var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var entry: LibraryBook? { store.book(id: bookID) }

    var body: some View {
        Group {
            if let entry {
                content(entry)
            } else {
                PersonalBookMissing(
                    isInitialLoad: store.isInitialLoad,
                    backLabel: copy.backAction,
                    loadingLabel: copy.libraryLoading,
                    failedText: copy.bookLoadFailed,
                    onBack: { dismiss() }
                )
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await store.loadIfNeeded() }
        .task(id: entry?.userBook.updatedAt) { await loadNotes() }
        .overlay {
            if isShowingFinishCelebration {
                BookclubFinishCelebration(copy: copy, stats: finishStats) {
                    withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                        isShowingFinishCelebration = false
                    }
                }
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: isShowingFinishCelebration
        )
        .modifier(sheets)
    }
}
