import Foundation
import SwiftUI

private extension LibraryBook {
    var sharedReadingImportRecords: [APIReadingRecord] {
        var seen = Set<String>()
        return ([record].compactMap { $0 } + history)
            .filter { [.reading, .paused, .completed].contains($0.status) }
            .filter { seen.insert($0.id).inserted }
            .sorted {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
    }
}

private extension APISharedReadingRound {
    func replacing(_ reading: APIClubReading) -> APISharedReadingRound {
        APISharedReadingRound(
            id: id,
            clubId: clubId,
            clubBookId: clubBookId,
            state: state,
            startsAt: startsAt,
            deadlineAt: deadlineAt,
            durationDays: durationDays,
            lateJoinPolicySnapshot: lateJoinPolicySnapshot,
            importCountingPolicySnapshot: importCountingPolicySnapshot,
            importedReadingPointPolicySnapshot: importedReadingPointPolicySnapshot,
            startedAt: startedAt,
            finalizedAt: finalizedAt,
            readings: readings.map { $0.id == reading.id ? reading : $0 }
        )
    }
}

/// Round setup and lifecycle live on their own route so the Club detail remains a
/// scannable overview. Random suggestions are local previews; only confirmation writes.
struct SharedReadingView: View {
    let clubID: String
    let club: APIClub?
    let books: [APIClubBook]
    let store: LibraryStore
    let service: ClubService

    @State private var rounds: [APISharedReadingRound] = []
    @State private var isLoading = true
    @State private var isSubmitting = false
    @State private var errorMessage: String?
    @State private var showingSetup = false
    @State private var editingRound: APISharedReadingRound?

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var canManage: Bool {
        guard club?.state == .open,
              let membership = club?.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return ClubAccess.canManage(role: membership.role)
    }

    private var currentRound: APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    private var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return books.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var finalizedRounds: [APISharedReadingRound] {
        rounds.filter { $0.state == .finalized }
    }

