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

    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .body) private var noteFirstLineHeight = BookclubTextStyle.bodyMd.lineHeight

    @State private var isEditingPage = false
    @State private var isConfirmingRemove = false
    @State private var isConfirmingReadingDelete = false
    @State private var isConfirmingDidNotFinish = false
    @State private var isConfirmingNoteDelete = false
    @State private var noteToDelete: BookNoteDeletion?
    @State private var readingRecordToDelete: APIReadingRecord?
    @State private var draftNote = ""
    @State private var noteAudience = UserBookAnnotationAudience.allClubs
    @State private var audienceOptions: [ClubBookAudienceOption] = []
    @State private var isShowingAudiencePicker = false
    @State private var isLoadingAudienceOptions = false
    @State private var audiencePickerInitialSelection = UserBookAnnotationAudience.allClubs
    @State private var audiencePickerAnnotationID: String?
    @State private var errorMessage: String?
    @State private var isWorking = false
    @State private var notesLoadFailed = false
    @State private var isShowingFinishCelebration = false

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private var entry: LibraryBook? { store.book(id: bookID) }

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
                BookclubFinishCelebration(copy: copy) {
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
                BookPageSheet(entry: entry, copy: copy) { page, finish in
                    await save(page: page, finishing: finish)
                }
                .bookclubSheet([.medium, .large])
            }
        }
        .sheet(isPresented: $isShowingAudiencePicker) {
            UserBookNoteAudiencePicker(
                copy: copy,
                initialSelection: audiencePickerInitialSelection,
                options: audienceOptions,
                isLoading: isLoadingAudienceOptions,
                onApply: { selection in
                    if let annotationID = audiencePickerAnnotationID {
                        run(
                            confirming: true,
                            successMessage: copy.bookNotePrivacySaved,
                            failureMessage: copy.bookNotePrivacySaveFailed,
                            showsFailureToast: true
                        ) {
                            try await store.updateNoteAudience(
                                selection,
                                annotationID: annotationID,
                                for: bookID
                            )
                        }
                    } else {
                        noteAudience = selection
                    }
                    audiencePickerAnnotationID = nil
                }
            )
            .bookclubSheet([.medium, .large])
        }
    }

    @ViewBuilder
    private func content(_ entry: LibraryBook) -> some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            topSection(entry)

            if entry.isFinished {
                finishedPanel(entry)
            } else {
                progressPanel(entry)
            }

            if !entry.previousReadings.isEmpty {
                readingHistorySection(entry)
            }

            ratingSection(entry)

            notesSection(entry)

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }
        }
    }

    @ViewBuilder
    private func topSection(_ entry: LibraryBook) -> some View {
        if let club = store.connectedClub(for: entry) {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                BookclubClubTape(clubName: club.name, activity: tapeActivity(for: entry))
                    .accessibilityLabel(copy.bookReadingWithClubAccessibility(club.name))

                header(entry)
            }
        } else {
            header(entry)
        }
    }

    private func tapeActivity(for entry: LibraryBook) -> BookclubClubTape.Activity {
        switch entry.status {
        case .reading: .reading
        case .none, .paused, .completed, .abandoned, .unknown: .inactive
        }
    }

    // MARK: Header

    @ViewBuilder
    private func header(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            HStack(spacing: 0) {
                Button {
                    dismiss()
                } label: {
                    Image(systemName: "chevron.left")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                }
                .buttonStyle(BookclubPressStyle(scale: 0.9))
                .accessibilityLabel(copy.backAction)

                Spacer(minLength: 0)

                Menu {
                    ForEach(actions(for: entry), id: \.self) { action in
                        Button {
                            if action == .didNotFinish {
                                isConfirmingDidNotFinish = true
                                return
                            }
                            run(confirming: action != .transition(.complete)) {
                                switch action {
                                case .transition(let move):
                                    let updated = try await store.transition(id: bookID, to: move)
                                    if move == .complete, updated?.isFinished == true {
                                        isShowingFinishCelebration = true
                                    }
                                case .readAgain, .startAgain:
                                    try await store.startReading(id: bookID)
                                case .didNotFinish:
                                    break
                                }
                            }
                        } label: {
                            Label(label(for: action), systemImage: symbol(for: action))
                        }
                    }

                    Divider()

                    Button(copy.bookRemove, systemImage: "trash", role: .destructive) {
                        isConfirmingRemove = true
                    }
                } label: {
                    Image(systemName: "ellipsis")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .contentShape(Rectangle())
                        .opacity(isWorking ? 0 : 1)
                        .overlay {
                            if isWorking {
                                ProgressView()
                                    .tint(BookclubColor.primary)
                            }
                        }
                        .animation(BookclubMotion.standard, value: isWorking)
                }
                .menuOrder(.fixed)
                .disabled(isWorking)
                .accessibilityLabel(copy.bookMoreActions)
                .confirmationDialog(
                    copy.bookDidNotFinish,
                    isPresented: $isConfirmingDidNotFinish,
                    titleVisibility: .visible
                ) {
                    Button(copy.bookDidNotFinishConfirm, role: .destructive) {
                        run(
                            confirming: true,
                            successMessage: copy.bookCompletionCorrected,
                            failureMessage: copy.bookCompletionCorrectionFailed
                        ) {
                            try await store.correctMistakenCompletion(id: bookID)
                        }
                    }
                    Button(copy.bookCancel, role: .cancel) {}
                } message: {
                    Text(copy.bookDidNotFinishBody)
                }
                .confirmationDialog(
                    copy.bookRemoveTitle,
                    isPresented: $isConfirmingRemove,
                    titleVisibility: .visible
                ) {
                    Button(copy.bookRemoveConfirm, role: .destructive) {
                        run {
                            try await store.remove(id: bookID)
                            dismiss()
                        }
                    }
                    Button(copy.bookCancel, role: .cancel) {}
                } message: {
                    Text(copy.bookRemoveBody)
                }
            }
            // The two glyphs are 44pt targets around 17pt marks; pulling the row out by
            // the difference lands the marks on the page margin instead of inside it.
            .padding(.horizontal, -13)

            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                coverArt(entry)

                VStack(alignment: .leading, spacing: 6) {
                    Text(entry.title)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(entry.author)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    if !entry.book.publisher.isEmpty {
                        Text(entry.book.publisher)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .padding(.top, 2)
                            .fixedSize(horizontal: false, vertical: true)
                    }

                    // Three marks next to a large cover run out of room quickly — a
                    // club's name can be as long as the book's. They wrap rather than
                    // all three truncating to ellipses.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: BookclubSpace.s1) {
                            badges(entry)
                        }

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            badges(entry)
                        }
                    }
                    .padding(.top, BookclubSpace.s1)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    private enum BookMenuAction: Hashable {
        case transition(ReadingTransition)
        case readAgain
        case didNotFinish
        case startAgain
    }

    @ViewBuilder
    private func coverArt(_ entry: LibraryBook) -> some View {
        let cover = BookclubCover(title: entry.title, url: entry.coverURL, size: .lg)

        if let namespace {
            cover.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            cover
        }
    }

    private func category(_ entry: LibraryBook) -> String? {
        let name = entry.book.mainCategory ?? entry.book.categories.first
        guard let name, !name.isEmpty else { return nil }
        // Google hands these over as a path — "Fiction / Fantasy / Epic". The leaf is the
        // part that says something, and it is the only part that fits on one badge.
        let leaf = name.split(separator: "/").last.map { $0.trimmingCharacters(in: .whitespaces) }
        let subject = (leaf?.isEmpty == false ? leaf : name) ?? name
        return copy.libraryCategoryLabel(for: subject)
    }

    /// The shared neutral badge keeps the category fact on the same geometry as
    /// the status badge without adding a meaning-bearing stroke.
    private func categoryBadge(_ name: String) -> some View {
        BookclubStatusBadge(label: name, tone: .neutral)
    }

    @ViewBuilder
    private func badges(_ entry: LibraryBook) -> some View {
        statusPill(entry)

        if let category = category(entry) {
            categoryBadge(category)
        }
    }

    /// The shared Badge, not a capsule typeset here. This screen used to draw its own at
    /// 26pt while the club member row drew one at 40pt and the club book row drew none at
    /// all — three surfaces, three answers.
    private func statusPill(_ entry: LibraryBook) -> some View {
        let mint = entry.status == .reading || entry.status == .completed

        return BookclubStatusBadge(label: statusLabel(entry), tone: mint ? .progress : .neutral)
    }

    private func statusLabel(_ entry: LibraryBook) -> String {
        switch entry.status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.bookStatusFinished
        case .abandoned: copy.bookStatusAbandoned
        case .none, .unknown: copy.bookStatusWantToRead
        }
    }

    // MARK: Progress

    @ViewBuilder
    private func finishedPanel(_ entry: LibraryBook) -> some View {
        BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubIcon.xl)
                        .foregroundStyle(BookclubColor.tertiary)

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(copy.bookFinishedTitle)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .fixedSize(horizontal: false, vertical: true)

                        if let record = entry.record, let duration = durationText(for: record) {
                            Text(copy.bookFinishedIn(duration))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(copy.bookFinishedEditable)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                VStack(spacing: BookclubSpace.stackSm) {
                    Button {
                        run(confirming: true) {
                            try await store.startReading(id: bookID)
                        }
                    } label: {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "book.closed")
                            Text(copy.bookReadAgain)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md)
                    )

                    Button {
                        isConfirmingDidNotFinish = true
                    } label: {
                        HStack(spacing: BookclubSpace.s1) {
                            Image(systemName: "arrow.counterclockwise")
                            Text(copy.bookDidNotFinish)
                        }
                    }
                    .buttonStyle(
                        BookclubButtonStyle(variant: .ghost, size: .md)
                    )
                }
                .disabled(isWorking)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private func readingHistorySection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.bookReadingHistoryTitle)

            BookclubCard {
                VStack(spacing: 0) {
                    ForEach(Array(entry.previousReadings.enumerated()), id: \.element.id) { index, record in
                        let period = readingPeriod(for: record, fallbackIndex: index + 1)

                        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                Text(period)
                                    .bookclubText(.labelBold)
                                    .foregroundStyle(BookclubColor.onSurface)

                                Text(readingHistoryDetail(for: record))
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .lineLimit(2)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)

                            Button {
                                readingRecordToDelete = record
                                isConfirmingReadingDelete = true
                            } label: {
                                Image(systemName: "xmark")
                                    .bookclubIcon(BookclubIcon.sm)
                                    .foregroundStyle(BookclubColor.error)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityLabel(copy.bookDeleteReadingAction(period))
                        }
                        .padding(.horizontal, BookclubSpace.cardPadding)
                        .padding(.vertical, BookclubSpace.stackSm)

                        if index < entry.previousReadings.count - 1 {
                            BookclubRowDivider()
                        }
                    }
                }
            }
            .confirmationDialog(
                copy.bookDeleteReadingTitle(pendingReadingPeriod),
                isPresented: $isConfirmingReadingDelete,
                titleVisibility: .visible
            ) {
                if let record = readingRecordToDelete {
                    Button(copy.bookDeleteReadingConfirm, role: .destructive) {
                        let recordID = record.id
                        readingRecordToDelete = nil
                        run(
                            confirming: true,
                            successMessage: copy.bookReadingDeleted,
                            failureMessage: copy.bookReadingDeleteFailed
                        ) {
                            try await store.deleteReadingRecord(recordID: recordID)
                        }
                    }
                }
                Button(copy.bookCancel, role: .cancel) {}
            } message: {
                Text(copy.bookDeleteReadingBody)
            }
        }
    }

    private var pendingReadingPeriod: String {
        guard let record = readingRecordToDelete else {
            return copy.bookReadingHistoryTitle
        }
        return readingPeriod(for: record, fallbackIndex: 1)
    }

    private func readingPeriod(for record: APIReadingRecord, fallbackIndex: Int) -> String {
        let date = APITimestamp.parse(record.startedAt)
            ?? APITimestamp.parse(record.completedAt)
            ?? APITimestamp.parse(record.updatedAt)
        guard let date else { return copy.bookPreviousReading(fallbackIndex) }
        return copy.bookReadingPeriod(date)
    }

    private func readingHistoryDetail(for record: APIReadingRecord) -> String {
        copy.bookReadingDetail(
            status: readingStatusLabel(for: record.status),
            duration: durationText(for: record),
            pages: copy.bookReadingPages(record.currentPage, record.pageCount)
        )
    }

    private func readingStatusLabel(for status: ReadingStatus) -> String {
        switch status {
        case .reading: return copy.bookStatusReading
        case .paused: return copy.bookStatusPaused
        case .completed: return copy.bookStatusFinished
        case .abandoned: return copy.bookStatusAbandoned
        case .unknown: return copy.bookStatusNotStarted
        }
    }

    private func durationText(for record: APIReadingRecord) -> String? {
        guard let duration = record.elapsedDuration else { return nil }
        let minutes = max(1, Int((duration / 60).rounded()))

        if minutes < 60 {
            return copy.bookDurationMinutes(minutes)
        }

        let hours = max(1, minutes / 60)
        if hours < 24 {
            return copy.bookDurationHours(hours)
        }

        return copy.bookDurationDays(max(1, hours / 24))
    }

    /// The dial and the sentence beside it. Mint, full width, and the only thing on the
    /// screen that is a call to action — so the whole panel takes the tap, not the circle.
    ///
    /// The dial carries the progress on its own. A bar under it drew the same fraction a
    /// second time, which read as two different measurements of one book.
    @ViewBuilder
    private func progressPanel(_ entry: LibraryBook) -> some View {
        Button {
            isEditingPage = true
        } label: {
            BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: 2) {
                        Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if entry.hasStarted {
                            Text(copy.homePageOf(entry.currentPage, entry.pageCount))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(entry.currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(isWorking)
    }

    /// A completed record has two intentionally separate exits: a new pass that belongs
    /// in history, or correction of an accidental completion that does not.
    private func actions(for entry: LibraryBook) -> [BookMenuAction] {
        switch entry.status {
        case .reading: [.transition(.pause), .transition(.complete), .transition(.abandon)]
        case .paused: [.transition(.resume), .transition(.complete), .transition(.abandon)]
        case .completed: [.readAgain, .didNotFinish]
        case .abandoned: [.startAgain]
        case .none, .unknown:
            store.hasPendingCompletionCorrection(for: bookID) ? [.didNotFinish] : []
        }
    }

    private func label(for action: BookMenuAction) -> String {
        switch action {
        case .transition(let move): label(for: move)
        case .readAgain: copy.bookReadAgain
        case .didNotFinish: copy.bookDidNotFinish
        case .startAgain: copy.bookStartAgain
        }
    }

    private func symbol(for action: BookMenuAction) -> String {
        switch action {
        case .transition(let move):
            switch move {
            case .complete: "checkmark"
            case .pause: "pause"
            case .resume: "play"
            case .abandon: "xmark"
            case .reset: "arrow.counterclockwise"
            }
        case .readAgain: "book.closed"
        case .didNotFinish: "arrow.counterclockwise"
        case .startAgain: "book.closed"
        }
    }

    private func label(for move: ReadingTransition) -> String {
        switch move {
        case .complete: copy.bookFinishAction
        case .pause: copy.bookPause
        case .resume: copy.bookResume
        case .abandon: copy.bookAbandon
        case .reset: copy.bookRestart
        }
    }

    // MARK: Rating

    @ViewBuilder
    private func ratingSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.bookRatingTitle)

            BookclubRatingStars(
                rating: entry.rating,
                onChange: isWorking ? nil : { value in
                    run(confirming: true) { try await store.setRating(value, for: bookID) }
                },
                accessibilityLabel: copy.bookRatingTitle
            )
        }
    }

    // MARK: Notes

    @ViewBuilder
    private func notesSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            notesHeader(entry)

            BookclubCard(padding: BookclubSpace.cardPadding) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    if !entry.notesLoaded {
                        if notesLoadFailed {
                            BookclubNotice(text: copy.bookLoadFailed, isError: true)
                            Button(copy.libraryRetry) { Task { await loadNotes() } }
                                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm))
                        } else {
                            BookclubNotice(text: copy.bookNotesLoading, leading: .progress)
                        }
                    } else if entry.notes.isEmpty {
                        Text(copy.bookNotesEmpty)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    } else {
                        let textAnnotations = entry.noteAnnotations.filter { $0.text != nil }
                        ForEach(Array(entry.notes.enumerated()), id: \.offset) { index, note in
                            noteRow(
                                note,
                                index: index,
                                annotation: textAnnotations.indices.contains(index) ? textAnnotations[index] : nil,
                                in: entry
                            )
                        }
                    }

                    Rectangle()
                        .fill(BookclubColor.outlineVariant)
                        .frame(height: BookclubRadius.hairline)
                        .padding(.vertical, BookclubSpace.micro)

                    HStack(spacing: BookclubSpace.stackSm) {
                        TextField(
                            copy.bookNotePlaceholder,
                            text: $draftNote,
                            prompt: Text(copy.bookNotePlaceholder).foregroundColor(BookclubColor.onSurfaceVariant),
                            axis: .vertical
                        )
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurface)
                            .lineLimit(1...4)
                            .submitLabel(.done)
                            .disabled(isWorking)

                        let ready = !trimmedDraft.isEmpty

                        Button {
                            addNote(to: entry)
                        } label: {
                            // Waiting for text, the button goes neutral rather than faint:
                            // cobalt at a low opacity turns violet over the card.
                            Image(systemName: "arrow.up")
                                .font(.system(size: 15, weight: .bold))
                                .foregroundStyle(ready ? BookclubColor.onPrimary : BookclubColor.onSurfaceVariant)
                                .frame(width: 36, height: 36)
                                .background(ready ? BookclubColor.primary : BookclubColor.surfaceContainerHigh)
                                .clipShape(Circle())
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(BookclubPressStyle(scale: 0.9))
                        .disabled(!ready || isWorking)
                        .animation(BookclubMotion.standard, value: ready)
                        .accessibilityLabel(copy.bookAddNote)
                    }
                    .padding(.top, entry.notes.isEmpty ? 0 : BookclubSpace.micro)
                    .disabled(!entry.notesLoaded)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .disabled(isWorking)
            }
            .confirmationDialog(
                copy.bookDeleteNoteTitle,
                isPresented: $isConfirmingNoteDelete,
                titleVisibility: .visible
            ) {
                if let deletion = noteToDelete {
                    Button(copy.bookDeleteNote, role: .destructive) {
                        noteToDelete = nil
                        run(
                            confirming: true,
                            successMessage: copy.bookNoteDeleted,
                            failureMessage: copy.bookNoteDeleteFailed,
                            showsFailureToast: true
                        ) {
                            try await store.deleteNote(deletion, for: bookID)
                        }
                    }
                }
                Button(copy.bookCancel, role: .cancel) { noteToDelete = nil }
            } message: {
                Text(copy.bookDeleteNoteBody)
            }
        }
    }

    private func notesHeader(_ entry: LibraryBook) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.stackSm) {
            Text(copy.bookNotesTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            Spacer(minLength: 0)

            Menu {
                Button {
                    noteAudience = .allClubs
                } label: {
                    Label(copy.bookNoteAudienceAllClubs, systemImage: "globe")
                }

                Button {
                    noteAudience = .private
                } label: {
                    Label(copy.bookNoteAudiencePrivate, systemImage: "lock.fill")
                }

                Button {
                    openAudiencePicker(
                        selection: UserBookAnnotationAudience.customDraft(from: noteAudience),
                        annotationID: nil,
                        for: entry
                    )
                } label: {
                    Label(copy.bookNoteAudienceCustom, systemImage: "person.2.fill")
                }
            } label: {
                Image(systemName: privacySymbol(for: noteAudience))
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(noteAccent(for: noteAudience).ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(noteAccent(for: noteAudience).fill)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            }
            .disabled(isWorking || !entry.notesLoaded)
            .accessibilityLabel(copy.bookNoteAudienceChange)
            .accessibilityValue(copy.bookNoteAudienceAccessibility(audienceSummary(noteAudience)))
        }
    }

    private func loadNotes() async {
        notesLoadFailed = false
        do {
            try await store.loadBookDetails(id: bookID)
        } catch is CancellationError {
            return
        } catch {
            notesLoadFailed = true
        }
    }

    @ViewBuilder
    private func noteRow(
        _ note: String,
        index: Int,
        annotation: APIUserBookAnnotation?,
        in entry: LibraryBook
    ) -> some View {
        let firstLineHeight = noteFirstLineHeight
        let audience = annotation?.audience ?? .allClubs
        let accent = noteAccent(for: audience)
        let audienceIcon = privacySymbol(for: audience)

        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(note)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            HStack(spacing: BookclubSpace.micro) {
                Button {
                    openAudiencePicker(
                        selection: audience,
                        annotationID: annotation?.annotationId,
                        for: entry
                    )
                } label: {
                    Image(systemName: audienceIcon)
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(accent.ink)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .background(accent.ink.opacity(BookclubColor.noteActionTintOpacity))
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                        .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                }
                .buttonStyle(BookclubPressStyle(scale: 0.9))
                // Legacy notes can still arrive through the fallback `notes` array without
                // the stable annotation identity required by the audience PATCH endpoint.
                .disabled(isWorking || annotation == nil)
                .accessibilityLabel(copy.bookNoteAudienceChange)
                .accessibilityValue(copy.bookNoteAudienceAccessibility(audienceSummary(audience)))

                Button {
                    noteToDelete = BookNoteDeletion(
                        index: index,
                        notes: entry.notes,
                        annotationID: annotation?.annotationId
                    )
                    isConfirmingNoteDelete = true
                } label: {
                    Image(systemName: "trash")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(accent.ink)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        .background(accent.ink.opacity(BookclubColor.noteActionTintOpacity))
                        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                        .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                }
                .buttonStyle(BookclubPressStyle(scale: 0.9))
                .disabled(isWorking)
                .accessibilityLabel(copy.bookDeleteNote)
            }
            .alignmentGuide(.top) { _ in
                (BookclubSpace.tapTarget - firstLineHeight) / 2
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.fill)
        .overlay {
            RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                .stroke(
                    accent.ink.opacity(BookclubColor.noteSurfaceBorderOpacity),
                    lineWidth: BookclubRadius.hairline
                )
        }
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
    }

    private var trimmedDraft: String {
        draftNote.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func addNote(to entry: LibraryBook) {
        let note = trimmedDraft
        guard !note.isEmpty else { return }
        run {
            try await store.addNote(note, for: bookID, audience: noteAudience)
            draftNote = ""
            noteAudience = .allClubs
        }
    }

    private func openAudiencePicker(
        selection: UserBookAnnotationAudience,
        annotationID: String?,
        for entry: LibraryBook
    ) {
        audiencePickerInitialSelection = selection
        audiencePickerAnnotationID = annotationID
        isShowingAudiencePicker = true
        isLoadingAudienceOptions = true
        audienceOptions = []
        Task { @MainActor in
            let options = await store.annotationAudienceOptions(for: entry.book)
            guard isShowingAudiencePicker else { return }
            audienceOptions = options
            isLoadingAudienceOptions = false
        }
    }

    private func privacySymbol(for audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs: "globe"
        case .private, .unknown: "lock.fill"
        case .club: "person.2.fill"
        }
    }

    private func noteAccent(for audience: UserBookAnnotationAudience) -> BookclubAccent {
        switch audience.visibility {
        case .allClubs: .moss
        case .private, .unknown: .cobalt
        case .club: .amber
        }
    }

    private func audienceSummary(_ audience: UserBookAnnotationAudience) -> String {
        switch audience.visibility {
        case .allClubs:
            return copy.bookNoteAudienceAllClubs
        case .private:
            return copy.bookNoteAudiencePrivate
        case .club:
            let names = audienceOptions
                .filter { audience.clubBookIDs.contains($0.clubBookID) }
                .map(\.clubName)
            if names.count == 1, let name = names.first {
                return name
            }
            return copy.bookNoteAudienceCustom + " (\(audience.clubBookIDs.count))"
        case .unknown:
            return copy.bookNoteAudiencePrivate
        }
    }

    // MARK: Writing

    private func save(page: Int, finishing: Bool) async -> Bool {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, for: bookID)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: bookID, to: .complete)
            }
            if updated?.isFinished == true {
                isShowingFinishCelebration = true
            } else {
                toasts.show(copy.savedToast)
            }
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.bookUpdateFailed)
            return false
        }
    }

    /// Serialize screen mutations and keep inline failures recoverable. Confirmed
    /// actions can also report their outcome through the shared toast center.
    private func run(
        confirming: Bool = false,
        successMessage: String? = nil,
        failureMessage: String? = nil,
        showsFailureToast: Bool = false,
        _ work: @escaping () async throws -> Void
    ) {
        guard !isWorking else { return }
        errorMessage = nil
        isWorking = true

        Task {
            defer { isWorking = false }
            do {
                try await work()
                if confirming { toasts.show(successMessage ?? copy.savedToast) }
            } catch {
                errorMessage = failureMessage ?? copy.bookUpdateFailed
                if showsFailureToast {
                    toasts.show(failureMessage ?? copy.bookUpdateFailed, isError: true)
                }
            }
        }
    }
}

