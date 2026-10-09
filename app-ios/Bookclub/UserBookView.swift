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
    @State private var draftSharesWithCommunity = false
    /// Section-level UI policy. This is not persisted and never stands in for a
    /// saved annotation's server audience.
    @State private var notePrivacyMode = UserBookNotePrivacyMode.allClubs
    @State private var audienceOptions: [ClubBookAudienceOption] = []
    @State private var isShowingAudiencePicker = false
    @State private var isLoadingAudienceOptions = false
    @State private var audiencePickerInitialSelection = UserBookAnnotationAudience.allClubs
    @State private var audiencePickerAnnotationID: String?
    @State private var audiencePickerInitialShared = false
    @State private var isShowingAllNotes = false
    @State private var errorMessage: String?
    @State private var isWorking = false
    @State private var notesLoadFailed = false
    @State private var isShowingFinishCelebration = false
    @State private var finishStats: BookclubCompletionStats?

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
    }

    private func audienceEditorSheet() -> some View {
        UserBookNoteAudienceEditor(
            copy: copy,
            initialSelection: audiencePickerInitialSelection,
            initialShared: audiencePickerInitialShared,
            options: audienceOptions,
            isLoading: isLoadingAudienceOptions,
            isApplying: isWorking,
            onApply: { selection, shared in
                guard let annotationID = audiencePickerAnnotationID else { return }
                let audienceChanged = selection != audiencePickerInitialSelection
                let sharedChanged = shared != audiencePickerInitialShared
                run(
                    confirming: true,
                    successMessage: copy.bookNotePrivacySaved,
                    failureMessage: copy.bookNotePrivacySaveFailed,
                    showsFailureToast: true,
                    onSuccess: {
                        audiencePickerAnnotationID = nil
                        isShowingAudiencePicker = false
                    }
                ) {
                    // One PATCH carries both fields; a private note can never be shared, so the
                    // flag is omitted there (the server clears it).
                    let isPrivate = selection.visibility == .private
                    let sharedToSend: Bool? = isPrivate ? nil : (sharedChanged || audienceChanged && shared ? shared : nil)
                    if audienceChanged || sharedToSend != nil {
                        try await store.updateNoteAudience(
                            selection,
                            sharedWithCommunity: sharedToSend,
                            annotationID: annotationID,
                            for: bookID
                        )
                    }
                }
            }
        )
        .bookclubSheet([.medium, .large])
    }

    private func allNotesSheet() -> some View {
        NavigationStack {
            ScrollView {
                if let entry {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        noteRows(entry, limit: nil)
                    }
                    .padding(BookclubSpace.containerMargin)
                }
            }
            .navigationTitle(copy.bookNotesAllTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingAllNotes = false }
                }
            }
            .sheet(isPresented: Binding(
                get: { isShowingAudiencePicker && isShowingAllNotes },
                set: { isShowingAudiencePicker = $0 }
            )) {
                audienceEditorSheet()
            }
            .confirmationDialog(
                copy.bookDeleteNoteTitle,
                isPresented: Binding(
                    get: { isConfirmingNoteDelete && isShowingAllNotes },
                    set: { isConfirmingNoteDelete = $0 }
                ),
                titleVisibility: .visible
            ) {
                noteDeleteDialogActions()
            } message: {
                Text(copy.bookDeleteNoteBody)
            }
        }
        .bookclubSheet([.large])
    }

    @ViewBuilder
    private func content(_ entry: LibraryBook) -> some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
            topSection(entry)

            pendingImportedReadingsSection(entry)

            if entry.isFinished {
                finishedPanel(entry)
            } else {
                progressPanel(entry)
            }

            if !entry.previousReadings.isEmpty {
                readingHistorySection(entry)
            }

            ratingSection(entry)

            if let community = entry.book.communityRating {
                BookclubCommunityRating(rating: community, language: settings.language)
            }

            notesSection(entry)

            BookCommunityNotesSection(bookID: entry.book.id)

            reactionsSection(entry)

            if let record = entry.record {
                ProgressHistorySection(
                    recordID: record.id,
                    refreshToken: record.updatedAt,
                    store: store
                )
            }

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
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

    @ViewBuilder
    private func pendingImportedReadingsSection(_ entry: LibraryBook) -> some View {
        let records = entry.record.map { current in
            [current] + entry.history.filter { $0.id != current.id }
        } ?? entry.history
        let pendingRecords = records.filter(\.confirmationPending)
        if !pendingRecords.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                ForEach(pendingRecords) { record in
                    BookclubCard(padding: BookclubSpace.cardPadding, fill: BookclubColor.tertiaryTint10) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            Label(copy.bookImportedReadingPendingTitle, systemImage: "arrow.down.doc")
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)

                            Text(copy.bookImportedReadingPendingBody)
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            Button(copy.bookConfirmImportedReading) {
                                run(
                                    confirming: true,
                                    successMessage: copy.bookImportedReadingConfirmed,
                                    failureMessage: copy.bookImportedReadingConfirmFailed,
                                    showsFailureToast: true
                                ) {
                                    try await store.confirmImportedReadingRecord(recordID: record.id)
                                }
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                            .disabled(isWorking)

                            Button(copy.bookRejectImportedReading, role: .destructive) {
                                readingRecordToDelete = record
                                isConfirmingReadingDelete = true
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                            .disabled(isWorking)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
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
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("reading.progress.open")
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
                        noteRows(entry, limit: Self.noteCap)
                        if entry.notes.count > Self.noteCap {
                            Button {
                                isShowingAllNotes = true
                            } label: {
                                HStack {
                                    Text(copy.bookNotesSeeAll(entry.notes.count))
                                        .bookclubText(.labelBold)
                                        .foregroundStyle(BookclubColor.onSurface)
                                    Spacer(minLength: 0)
                                    Image(systemName: "chevron.right")
                                        .bookclubIcon(BookclubIcon.sm)
                                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                                }
                                .frame(minHeight: BookclubSpace.tapTarget)
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityIdentifier("notes.see-all")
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
                                .bookclubIcon(BookclubIcon.sm)
                                .foregroundStyle(ready ? BookclubColor.onPrimary : BookclubColor.onSurfaceVariant)
                                .frame(width: BookclubNoteComposerMetric.sendDiameter, height: BookclubNoteComposerMetric.sendDiameter)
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

                    if CommunityShareRules.isOffered(forNewNoteIn: notePrivacyMode) {
                        shareWithCommunityToggle(
                            isOn: $draftSharesWithCommunity,
                            identifier: "note.share-community.draft"
                        )
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .disabled(isWorking)
            }
            .onChange(of: notePrivacyMode) { _, mode in
                draftSharesWithCommunity = CommunityShareRules.draft(draftSharesWithCommunity, afterChangingTo: mode)
            }
            .confirmationDialog(
                copy.bookDeleteNoteTitle,
                isPresented: Binding(
                    get: { isConfirmingNoteDelete && !isShowingAllNotes },
                    set: { isConfirmingNoteDelete = $0 }
                ),
                titleVisibility: .visible
            ) {
                noteDeleteDialogActions()
            } message: {
                Text(copy.bookDeleteNoteBody)
            }
        }
    }

    @ViewBuilder
    private func reactionsSection(_ entry: LibraryBook) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.reactionsTitle)

            NavigationLink(value: AppRoute.reactions(
                ReactionsRoute(userBookID: entry.id, initialScope: .yours)
            )) {
                ClubReactionsCard(label: copy.reactionsSeeAll)
            }
            .buttonStyle(BookclubPressStyle())
            .accessibilityLabel(copy.reactionsSeeAll)
            .accessibilityIdentifier("reactions.open")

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
                    notePrivacyMode = .allClubs
                } label: {
                    Label(copy.bookNoteAudienceAllClubs, systemImage: "globe")
                }

                Button {
                    notePrivacyMode = .allPrivate
                } label: {
                    Label(copy.bookNoteAudiencePrivate, systemImage: "lock.fill")
                }

                Button {
                    notePrivacyMode = .perClub
                } label: {
                    Label(copy.bookNoteAudiencePerClub, systemImage: "person.2.fill")
                }
            } label: {
                Image(systemName: privacySymbol(for: notePrivacyMode))
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(noteAccent(for: notePrivacyMode).ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(noteAccent(for: notePrivacyMode).fill)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            }
            .disabled(isWorking || !entry.notesLoaded)
            .accessibilityLabel(copy.bookNoteAudienceChange)
            .accessibilityValue(copy.bookNoteAudienceAccessibility(summary(for: notePrivacyMode)))
        }
    }

    private static let noteCap = 3

    @ViewBuilder
    private func noteDeleteDialogActions() -> some View {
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
    }

    @ViewBuilder
    private func noteRows(_ entry: LibraryBook, limit: Int?) -> some View {
        let textAnnotations = entry.noteAnnotations.filter { $0.text != nil }
        let visible = Array(entry.notes.enumerated()).prefix(limit ?? entry.notes.count)
        ForEach(Array(visible), id: \.offset) { index, note in
            noteRow(
                note,
                index: index,
                annotation: textAnnotations.indices.contains(index) ? textAnnotations[index] : nil,
                in: entry
            )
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
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Text(note)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)

                audienceChip(for: annotation, audience: audience, accent: accent, in: entry)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            HStack(spacing: BookclubSpace.micro) {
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

    /// Always-visible audience of one note. Tapping opens the audience editor; legacy notes
    /// without a stable annotation id are read-only because the PATCH endpoints need it.
    private func audienceChip(
        for annotation: APIUserBookAnnotation?,
        audience: UserBookAnnotationAudience,
        accent: BookclubAccent,
        in entry: LibraryBook
    ) -> some View {
        let label = chipLabel(audience: audience, shared: annotation?.sharedWithCommunity ?? false)
        return Button {
            openAudiencePicker(
                selection: audience,
                shared: annotation?.sharedWithCommunity ?? false,
                annotationID: annotation?.annotationId,
                for: entry
            )
        } label: {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: privacySymbol(for: audience))
                    .bookclubIcon(BookclubIcon.sm)
                Text(label)
                    .bookclubText(.labelSm)
                    .multilineTextAlignment(.leading)
                Image(systemName: "chevron.down")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(accent.ink)
            .padding(.horizontal, BookclubSpace.stackSm)
            .frame(minHeight: BookclubSpace.tapTarget)
            .background(accent.ink.opacity(BookclubColor.noteActionTintOpacity))
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            .contentShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(isWorking || annotation == nil)
        .accessibilityLabel(copy.bookNoteAudienceChange)
        .accessibilityValue(copy.bookNoteAudienceAccessibility(label))
        .accessibilityIdentifier("note.audience.\(annotation?.annotationId ?? "legacy")")
    }

    private func chipLabel(audience: UserBookAnnotationAudience, shared: Bool) -> String {
        let base: String
        switch audience.visibility {
        case .allClubs: base = copy.bookNoteAudienceAllClubs
        case .private, .unknown: base = copy.bookNoteAudienceOnlyMe
        case .club:
            base = audience.clubBookIDs.count == 1
                ? copy.bookNoteAudienceOneClub
                : copy.bookNoteAudienceCount(audience.clubBookIDs.count)
        }
        let isPrivate: Bool
        switch audience.visibility {
        case .private, .unknown: isPrivate = true
        case .allClubs, .club: isPrivate = false
        }
        return shared && !isPrivate ? base + copy.bookNoteAudienceAnonymousSuffix : base
    }

    /// Plain switch, off by default. The help line says what it does and that it can be
    /// turned off again; turning it off is the whole of the undo.
    private func shareWithCommunityToggle(isOn: Binding<Bool>, identifier: String) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
            Toggle(copy.shareWithCommunityLabel, isOn: isOn)
                .bookclubText(.labelBold)
                .tint(BookclubColor.primary)
                .disabled(isWorking)
                .accessibilityIdentifier(identifier)
            Text(copy.shareWithCommunityHelp)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
    }

    private var trimmedDraft: String {
        draftNote.trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private func addNote(to entry: LibraryBook) {
        let note = trimmedDraft
        guard !note.isEmpty else { return }
        run {
            try await store.addNote(
                note,
                for: bookID,
                audience: notePrivacyMode.defaultNewNoteAudience,
                sharedWithCommunity: CommunityShareRules.draft(draftSharesWithCommunity, afterChangingTo: notePrivacyMode)
            )
            draftNote = ""
            draftSharesWithCommunity = false
        }
    }

    private func openAudiencePicker(
        selection: UserBookAnnotationAudience,
        shared: Bool,
        annotationID: String?,
        for entry: LibraryBook
    ) {
        audiencePickerInitialSelection = selection
        audiencePickerInitialShared = shared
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

    private func privacySymbol(for mode: UserBookNotePrivacyMode) -> String {
        switch mode {
        case .allClubs: "globe"
        case .allPrivate: "lock.fill"
        case .perClub: "person.2.fill"
        }
    }

    private func noteAccent(for audience: UserBookAnnotationAudience) -> BookclubAccent {
        switch audience.visibility {
        case .allClubs: .moss
        case .private, .unknown: .cobalt
        case .club: .amber
        }
    }

    private func noteAccent(for mode: UserBookNotePrivacyMode) -> BookclubAccent {
        switch mode {
        case .allClubs: .moss
        case .allPrivate: .cobalt
        case .perClub: .amber
        }
    }

    private func summary(for mode: UserBookNotePrivacyMode) -> String {
        switch mode {
        case .allClubs: copy.bookNoteAudienceAllClubs
        case .allPrivate: copy.bookNoteAudiencePrivate
        case .perClub: copy.bookNoteAudiencePerClub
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
            return copy.bookNoteAudiencePerClub + " (\(audience.clubBookIDs.count))"
        case .unknown:
            return copy.bookNoteAudiencePrivate
        }
    }

    // MARK: Writing

    private func save(page: Int, readAt: PartialDate?, finishing: Bool) async -> Bool {
        errorMessage = nil
        do {
            var updated = try await store.setPage(page, readAt: readAt, for: bookID)
            if finishing, updated?.isFinished != true {
                updated = try await store.transition(id: bookID, to: .complete)
            }
            if let updated, updated.isFinished {
                finishStats = BookclubCompletionStats(entry: updated)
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
        onSuccess: (() -> Void)? = nil,
        onFailure: (() -> Void)? = nil,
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
                onSuccess?()
            } catch {
                errorMessage = failureMessage ?? copy.bookUpdateFailed
                if showsFailureToast {
                    toasts.show(failureMessage ?? copy.bookUpdateFailed, isError: true)
                }
                onFailure?()
            }
        }
    }
}

/// Audience editor for one saved note: Only me / All clubs / Pick clubs, plus the dependent
/// anonymous book-page toggle (hidden for Only me, where the server would clear it anyway).
/// Draft state is local so dismissing the sheet never mutates a saved note.
private struct UserBookNoteAudienceEditor: View {
    private enum Mode: Hashable { case onlyMe, allClubs, pickClubs }

    let copy: BookclubCopy
    let initialSelection: UserBookAnnotationAudience
    let initialShared: Bool
    let options: [ClubBookAudienceOption]
    let isLoading: Bool
    let isApplying: Bool
    let onApply: (UserBookAnnotationAudience, Bool) -> Void

    @State private var mode: Mode
    @State private var draftClubBookIDs: Set<String>
    @State private var draftShared: Bool

    init(
        copy: BookclubCopy,
        initialSelection: UserBookAnnotationAudience,
        initialShared: Bool,
        options: [ClubBookAudienceOption],
        isLoading: Bool,
        isApplying: Bool,
        onApply: @escaping (UserBookAnnotationAudience, Bool) -> Void
    ) {
        self.copy = copy
        self.initialSelection = initialSelection
        self.initialShared = initialShared
        self.options = options
        self.isLoading = isLoading
        self.isApplying = isApplying
        self.onApply = onApply
        _mode = State(initialValue: Self.mode(for: initialSelection))
        _draftClubBookIDs = State(initialValue: Set(initialSelection.clubBookIDs))
        _draftShared = State(initialValue: initialShared)
    }

    private static func mode(for audience: UserBookAnnotationAudience) -> Mode {
        switch audience.visibility {
        case .allClubs: .allClubs
        case .private, .unknown: .onlyMe
        case .club: .pickClubs
        }
    }

    private var selection: UserBookAnnotationAudience {
        switch mode {
        case .onlyMe: .private
        case .allClubs: .allClubs
        case .pickClubs: .selectedClubs(Array(draftClubBookIDs))
        }
    }

    private var canApply: Bool {
        !isApplying && selection.isValid && !(mode == .pickClubs && draftClubBookIDs.isEmpty)
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    Picker(copy.bookNoteAudienceTitle, selection: $mode) {
                        Text(copy.bookNoteAudienceOnlyMe).tag(Mode.onlyMe)
                        Text(copy.bookNoteAudienceAllClubs).tag(Mode.allClubs)
                        Text(copy.bookNoteAudienceMyClubs).tag(Mode.pickClubs)
                    }
                    .pickerStyle(.inline)
                    .labelsHidden()
                    .accessibilityIdentifier("note.audience.mode")
                }

                if mode == .pickClubs {
                    Section(copy.bookNoteAudiencePerClub) {
                        clubChecklist
                    }
                }

                if mode != .onlyMe {
                    Section {
                        Toggle(copy.shareWithCommunityLabel, isOn: $draftShared)
                            .tint(BookclubColor.primary)
                            .accessibilityIdentifier("note.share-community.editor")
                    } footer: {
                        Text(copy.shareWithCommunityHelp)
                    }
                }
            }
            .disabled(isApplying)
            .navigationTitle(copy.bookNoteAudienceTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) {
                        guard canApply else { return }
                        onApply(selection, mode == .onlyMe ? false : draftShared)
                    }
                    .disabled(!canApply)
                }
            }
            .onChange(of: initialSelection) { _, new in
                mode = Self.mode(for: new)
                draftClubBookIDs = Set(new.clubBookIDs)
            }
            .onChange(of: initialShared) { _, new in draftShared = new }
            .interactiveDismissDisabled(isApplying)
        }
    }

    @ViewBuilder
    private var clubChecklist: some View {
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
                draftClubBookIDs = Set(options.map(\.clubBookID))
            }
            .disabled(isApplying || draftClubBookIDs.count == options.count)

            ForEach(options) { option in
                Toggle(
                    option.clubName,
                    isOn: Binding(
                        get: { draftClubBookIDs.contains(option.clubBookID) },
                        set: { checked in
                            if checked {
                                draftClubBookIDs.insert(option.clubBookID)
                            } else {
                                draftClubBookIDs.remove(option.clubBookID)
                            }
                        }
                    )
                )
            }
        }
    }
}