    var body: some View {
        BookclubPage(topPadding: 0, bottomPadding: BookclubSpace.s1, showsPattern: false) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.sharedReadingTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingSubtitle)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if isLoading, rounds.isEmpty {
                    ProgressView(copy.sharedReadingLoading)
                        .frame(maxWidth: .infinity, alignment: .leading)
                } else {
                    if let errorMessage {
                        BookclubNotice(text: errorMessage, tone: .error)
                    }

                    if let currentRound {
                        roundCard(currentRound)
                    } else if errorMessage == nil {
                        BookclubCard(padding: BookclubSpace.cardPadding) {
                            Label(copy.sharedReadingNoRound, systemImage: "books.vertical")
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                        }
                    }

                    if canManage, currentRound == nil {
                        if eligibleBooks.isEmpty {
                            BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
                        } else {
                            Button { showingSetup = true } label: {
                                Label(copy.sharedReadingChoose, systemImage: "shuffle")
                                    .frame(maxWidth: .infinity)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                            .disabled(isSubmitting)
                        }
                    }

                    if !finalizedRounds.isEmpty {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            Text(copy.sharedReadingHistory)
                                .bookclubText(.headlineSm)
                                .foregroundStyle(BookclubColor.onSurface)
                            ForEach(finalizedRounds) { round in
                                historyRow(round)
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .task { await load() }
        .refreshable { await load() }
        .sheet(isPresented: $showingSetup) {
            SharedReadingSetupSheet(
                books: eligibleBooks,
                defaultDuration: club?.sharedReadingDurationDays ?? 30,
                isSubmitting: isSubmitting
            ) { bookID, startsAt, duration in
                await createRound(bookID: bookID, startsAt: startsAt, duration: duration)
            }
        }
        .sheet(item: $editingRound) { round in
            SharedReadingScheduleSheet(round: round, isSubmitting: isSubmitting) { startsAt, duration in
                await updateSchedule(round, startsAt: startsAt, duration: duration)
            }
        }
    }

    private func roundCard(_ round: APISharedReadingRound) -> some View {
        let book = books.first { $0.id == round.clubBookId }
        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }

        return BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                let roundStatus: (label: String, systemImage: String) = switch round.state {
                case .active: (copy.sharedReadingNow, "book.fill")
                case .scheduled: (copy.sharedReadingStartsSoon, "calendar")
                case .finalized, .unknown:
                    (copy.sharedReadingStateUnavailable, "questionmark.circle")
                }
                Label(roundStatus.label, systemImage: roundStatus.systemImage)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.primary)

                Text(book?.book.title ?? copy.sharedReadingBookFallback)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.sharedReadingDeadline(formattedDate(round.deadlineAt)))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if canManage {
                    roundManagerActions(round)
                }

                if round.state == .active, let viewerReading {
                    switch viewerReading.lifecycle {
                    case "pending":
                        pendingSelection(viewerReading, round: round)
                    case "suspended":
                        BookclubNotice(text: copy.sharedReadingSuspended, tone: .info)
                    default:
                        EmptyView()
                    }
                }
            }
        }
    }

    @ViewBuilder
    private func roundManagerActions(_ round: APISharedReadingRound) -> some View {
        if round.state == .scheduled {
            ViewThatFits(in: .horizontal) {
                HStack(spacing: BookclubSpace.stackSm) {
                    scheduledRoundActions(round)
                }
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    scheduledRoundActions(round)
                }
            }
        } else if round.state == .active {
            HStack(spacing: BookclubSpace.stackSm) {
                Menu {
                    ForEach([7, 14, 30], id: \.self) { days in
                        Button(copy.sharedReadingExtendDays(days)) {
                            Task { await extend(round, days: days) }
                        }
                    }
                } label: {
                    Label(copy.sharedReadingExtend, systemImage: "calendar.badge.plus")
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)

                Button(copy.sharedReadingFinalize) {
                    Task { await perform(.finalize, on: round) }
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)
            }
        }
    }

    @ViewBuilder
    private func scheduledRoundActions(_ round: APISharedReadingRound) -> some View {
        Button(copy.sharedReadingEditSchedule) {
            editingRound = round
        }
        .buttonStyle(.bordered)
        .disabled(isSubmitting)

        Button(copy.sharedReadingStartNow) {
            Task { await perform(.start, on: round) }
        }
        .buttonStyle(.bordered)
        .disabled(isSubmitting)

        Button(copy.sharedReadingCancelRound, role: .destructive) {
            Task { await cancel(round) }
        }
        .buttonStyle(.bordered)
        .disabled(isSubmitting)
    }

    @ViewBuilder
    private func pendingSelection(_ reading: APIClubReading, round: APISharedReadingRound) -> some View {
        let deadlinePassed = hasDeadlinePassed(round)
        let imports = eligibleImportRecords(for: round, deadlinePassed: deadlinePassed)

        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.sharedReadingPending)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurface)

            if deadlinePassed {
                BookclubNotice(text: copy.sharedReadingDeadlinePassed, tone: .info)
            } else {
                Button(copy.sharedReadingStartNew) {
                    Task { await select(reading, selection: .startNew) }
                }
                .buttonStyle(.bordered)
                .disabled(isSubmitting)
            }

            if !imports.isEmpty {
                Text(copy.sharedReadingImportTitle)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                ForEach(imports) { record in
                    Button {
                        Task {
                            await select(
                                reading,
                                selection: .importExisting,
                                recordID: record.id
                            )
                        }
                    } label: {
                        Label(
                            copy.sharedReadingImportRecord(
                                readingStatusLabel(record.status),
                                formattedDate(record.updatedAt)
                            ),
                            systemImage: "arrow.trianglehead.merge"
                        )
                    }
                    .buttonStyle(.bordered)
                    .disabled(isSubmitting)
                }
            }
        }
    }

    private func historyRow(_ round: APISharedReadingRound) -> some View {
        let title = books.first { $0.id == round.clubBookId }?.book.title
            ?? copy.sharedReadingBookFallback
        let finishedAt = round.finalizedAt ?? round.deadlineAt

        return BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(spacing: BookclubSpace.stackMd) {
                Image(systemName: "checkmark.circle")
                    .foregroundStyle(BookclubColor.primary)
                    .accessibilityHidden(true)
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(title)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingFinished(formattedDate(finishedAt)))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer(minLength: 0)
                if canManage, currentRound == nil {
                    Button(copy.sharedReadingReopen) {
                        Task { await perform(.reopen, on: round) }
                    }
                    .buttonStyle(.bordered)
                    .disabled(isSubmitting)
                }
            }
        }
    }

    private func eligibleImportRecords(
        for round: APISharedReadingRound,
        deadlinePassed: Bool
    ) -> [APIReadingRecord] {
        guard let targetBookID = books.first(where: { $0.id == round.clubBookId })?.book.id else {
            return []
        }

        return store.books
            .filter { $0.book.id == targetBookID }
            .flatMap(\.sharedReadingImportRecords)
            .filter { !deadlinePassed || $0.status == .completed }
    }

    private func hasDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
        guard let deadline = APITimestamp.parse(round.deadlineAt) else { return false }
        return Date() > deadline
    }

    private func readingStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    private func formattedDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = settings.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }

    private func load() async {
        isLoading = true
        defer { isLoading = false }
        do {
            rounds = try await service.contractService.listSharedReadingRounds(clubID: clubID)
            errorMessage = nil
        } catch {
            errorMessage = copy.sharedReadingLoadFailed
        }
    }

    private func createRound(bookID: String, startsAt: Date?, duration: Int) async -> Bool {
        guard !isSubmitting else { return false }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let round = try await service.command("createSharedReadingRound:\(clubID)") {
                try await service.contractService.createSharedReadingRound(
                    clubID: clubID,
                    clubBookID: bookID,
                    startsAt: startsAt.map(Self.isoString),
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            rounds.insert(round, at: 0)
            errorMessage = nil
            _ = await store.reload()
            return true
        } catch {
            errorMessage = copy.sharedReadingSelectFailed
            return false
        }
    }

    private func updateSchedule(
        _ round: APISharedReadingRound,
        startsAt: Date,
        duration: Int
    ) async -> Bool {
        guard !isSubmitting else { return false }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "patchSharedReadingRound:\(clubID):\(round.id)"
            ) {
                try await service.contractService.patchSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    startsAt: Self.isoString(startsAt),
                    durationDays: duration,
                    clientMutationID: mutationID
                )
            }
            replaceRound(updated)
            errorMessage = nil
            _ = await store.reload()
            return true
        } catch {
            errorMessage = copy.sharedReadingUpdateFailed
            return false
        }
    }

    private enum RoundCommand {
        case start
        case finalize
        case reopen
    }

    private func perform(_ command: RoundCommand, on round: APISharedReadingRound) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated: APISharedReadingRound
            switch command {
            case .start:
                updated = try await service.command(
                    "startSharedReadingRound:\(clubID):\(round.id)"
                ) {
                    try await service.contractService.startSharedReadingRound(
                        clubID: clubID,
                        roundID: round.id,
                        clientMutationID: mutationID
                    )
                }
            case .finalize:
                updated = try await service.command(
                    "finalizeSharedReadingRound:\(clubID):\(round.id)"
                ) {
                    try await service.contractService.finalizeSharedReadingRound(
                        clubID: clubID,
                        roundID: round.id,
                        clientMutationID: mutationID
                    )
                }
            case .reopen:
                updated = try await service.command(
                    "reopenSharedReadingRound:\(clubID):\(round.id)"
                ) {
                    try await service.contractService.reopenSharedReadingRound(
                        clubID: clubID,
                        roundID: round.id,
                        clientMutationID: mutationID
                    )
                }
            }
            replaceRound(updated)
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = copy.sharedReadingUpdateFailed
        }
    }

    private func extend(_ round: APISharedReadingRound, days: Int) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "extendSharedReadingRound:\(clubID):\(round.id)"
            ) {
                try await service.contractService.extendSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    days: days,
                    clientMutationID: mutationID
                )
            }
            replaceRound(updated)
            errorMessage = nil
        } catch {
            errorMessage = copy.sharedReadingUpdateFailed
        }
    }

    private func cancel(_ round: APISharedReadingRound) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            try await service.command("cancelSharedReadingRound:\(clubID):\(round.id)") {
                try await service.contractService.cancelSharedReadingRound(
                    clubID: clubID,
                    roundID: round.id,
                    clientMutationID: mutationID
                )
            }
            rounds.removeAll { $0.id == round.id }
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = copy.sharedReadingUpdateFailed
        }
    }

    private func select(
        _ reading: APIClubReading,
        selection: ClubReadingSelection,
        recordID: String? = nil
    ) async {
        guard !isSubmitting else { return }
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationID = UUID().uuidString

        do {
            let updated = try await service.command(
                "selectPendingClubReading:\(clubID):\(reading.id)"
            ) {
                try await service.contractService.selectPendingClubReading(
                    clubID: clubID,
                    readingID: reading.id,
                    selection: selection,
                    readingRecordID: recordID,
                    clientMutationID: mutationID
                )
            }
            rounds = rounds.map { $0.replacing(updated) }
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = copy.sharedReadingUpdateFailed
        }
    }

    private func replaceRound(_ updated: APISharedReadingRound) {
        if let index = rounds.firstIndex(where: { $0.id == updated.id }) {
            rounds[index] = updated
        } else {
            rounds.insert(updated, at: 0)
        }
    }

    private static func isoString(_ date: Date) -> String {
        ISO8601DateFormatter().string(from: date)
    }
}

