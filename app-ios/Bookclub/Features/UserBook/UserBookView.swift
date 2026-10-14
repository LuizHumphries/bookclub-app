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
    @ScaledMetric(relativeTo: .body) var noteFirstLineHeight = BookclubTextStyle.bodyMd.lineHeight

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
                BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                    Button { dismiss() } label: {
                        Image(systemName: "chevron.left")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                    .accessibilityLabel(copy.backAction)

                    if store.isInitialLoad {
                        PersonalBookLoadingState(label: copy.libraryLoading)
                    } else {
                        BookclubNotice(text: copy.bookLoadFailed, isError: true)
                    }
                }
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
        .sheet(isPresented: $isEditingPage) {
            if let entry {
                BookPageSheet(entry: entry, copy: copy) { page, finish, readAt in
                    await save(page: page, readAt: readAt, finishing: finish)
                }
                .bookclubSheet([.large])
            }
        }
        .sheet(isPresented: Binding(
            get: { isShowingAudiencePicker && !isShowingAllNotes },
            set: { isShowingAudiencePicker = $0 }
        )) {
            audienceEditorSheet()
        }
        .sheet(isPresented: $isShowingAllNotes) {
            allNotesSheet()
        }
        .sheet(isPresented: $isShowingReview) {
            reviewSheet()
        }
        .sheet(item: $composerTarget) { target in
            BookNoteComposerSheet(
                copy: copy,
                bookTitle: entry?.title ?? "",
                editing: target.annotation,
                canWriteReview: entry?.reviewAnnotation == nil,
                initialKind: target.initialKind,
                onSave: { text, kind, sharesWithCommunity in
                    await saveNote(text, kind: kind, sharesWithCommunity: sharesWithCommunity, editing: target.annotation)
                },
                onEditExistingReview: {
                    if let review = entry?.reviewAnnotation {
                        composerTarget = NoteComposerTarget(annotation: review)
                    }
                }
            )
            .bookclubSheet([.medium, .large])
        }
    }
}