/// Native checklist for an annotation audience. The initial selection is dynamic
/// `all_clubs`; selecting individual Clubs switches to the explicit `club` mode
/// and sends the selected ClubBook IDs in canonical order. Draft state is local
/// so dismissing the sheet never mutates the composer or a saved note.
private struct UserBookNoteAudiencePicker: View {
    let copy: BookclubCopy
    let initialSelection: UserBookAnnotationAudience
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let onApply: (UserBookAnnotationAudience) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var draft: UserBookAnnotationAudience

    init(
        copy: BookclubCopy,
        initialSelection: UserBookAnnotationAudience,
        options: [ClubBookAudienceOption],
        isLoading: Bool,
        onApply: @escaping (UserBookAnnotationAudience) -> Void
    ) {
        self.copy = copy
        self.initialSelection = initialSelection
        self.options = options
        self.isLoading = isLoading
        self.onApply = onApply
        _draft = State(initialValue: initialSelection)
    }

    var body: some View {
        NavigationStack {
            List {
                Section(copy.bookNoteAudienceTitle) {
                    audienceModeRow(
                        title: copy.bookNoteAudienceAllClubs,
                        subtitle: copy.bookNoteAudienceAllClubs,
                        systemImage: "globe",
                        selected: draft.visibility == .allClubs
                    ) {
                        draft = .allClubs
                    }
                    audienceModeRow(
                        title: copy.bookNoteAudiencePrivate,
                        subtitle: copy.bookNoteAudiencePrivate,
                        systemImage: "lock.fill",
                        selected: draft.visibility == .private
                    ) {
                        draft = .private
                    }
                    audienceModeRow(
                        title: copy.bookNoteAudienceCustom,
                        subtitle: selectedSubtitle,
                        systemImage: "person.2.fill",
                        selected: draft.visibility == .club
                    ) {
                        guard !options.isEmpty else { return }
                        if draft.visibility != .club {
                            draft = .selectedClubs(options.map(\.clubBookID))
                        }
                    }
                }

                if draft.visibility == .club {
                    Section {
                        if isLoading {
                            HStack(spacing: BookclubSpace.s1) {
                                ProgressView()
                                Text(copy.bookNoteAudienceLoading)
                                    .bookclubText(.bodyMd)
                            }
                        } else if options.isEmpty {
                            Text(copy.bookNoteAudienceNoClubs)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        } else {
                            Button(copy.bookNoteAudienceSelectAll) {
                                draft = .selectedClubs(options.map(\.clubBookID))
                            }
                            .disabled(draft.clubBookIDs.count == options.count)

                            ForEach(options) { option in
                                Toggle(
                                    option.clubName,
                                    isOn: Binding(
                                        get: { draft.clubBookIDs.contains(option.clubBookID) },
                                        set: { checked in
                                            var ids = Set(draft.clubBookIDs)
                                            if checked {
                                                ids.insert(option.clubBookID)
                                            } else {
                                                ids.remove(option.clubBookID)
                                            }
                                            draft = .selectedClubs(Array(ids))
                                        }
                                    )
                                )
                            }
                        }
                    }
                }
            }
            .navigationTitle(copy.bookNoteAudienceTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) {
                        guard draft.isValid else { return }
                        onApply(draft)
                        dismiss()
                    }
                    .disabled(!draft.isValid)
                }
            }
            .onAppear { draft = initialSelection }
            .onChange(of: initialSelection) { _, selection in
                draft = selection
            }
        }
    }

    private var selectedSubtitle: String {
        guard !options.isEmpty else { return copy.bookNoteAudienceNoClubs }
        return "\(draft.clubBookIDs.count)/\(options.count)"
    }

    @ViewBuilder
    private func audienceModeRow(
        title: String,
        subtitle: String,
        systemImage: String,
        selected: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: BookclubSpace.stackSm) {
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(subtitle)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .frame(maxWidth: .infinity, alignment: .leading)

                Image(systemName: systemImage)
                    .foregroundStyle(selected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)

                Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                    .foregroundStyle(selected ? BookclubColor.primary : BookclubColor.onSurfaceVariant)
            }
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .disabled(title == copy.bookNoteAudienceCustom && options.isEmpty)
    }
}