private struct SharedReadingSetupSheet: View {
    let books: [APIClubBook]
    let isSubmitting: Bool
    let onConfirm: (String, Date?, Int) async -> Bool

    @State private var selectedBookID: String?
    @State private var isRandomPreview = false
    @State private var startsNow = true
    @State private var scheduledDate = Date().addingTimeInterval(3_600)
    @State private var duration: Int
    @State private var didFail = false

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }
    private var selectedBook: APIClubBook? {
        books.first { $0.id == selectedBookID }
    }

    init(
        books: [APIClubBook],
        defaultDuration: Int,
        isSubmitting: Bool,
        onConfirm: @escaping (String, Date?, Int) async -> Bool
    ) {
        self.books = books
        self.isSubmitting = isSubmitting
        self.onConfirm = onConfirm
        _duration = State(initialValue: min(365, max(1, defaultDuration)))
    }

    var body: some View {
        NavigationStack {
            Form {
                if didFail {
                    Section {
                        BookclubNotice(text: copy.sharedReadingSelectFailed, tone: .error)
                    }
                }

                Section(copy.sharedReadingBookSection) {
                    if books.isEmpty {
                        Text(copy.sharedReadingNoEligibleBooks)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    } else {
                        ForEach(books) { book in
                            Button {
                                selectedBookID = book.id
                                isRandomPreview = false
                            } label: {
                                HStack {
                                    Text(book.book.title)
                                    Spacer(minLength: 0)
                                    if selectedBookID == book.id, !isRandomPreview {
                                        Image(systemName: "checkmark")
                                            .accessibilityHidden(true)
                                    }
                                }
                            }
                            .foregroundStyle(BookclubColor.onSurface)
                        }

                        Button {
                            randomize()
                        } label: {
                            Label(
                                isRandomPreview
                                    ? copy.sharedReadingReroll
                                    : copy.sharedReadingSurprise,
                                systemImage: "shuffle"
                            )
                        }

                        if isRandomPreview, let selectedBook {
                            Text(copy.sharedReadingSelectedBook(selectedBook.book.title))
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.primary)
                        }
                    }
                }

                Section(copy.sharedReadingTimingSection) {
                    Picker(copy.sharedReadingTimingLabel, selection: $startsNow) {
                        Text(copy.sharedReadingStartNow).tag(true)
                        Text(copy.sharedReadingSchedule).tag(false)
                    }
                    .pickerStyle(.segmented)

                    if !startsNow {
                        DatePicker(
                            copy.sharedReadingStartsLabel,
                            selection: $scheduledDate,
                            in: Date()...
                        )
                    }

                    Text(copy.sharedReadingRoundDuration)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    HStack(spacing: BookclubSpace.stackSm) {
                        ForEach([14, 30, 60], id: \.self) { days in
                            Button(copy.sharedReadingDays(days)) {
                                duration = days
                            }
                            .buttonStyle(.bordered)
                        }
                    }

                    Stepper(copy.sharedReadingDays(duration), value: $duration, in: 1...365)
                }
            }
            .navigationTitle(copy.sharedReadingChoose)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.closeAction) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.sharedReadingStart) {
                        confirm()
                    }
                    .disabled(selectedBookID == nil || isSubmitting)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    private func randomize() {
        let alternatives = books.filter { $0.id != selectedBookID }
        selectedBookID = (alternatives.isEmpty ? books : alternatives).randomElement()?.id
        isRandomPreview = selectedBookID != nil
    }

    private func confirm() {
        guard let selectedBookID, !isSubmitting else { return }
        didFail = false
        Task {
            let succeeded = await onConfirm(
                selectedBookID,
                startsNow ? nil : scheduledDate,
                duration
            )
            if succeeded {
                dismiss()
            } else {
                didFail = true
            }
        }
    }
}