struct BookclubCompletionStats: Equatable {
    let pagesRead: Int
    let durationDays: Int?
    let dayStreak: Int?

    init(pagesRead: Int, durationDays: Int?, dayStreak: Int? = nil) {
        self.pagesRead = max(0, pagesRead)
        self.durationDays = durationDays
        self.dayStreak = dayStreak
    }

    init(entry: LibraryBook, dayStreak: Int? = nil) {
        pagesRead = max(0, entry.currentPage)
        if let duration = entry.record?.elapsedDuration {
            durationDays = max(1, Int(duration / (24 * 60 * 60)))
        } else {
            durationDays = nil
        }
        self.dayStreak = dayStreak
    }
}

/// A small finish moment, kept native so it feels like part of the reading room rather
/// than a detached effect. The card is the result; the short burst simply gives the state
/// change a visible beginning and end.
struct BookclubFinishCelebration: View {
    let copy: BookclubCopy
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            BookclubFinishCard(copy: copy, stats: stats, onDismiss: onDismiss)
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
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    init(
        copy: BookclubCopy,
        stats: BookclubCompletionStats? = nil,
        onDismiss: @escaping () -> Void
    ) {
        self.copy = copy
        self.stats = stats
        self.onDismiss = onDismiss
    }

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

                if let stats {
                    BookclubCompletionStatsRow(stats: stats, copy: copy)
                }