/// A small finish moment, kept native so it feels like part of the reading room rather
/// than a detached effect. The card is the result; the short burst simply gives the state
/// change a visible beginning and end.
struct BookclubFinishCelebration: View {
    let copy: BookclubCopy
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            BookclubFinishCard(copy: copy, onDismiss: onDismiss)
                .frame(maxWidth: BookclubSpace.completionCardWidth)
                .padding(.horizontal, BookclubSpace.containerMargin)
                .overlay(alignment: .top) {
                    BookclubCompletionBurst()
                        .frame(height: BookclubSpace.s6)
                        .padding(.top, BookclubSpace.s2)
                }
                .scaleEffect(isCardVisible ? 1 : BookclubMotion.pressScale)
                .opacity(isCardVisible ? 1 : 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear {
            guard !isCardVisible else { return }

            if reduceMotion {
                isCardVisible = true
            } else {
                withAnimation(BookclubMotion.expressive) {
                    isCardVisible = true
                }
            }
        }
    }
}

struct BookclubFinishCard: View {
    let copy: BookclubCopy
    let onDismiss: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubSpace.s5)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityHidden(true)

                Text(copy.bookCelebrationTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)

                Text(copy.bookCelebrationBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)

                Button(copy.bookCelebrationDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .padding(.top, BookclubSpace.s1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}

// MARK: - Page sheet

/// Where the page actually gets set. A number the size of a headline, a track wide
/// enough to drag with a thumb, and three jumps for the common case — a reader who read
/// a chapter, not a reader who wants a keypad.
///
/// Home presents this too: updating a page is the one thing worth doing without first
/// going somewhere to do it.
struct BookPageSheet: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let onSave: (Int, Bool) async -> Bool

    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var page: Double
    @State private var isSaving = false

    init(entry: LibraryBook, copy: BookclubCopy, onSave: @escaping (Int, Bool) async -> Bool) {
        self.entry = entry
        self.copy = copy
        self.onSave = onSave
        _page = State(initialValue: Double(entry.currentPage))
    }

    private var pageCount: Double { Double(max(entry.pageCount, 1)) }
    private var current: Int { Int(page.rounded()) }
    private var fraction: Double { min(1, max(0, page / pageCount)) }
    private var savesAtLastPage: Bool {
        !entry.isFinished && current >= entry.pageCount
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: 2) {
                Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(entry.title)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }

            HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.s1) {
                Text(current.formatted())
                    .bookclubText(.displayLg)
                    .monospacedDigit()
                    .contentTransition(.numericText(value: page))
                    .foregroundStyle(BookclubColor.onSurface)

                Text("/ \(entry.pageCount.formatted())")
                    .bookclubText(.bodyMd)
                    .monospacedDigit()
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .animation(reduceMotion ? nil : BookclubMotion.spring, value: current)
            .accessibilityElement(children: .combine)
            .accessibilityLabel(copy.bookPageField(entry.pageCount))
            .accessibilityValue(current.formatted())

            Slider(value: $page, in: 0...pageCount, step: 1)
                .tint(BookclubColor.tertiary)
                .sensoryFeedback(.selection, trigger: current)

            HStack(spacing: BookclubSpace.s1) {
                ForEach([5, 10, 25], id: \.self) { jump in
                    Button("+\(jump)") {
                        page = min(pageCount, page + Double(jump))
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .sm, fullWidth: false))
                }

                Spacer(minLength: 0)

                Button(copy.bookFinishAction) {
                    save(page: entry.pageCount, finishing: true)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .disabled(entry.isFinished)
            }

            Button(copy.bookSavePage) {
                save(page: current, finishing: savesAtLastPage)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: isSaving))
            .disabled(isSaving)
        }
        .padding(BookclubSpace.containerMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .background(BookclubColor.surface)
    }

    private func save(page target: Int, finishing: Bool) {
        guard !isSaving else { return }
        isSaving = true

        Task {
            let didSave = await onSave(target, finishing)
            isSaving = false
            if didSave {
                dismiss()
            }
        }
    }
}