private struct SharedReadingScheduleSheet: View {
    let round: APISharedReadingRound
    let isSubmitting: Bool
    let onConfirm: (Date, Int) async -> Bool

    @State private var startsAt: Date
    @State private var duration: Int
    @State private var didFail = false

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(
        round: APISharedReadingRound,
        isSubmitting: Bool,
        onConfirm: @escaping (Date, Int) async -> Bool
    ) {
        self.round = round
        self.isSubmitting = isSubmitting
        self.onConfirm = onConfirm
        let earliest = Date().addingTimeInterval(60)
        let current = APITimestamp.parse(round.startsAt) ?? earliest
        _startsAt = State(initialValue: max(earliest, current))
        _duration = State(initialValue: min(365, max(1, round.durationDays)))
    }

    var body: some View {
        NavigationStack {
            Form {
                if didFail {
                    Section {
                        BookclubNotice(text: copy.sharedReadingUpdateFailed, tone: .error)
                    }
                }

                Section(copy.sharedReadingTimingSection) {
                    DatePicker(
                        copy.sharedReadingStartsLabel,
                        selection: $startsAt,
                        in: Date()...
                    )
                    Stepper(copy.sharedReadingDays(duration), value: $duration, in: 1...365)
                }
            }
            .navigationTitle(copy.sharedReadingEditSchedule)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(copy.cancelAction) { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.sharedReadingSaveSchedule) {
                        confirm()
                    }
                    .disabled(isSubmitting)
                }
            }
        }
        .bookclubSheet([.medium])
    }

    private func confirm() {
        guard !isSubmitting else { return }
        didFail = false
        Task {
            if await onConfirm(startsAt, duration) {
                dismiss()
            } else {
                didFail = true
            }
        }
    }
}
