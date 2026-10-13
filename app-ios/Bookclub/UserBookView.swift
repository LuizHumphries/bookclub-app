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
    @State private var composerTarget: NoteComposerTarget?
    @State private var annotationTab = UserBookAnnotationKind.note
    @State private var audienceOptions: [ClubBookAudienceOption] = []
    @State private var isShowingAudiencePicker = false
    @State private var isLoadingAudienceOptions = false
    @State private var audiencePickerInitialSelection = UserBookAnnotationAudience.allClubs
    @State private var audiencePickerAnnotationID: String?
    @State private var audiencePickerInitialShared = false
    @State private var isShowingAllNotes = false
    @State private var isShowingReview = false
    @State private var reviewFullHeight: CGFloat = 0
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

    /// Composer from inside a "view more" sheet: dismiss it first, since one presenter cannot
    /// stack a second sheet over a sibling.
    private func presentComposer(_ target: NoteComposerTarget) {
        guard isShowingAllNotes || isShowingReview else {
            composerTarget = target
            return
        }
        isShowingAllNotes = false
        isShowingReview = false
        Task {
            try? await Task.sleep(for: .milliseconds(400))
            composerTarget = target
        }
    }

    private func reviewSheet() -> some View {
        NavigationStack {
            ScrollView {
                if let review = entry?.reviewAnnotation {
                    Text(review.text ?? "")
                        .bookclubText(.bodyMdStrong)
                        .foregroundStyle(BookclubColor.onSurface)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(BookclubSpace.containerMargin)
                }
            }
            .background { BookclubNookArtBackground() }
            .navigationTitle(copy.bookReviewTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(copy.bookEditReviewShort) {
                        if let review = entry?.reviewAnnotation {
                            presentComposer(NoteComposerTarget(annotation: review))
                        }
                    }
                    .accessibilityIdentifier("review.sheet.edit")
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingReview = false }
                }
            }
        }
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
            .background { BookclubNookArtBackground() }
            .navigationTitle(copy.bookNotesAllTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarLeading) {
                    Button(copy.bookWriteNote) { presentComposer(NoteComposerTarget(annotation: nil)) }
                        .accessibilityIdentifier("notes.write")
                }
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

                            BookclubActionGroup {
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

                    // Pinned to the cover's bottom edge: the spacer absorbs whatever
                    // height the cover has over the text.
                    Spacer(minLength: 0)

                    NavigationLink(value: AppRoute.bookDetails(entry.id)) {
                        HStack(spacing: BookclubSpace.micro) {
                            Text(copy.bookViewMoreDetails)
                                .bookclubText(.labelBold)
                            Image(systemName: "chevron.right")
                                .bookclubIcon(BookclubIcon.sm)
                        }
                        .foregroundStyle(BookclubColor.primary)
                        .frame(minHeight: BookclubSpace.tapTarget, alignment: .bottomLeading)
                        .contentShape(Rectangle())
                    }
                    .buttonStyle(BookclubPressStyle())
                    .accessibilityIdentifier("book.details.open")
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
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

            Picker(copy.bookNotesTitle, selection: $annotationTab) {
                Text(copy.bookTabNotes).tag(UserBookAnnotationKind.note)
                Text(copy.bookTabReviews).tag(UserBookAnnotationKind.review)
            }
            .pickerStyle(.segmented)
            .accessibilityIdentifier("annotations.tab")

            if annotationTab == .review {
                reviewCard(entry)
            } else {
                BookclubCard(padding: BookclubSpace.cardPadding) {
                    VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                        if !entry.notesLoaded {
                            if notesLoadFailed {
                                BookclubNotice(text: copy.bookLoadFailed, isError: true)
                                Button(copy.libraryRetry) { Task { await loadNotes() } }
                                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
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
                        }

                        if entry.notes.isEmpty {
                            Button(copy.bookCreateNote) {
                                composerTarget = NoteComposerTarget(annotation: nil)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                            .disabled(!entry.notesLoaded || isWorking)
                            .accessibilityIdentifier("note.create")
                        } else {
                            annotationFooter(
                                viewMore: entry.notes.count > Self.noteCap
                                    ? { isShowingAllNotes = true } : nil,
                                viewMoreID: "notes.see-all",
                                writeLabel: copy.bookWriteNote,
                                writeID: "note.create",
                                isEnabled: entry.notesLoaded && !isWorking
                            ) { composerTarget = NoteComposerTarget(annotation: nil) }
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .disabled(isWorking)
                }
            }
        }
        .confirmationDialog(
                isDeletingReview ? copy.bookDeleteReviewTitle : copy.bookDeleteNoteTitle,
                isPresented: Binding(
                    get: { isConfirmingNoteDelete && !isShowingAllNotes },
                    set: { isConfirmingNoteDelete = $0 }
                ),
                titleVisibility: .visible
            ) {
                noteDeleteDialogActions()
            } message: {
                Text(isDeletingReview ? copy.bookDeleteReviewBody : copy.bookDeleteNoteBody)
            }
    }

    // MARK: Review

    private var isDeletingReview: Bool {
        guard let id = noteToDelete?.annotationID else { return false }
        return entry?.reviewAnnotation?.annotationId == id
    }

    /// The review clamped to a fixed height; overflow fades into the card instead of cutting off.
    private func reviewPreview(_ text: String, accent: BookclubAccent) -> some View {
        Text(text)
            .bookclubText(.bodyMdStrong)
            .foregroundStyle(accent.ink)
            .multilineTextAlignment(.leading)
            .fixedSize(horizontal: false, vertical: true)
            .background(
                GeometryReader { proxy in
                    Color.clear.preference(key: ReviewHeightKey.self, value: proxy.size.height)
                }
            )
            .frame(maxWidth: .infinity, maxHeight: BookclubReviewMetric.previewMaxHeight, alignment: .topLeading)
            .clipped()
            .overlay(alignment: .bottom) {
                if reviewFullHeight > BookclubReviewMetric.previewMaxHeight {
                    LinearGradient(
                        colors: [accent.fill.opacity(0), accent.fill],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                    .frame(height: BookclubReviewMetric.previewFadeHeight)
                    .allowsHitTesting(false)
                }
            }
            .onPreferenceChange(ReviewHeightKey.self) { reviewFullHeight = $0 }
            .contentShape(Rectangle())
    }

    /// The write action first, "view more" (only when there is more) under it.
    private func annotationFooter(
        viewMore: (() -> Void)?,
        viewMoreID: String,
        writeLabel: String,
        writeID: String,
        isEnabled: Bool,
        write: @escaping () -> Void
    ) -> some View {
        BookclubActionGroup {
            Button(writeLabel, action: write)
                .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                .disabled(!isEnabled)
                .accessibilityIdentifier(writeID)
            if let viewMore {
                Button(copy.bookViewMore, action: viewMore)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    .accessibilityIdentifier(viewMoreID)
            }
        }
    }

    /// The reader's one review, on the Reviews tab with an emphasized card. Tapping the text
    /// edits it; the kind itself never changes. Before one exists the tab invites writing it.
    @ViewBuilder
    private func reviewCard(_ entry: LibraryBook) -> some View {
        if let review = entry.reviewAnnotation {
            let accent = BookclubAccent.lagoon
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                BookclubCard(padding: BookclubSpace.stackSm, fill: accent.fill) {
                    VStack(alignment: .leading, spacing: 0) {
                        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                            Button {
                                composerTarget = NoteComposerTarget(annotation: review)
                            } label: {
                                reviewPreview(review.text ?? "", accent: accent)
                            }
                            .buttonStyle(BookclubPressStyle())
                            .accessibilityHint(copy.bookReviewEdit)
                            .accessibilityIdentifier("review.edit")

                            Button {
                                noteToDelete = BookNoteDeletion(
                                    index: 0,
                                    notes: entry.notes,
                                    annotationID: review.annotationId
                                )
                                isConfirmingNoteDelete = true
                            } label: {
                                Image(systemName: "trash")
                                    .bookclubIcon(BookclubIcon.sm)
                                    .foregroundStyle(accent.ink)
                                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                                    .contentShape(Rectangle())
                            }
                            .buttonStyle(BookclubPressStyle(scale: 0.9))
                            .disabled(isWorking)
                            .accessibilityLabel(copy.bookDeleteReview)
                        }

                        audienceChip(
                            for: review,
                            audience: review.audience,
                            accent: accent,
                            in: entry
                        )

                        annotationFooter(
                            viewMore: reviewFullHeight > BookclubReviewMetric.previewMaxHeight
                                ? { isShowingReview = true } : nil,
                            viewMoreID: "review.see-all",
                            writeLabel: copy.bookEditReviewShort,
                            writeID: "review.write",
                            isEnabled: !isWorking
                        ) { composerTarget = NoteComposerTarget(annotation: review) }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
        } else {
            BookclubCard(padding: BookclubSpace.cardPadding) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.bookReviewsEmpty)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)

                    Button(copy.bookCreateReview) {
                        composerTarget = NoteComposerTarget(annotation: nil, initialKind: .review)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                    .disabled(!entry.notesLoaded || isWorking)
                    .accessibilityIdentifier("review.create")
                }
                .frame(maxWidth: .infinity, alignment: .leading)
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
        Text(copy.bookNotesTitle)
            .bookclubText(.headlineLg)
            .foregroundStyle(BookclubColor.onSurface)
            .accessibilityAddTraits(.isHeader)
    }

    private static let noteCap = 3

    @ViewBuilder
    private func noteDeleteDialogActions() -> some View {
        if let deletion = noteToDelete {
            Button(isDeletingReview ? copy.bookDeleteReview : copy.bookDeleteNote, role: .destructive) {
                let wasReview = isDeletingReview
                noteToDelete = nil
                run(
                    confirming: true,
                    successMessage: wasReview ? copy.bookReviewDeleted : copy.bookNoteDeleted,
                    failureMessage: wasReview ? copy.bookReviewDeleteFailed : copy.bookNoteDeleteFailed,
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
        let textAnnotations = entry.noteAnnotations.filter { $0.kind == .note && $0.text != nil }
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
            VStack(alignment: .leading, spacing: 0) {
                Text(note)
                    .bookclubText(.bodyMdStrong)
                    .foregroundStyle(accent.ink)
                    .fixedSize(horizontal: false, vertical: true)

                audienceChip(for: annotation, audience: audience, accent: accent, in: entry)
            }
            .frame(maxWidth: .infinity, alignment: .leading)

            Button {
                noteToDelete = BookNoteDeletion(
                    index: index,
                    notes: entry.notes,
                    annotationID: annotation?.annotationId
                )
                isConfirmingNoteDelete = true
            } label: {
                // Quiet by default: a destructive action should not out-shout the note
                // it belongs to. The confirmation dialog carries the weight.
                Image(systemName: "trash")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(accent.ink)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .contentShape(Rectangle())
            }
            .buttonStyle(BookclubPressStyle(scale: 0.9))
            .disabled(isWorking)
            .accessibilityLabel(copy.bookDeleteNote)
            .alignmentGuide(.top) { _ in
                (BookclubSpace.tapTarget - firstLineHeight) / 2
            }
        }
        .padding(BookclubSpace.stackSm)
        .background(accent.fill)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
    }

    /// The audience colours the note: moss for All clubs, amber for chosen clubs, cobalt
    /// for private. The note text carries the colour; the audience control stays quiet.
    private func noteAccent(for audience: UserBookAnnotationAudience) -> BookclubAccent {
        switch audience.visibility {
        case .allClubs: .moss
        case .private, .unknown: .cobalt
        case .club: .amber
        }
    }

    /// Always-visible audience of one note. Tapping opens the audience editor; legacy notes
    /// without a stable annotation id are read-only because the PATCH endpoints need it.
    /// A quiet text control under the note: no fill or outline, so the note stays the focus.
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
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "chevron.down")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(accent.ink)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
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

    /// New notes and reviews start visible to all the reader's clubs, as before; the composer's
    /// switch only decides whether the same text is also shown, anonymously, on the book page.
    /// Editing changes the text only: kind and audience are untouched.
    private func saveNote(
        _ text: String,
        kind: UserBookAnnotationKind,
        sharesWithCommunity: Bool,
        editing annotation: APIUserBookAnnotation?
    ) async -> NoteSaveResult {
        guard !isWorking else { return .failed }
        errorMessage = nil
        isWorking = true
        defer { isWorking = false }
        do {
            if let annotation {
                try await store.updateAnnotationText(text, annotationID: annotation.annotationId, for: bookID)
            } else {
                try await store.addNote(
                    text,
                    kind: kind,
                    for: bookID,
                    audience: .allClubs,
                    sharedWithCommunity: sharesWithCommunity
                )
            }
            toasts.show(copy.savedToast)
            return .saved
        } catch {
            if kind == .review, isReviewAlreadyExists(error) {
                // The server (or a stale local list) says a review exists: pick it up so the
                // composer can offer to edit it instead of surfacing a raw error.
                await loadNotes()
                return .reviewExists
            }
            toasts.show(copy.bookUpdateFailed, isError: true)
            return .failed
        }
    }

    private func isReviewAlreadyExists(_ error: Error) -> Bool {
        if case BookNoteDeletionError.reviewAlreadyExists = error { return true }
        return (error as? APIClientError)?.errorCode?.rawValue == "REVIEW_ALREADY_EXISTS"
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
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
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

/// Which annotation the composer sheet works on: nil creates, otherwise edits its text.
private struct NoteComposerTarget: Identifiable {
    let id = UUID()
    let annotation: APIUserBookAnnotation?
    var initialKind: UserBookAnnotationKind = .note
}

private enum NoteSaveResult {
    case saved
    case failed
    case reviewExists
}

/// "Create your note": a Note | Review choice, a text area with its live counter, and one
/// switch. The note itself always stays with the reader's clubs; the switch only adds an
/// anonymous copy on the book's page. Editing keeps the annotation's kind, so no choice.
private struct BookNoteComposerSheet: View {
    let copy: BookclubCopy
    let bookTitle: String
    let editing: APIUserBookAnnotation?
    let canWriteReview: Bool
    let onSave: (String, UserBookAnnotationKind, Bool) async -> NoteSaveResult
    let onEditExistingReview: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var text: String
    @State private var kind: UserBookAnnotationKind
    @State private var sharesWithCommunity = false
    @State private var isSaving = false
    @State private var reviewExists = false
    @FocusState private var isFocused: Bool

    init(
        copy: BookclubCopy,
        bookTitle: String,
        editing: APIUserBookAnnotation?,
        canWriteReview: Bool,
        initialKind: UserBookAnnotationKind = .note,
        onSave: @escaping (String, UserBookAnnotationKind, Bool) async -> NoteSaveResult,
        onEditExistingReview: @escaping () -> Void
    ) {
        self.copy = copy
        self.bookTitle = bookTitle
        self.editing = editing
        self.canWriteReview = canWriteReview
        self.onSave = onSave
        self.onEditExistingReview = onEditExistingReview
        _text = State(initialValue: editing?.text ?? "")
        _kind = State(initialValue: editing?.kind ?? (canWriteReview ? initialKind : .note))
    }

    private var trimmed: String { text.trimmingCharacters(in: .whitespacesAndNewlines) }
    private var count: Int { trimmed.unicodeScalars.count }
    private var isOverLimit: Bool { count > kind.characterLimit }

    private var title: String {
        switch (editing != nil, kind) {
        case (true, .review): copy.bookReviewEdit
        case (true, .note): copy.bookEditNoteTitle
        case (false, .review): copy.bookNewReviewTitle
        case (false, .note): copy.bookNewNoteTitle
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.metadataOptical) {
                    Text(title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(bookTitle)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(1)
                }

                if editing == nil, canWriteReview {
                    Picker(copy.bookNoteKindPicker, selection: $kind) {
                        Text(copy.bookKindNote).tag(UserBookAnnotationKind.note)
                        Text(copy.bookKindReview).tag(UserBookAnnotationKind.review)
                    }
                    .pickerStyle(.segmented)
                    .disabled(isSaving)
                    .accessibilityIdentifier("note.composer.kind")
                }

                VStack(alignment: .trailing, spacing: BookclubSpace.micro) {
                    BookclubField(
                        label: kind == .review ? copy.bookReviewLabel : copy.bookKindNote,
                        placeholder: kind == .review ? copy.bookReviewPlaceholder : copy.bookNotePlaceholder,
                        text: $text,
                        inputAccessibilityIdentifier: "note.composer.text",
                        isFocused: isFocused,
                        submitLabel: .return,
                        inputAutocapitalization: .sentences,
                        axis: .vertical,
                        lineLimit: 4...8,
                        minHeight: BookclubSpace.controlHeight * 2,
                        fieldAlignment: .topLeading
                    )
                    .focused($isFocused)
                    .disabled(isSaving)

                    Text(copy.bookTextCounter(count: count, max: kind.characterLimit))
                        .bookclubText(.labelSm)
                        .foregroundStyle(isOverLimit ? BookclubColor.error : BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                        .accessibilityIdentifier("note.composer.counter")
                }

                if editing == nil {
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Toggle(copy.shareWithCommunityLabel, isOn: $sharesWithCommunity)
                            .bookclubText(.labelBold)
                            .tint(BookclubColor.primary)
                            .disabled(isSaving)
                            .accessibilityIdentifier("note.share-community.draft")
                        Text(copy.shareWithCommunityHelp)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                }

                if reviewExists {
                    BookclubNotice(text: copy.bookReviewExists, isError: true)
                    Button(copy.bookReviewEdit, action: onEditExistingReview)
                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))
                        .accessibilityIdentifier("note.composer.edit-review")
                }

                Button(copy.bookNoteSave) {
                    guard !isSaving else { return }
                    isSaving = true
                    reviewExists = false
                    Task {
                        let result = await onSave(trimmed, kind, sharesWithCommunity)
                        isSaving = false
                        switch result {
                        case .saved: dismiss()
                        case .reviewExists: reviewExists = true
                        case .failed: break
                        }
                    }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: isSaving))
                .disabled(trimmed.isEmpty || isOverLimit || isSaving)
                .accessibilityIdentifier("note.composer.save")
            }
            .padding(BookclubSpace.containerMargin)
            .frame(maxWidth: .infinity, alignment: .topLeading)
        }
        .scrollBounceBehavior(.basedOnSize)
        .background { BookclubNookArtBackground() }
        .animation(.easeInOut(duration: 0.2), value: kind)
        .interactiveDismissDisabled(isSaving)
        .onAppear { isFocused = true }
    }
}

private struct ReviewHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0
    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) { value = max(value, nextValue()) }
}

/// The writing-nook artwork, blurred and faint along the top edge of a sheet.
struct BookclubNookArtBackground: View {
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        ZStack(alignment: .top) {
            BookclubColor.surface
            Color.clear
                .frame(height: BookclubNookArtMetric.height)
                .overlay(alignment: .top) {
                    Image(colorScheme == .dark ? "ReviewNookDark" : "ReviewNookLight")
                        .resizable()
                        .scaledToFill()
                }
                .clipped()
                .blur(radius: BookclubNookArtMetric.blurRadius)
                .opacity(BookclubNookArtMetric.opacity)
                .mask(
                    LinearGradient(
                        colors: [BookclubColor.surface, BookclubColor.surface.opacity(0)],
                        startPoint: .top,
                        endPoint: .bottom
                    )
                )
                .accessibilityHidden(true)
        }
        .ignoresSafeArea()
    }
}