                Button(copy.bookCelebrationDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .padding(.top, BookclubSpace.s1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}

private struct BookclubCompletionStatsRow: View {
    let stats: BookclubCompletionStats
    let copy: BookclubCopy

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            BookclubStatTile(
                value: stats.pagesRead,
                label: copy.bookCompletionPages,
                ink: BookclubColor.tertiary
            )
            if let durationDays = stats.durationDays {
                BookclubStatTile(value: durationDays, label: copy.bookCompletionDays)
            }
            if let dayStreak = stats.dayStreak {
                BookclubStatTile(value: dayStreak, label: copy.bookCompletionStreak)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, BookclubSpace.s3)
    }
}

// MARK: - Page sheet

/// Where the page actually gets set. A number the size of a headline, a track wide
/// enough to drag with a thumb, and bounded chapter-sized jumps that remain useful at
/// both ends of the book.
///
/// Home presents this too: updating a page is the one thing worth doing without first
/// going somewhere to do it.
struct BookPageSheet: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let onSave: (Int, Bool, PartialDate?) async -> Bool

    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var page: Double
    @State private var readAt: PartialDate? = PartialDate.today()
    @State private var isSaving = false

    init(entry: LibraryBook, copy: BookclubCopy, onSave: @escaping (Int, Bool, PartialDate?) async -> Bool) {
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
        ScrollView {
            content
        }
        .scrollBounceBehavior(.basedOnSize)
        .background(BookclubColor.surface)
    }