struct PersonalBookLoadingState: View {
    let label: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
            HStack(alignment: .top, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonCover(size: .lg)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.headlineMd)
                    BookclubSkeletonLine(.bodyMd)
                    BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 2)
                    Capsule().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.s6 * 2, height: BookclubSpace.badgeHeight)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            BookclubCard(padding: BookclubSpace.cardPadding) {
                HStack(spacing: BookclubSpace.gutter) {
                    Circle().fill(BookclubColor.surfaceContainerHigh)
                        .frame(width: BookclubSpace.readingDial, height: BookclubSpace.readingDial)
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        BookclubSkeletonLine(.headlineSm)
                        BookclubSkeletonLine(.bodyMd, width: BookclubSpace.s6 * 2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 3)
                HStack(spacing: BookclubSpace.s1) {
                    ForEach(0..<5, id: \.self) { _ in
                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(BookclubColor.surfaceContainerHigh)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    }
                }
            }
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubSkeletonLine(.headlineLg, width: BookclubSpace.s6 * 2)
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        BookclubSkeletonLine(.bodyMd)
                        HStack(spacing: BookclubSpace.stackSm) {
                            BookclubSkeletonLine(.bodyMd)
                            Circle().fill(BookclubColor.surfaceContainerHigh)
                                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                        }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
    }
}