    private var content: some View {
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

            HStack {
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
                .accessibilityIdentifier("reading.progress.value")

                Spacer(minLength: 0)

                Button(copy.bookFinishAction) {
                    save(page: entry.pageCount, finishing: true)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .sm, fullWidth: false))
                .frame(minHeight: BookclubSpace.tapTarget)
                .disabled(entry.isFinished || isSaving)
            }

            Slider(value: $page, in: 0...pageCount, step: 1)
                .tint(BookclubColor.tertiary)
                .sensoryFeedback(.selection, trigger: current)
                .disabled(isSaving)

            HStack(spacing: BookclubSpace.pageJumpGap) {
                ForEach(bookPageJumpOffsets, id: \.self) { jump in
                    Button(jump > 0 ? "+\(jump)" : "\(jump)") {
                        page = Double(clampedBookPage(from: current, by: jump, maximum: Int(pageCount)))
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .ghost,
                            size: .sm,
                            fullWidth: true,
                            accent: jump > 0 ? BookclubColor.tertiary : BookclubColor.error
                        )
                    )
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                    .disabled(isSaving)
                }
            }

            BookclubPartialDatePicker(
                title: copy.bookPageReadDateLabel,
                unknownLabel: copy.partialDateReadingDateUnknown,
                copy: copy,
                identifier: "reading.progress.read-date",
                value: $readAt
            )
            .disabled(isSaving)

            Button(copy.bookSavePage) {
                save(page: current, finishing: savesAtLastPage)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: isSaving))
            .accessibilityIdentifier("reading.progress.save")
            .disabled(isSaving)
        }
        .padding(BookclubSpace.containerMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }

    private func save(page target: Int, finishing: Bool) {
        guard !isSaving else { return }
        isSaving = true

        Task {
            let didSave = await onSave(target, finishing, readAt)
            isSaving = false
            if didSave {
                dismiss()
            }
        }
    }
}

let bookPageJumpOffsets = [-10, -5, -1, 1, 5, 10]

func clampedBookPage(from page: Int, by jump: Int, maximum: Int) -> Int {
    min(max(page + jump, 0), max(maximum, 0))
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
