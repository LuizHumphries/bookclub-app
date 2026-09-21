import Foundation
import SwiftUI

/// The API code is stable behavior input, while its server message has no language
/// guarantee. Keep that diagnostic on the transport error and render localized copy.
func sharedReadingUpdateErrorMessage(
    _ error: Error,
    copy: BookclubCopy,
    fallback: String
) -> String {
    localizedAPIErrorMessage(for: error, copy: copy, fallback: fallback)
}

func sharedReadingRoundCanStart(_ round: APISharedReadingRound) -> Bool {
    round.state == .scheduled
}

func sharedReadingDidFinalize(
    previousState: SharedReadingRoundState?,
    currentState: SharedReadingRoundState
) -> Bool {
    currentState == .finalized && previousState != .finalized
}

func sharedReadingRoundNeedsParticipantSelection(
    _ round: APISharedReadingRound,
    viewerMembershipID: String?
) -> Bool {
    guard round.state == .active, let viewerMembershipID else { return false }
    return round.readings.contains {
        $0.clubMembershipId == viewerMembershipID &&
            $0.lifecycle == "pending" &&
            $0.outcome == nil
    }
}

func sharedReadingSelectionMutationKey(
    readingID: String,
    selection: ClubReadingSelection,
    recordID: String?
) -> String {
    "\(readingID):\(selection.rawValue):\(recordID ?? "")"
}

extension LibraryBook {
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

extension APISharedReadingRound {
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
            startedAt: startedAt,
            finalizedAt: finalizedAt,
            readings: readings.map { $0.id == reading.id ? reading : $0 }
        )
    }
}

@MainActor
func sharedReadingEligibleImportRecords(
    round: APISharedReadingRound,
    clubBook: APIClubBook?,
    club: APIClub?,
    store: LibraryStore,
    deadlinePassed: Bool
) -> [APIReadingRecord] {
    guard club?.allowsReadingImport ?? true,
          let targetBookID = clubBook?.book.id else {
        return []
    }

    return store.books
        .filter { $0.book.id == targetBookID }
        .flatMap(\.sharedReadingImportRecords)
        .filter { !deadlinePassed || $0.status == .completed }
}

@MainActor
func sharedReadingPreferredImportRecordID(
    clubBook: APIClubBook?,
    store: LibraryStore
) -> String? {
    guard let target = clubBook else { return nil }
    return store.books.first(where: {
        ($0.book.source == target.book.source && $0.book.id == target.book.id) ||
            ($0.book.source == target.book.source &&
                $0.book.externalId != nil &&
                $0.book.externalId == target.book.externalId)
    })?.record?.id
}

func sharedReadingDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
    guard let deadline = APITimestamp.parse(round.deadlineAt) else { return false }
    return Date() > deadline
}

private extension APIClubBook {
    func asPastRead(at timestamp: String?) -> APIClubBook {
        APIClubBook(
            id: id,
            clubId: clubId,
            state: "past_read",
            registeredAt: registeredAt,
            archivedAt: nil,
            pastReadAt: timestamp,
            shelfGraceEndsAt: nil,
            createdAt: createdAt,
            updatedAt: timestamp ?? updatedAt,
            book: book
        )
    }
}

struct SharedReadingLoadingState: View {
    let label: String
    var canManage = false

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                BookclubSkeletonLine(.labelBold, width: BookclubSpace.s6 * 3)
                VStack(spacing: 0) {
                    BookclubSkeletonLine(.headlineLg)
                    BookclubSkeletonLine(.headlineLg)
                }
                BookclubSkeletonLine(.labelSm, width: BookclubSpace.s6 * 4)
                if canManage {
                    HStack(spacing: BookclubSpace.stackSm) {
                        ForEach(0..<2, id: \.self) { _ in
                            Capsule().fill(BookclubColor.surfaceContainerHigh)
                                .frame(maxWidth: .infinity)
                                .frame(height: BookclubSpace.controlHeightSm)
                        }
                    }
                }
            }
        }
        .bookclubSkeleton(label: label)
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
    @State private var hasLoaded = false
    @State private var hasObservedRoundResponse = false
    @State private var loadGeneration: UInt64 = 0
    @State private var isSubmitting = false
    @State private var errorMessage: String?
    @State private var showingSetup = false
    @State private var editingRound: APISharedReadingRound?
    @State private var participantSelectionRound: APISharedReadingRound?
    @State private var immediateRoundToSelectID: String?
    @State private var pendingSelectionMutationIDs: [String: String] = [:]
    @State private var lastClubDataRefreshRevision: UInt64 = 0
    @State private var locallyFinalizedBookDates: [String: String] = [:]
    @State private var sharedReadingCompletion: SharedReadingCompletion?
    @State private var celebratedRoundIDs: Set<String> = []

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var canManage: Bool {
        guard club?.state == .open,
              let membership = club?.viewerMembership,
              membership.state == "active" else {
            return false
        }
        return ClubAccess.canManage(role: membership.role)
    }

    private var canSelectPendingParticipant: Bool {
        club?.state == .open && club?.viewerMembership?.state == "active"
    }

    private var currentRound: APISharedReadingRound? {
        rounds.first { $0.state == .active }
            ?? rounds.first { $0.state == .scheduled }
            ?? rounds.first {
                if case .unknown = $0.state { return true }
                return false
            }
    }

    private var linkedLibraryBookForCurrentRound: LibraryBook? {
        guard let round = currentRound,
              let book = displayedBooks.first(where: { $0.id == round.clubBookId }) else {
            return nil
        }

        let viewerReading = round.readings.first {
            $0.clubMembershipId == club?.viewerMembership?.id && $0.outcome == nil
        }
        guard viewerReading?.lifecycle != "pending",
              viewerReading?.lifecycle != "suspended" else {
            return nil
        }

        return store.books.first {
            ($0.book.source == book.book.source && $0.book.id == book.book.id) ||
                ($0.book.source == book.book.source &&
                    $0.book.externalId != nil &&
                    $0.book.externalId == book.book.externalId)
        }
    }

    private var eligibleBooks: [APIClubBook] {
        let retainedBookIDs = Set(rounds.map(\.clubBookId))
        return displayedBooks.filter {
            $0.state == "available" && !retainedBookIDs.contains($0.id)
        }
    }

    private var displayedBooks: [APIClubBook] {
        books.map { book in
            guard let finalizedAt = locallyFinalizedBookDates[book.id] else { return book }
            return book.asPastRead(at: finalizedAt)
        }
    }

    private var finalizedRounds: [APISharedReadingRound] {
        rounds.filter { $0.state == .finalized }
    }

    var body: some View {
        BookclubPage(
            flow: .page,
            backdrop: .literary,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(copy.sharedReadingTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                    Text(copy.sharedReadingSubtitle)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                if !hasLoaded, rounds.isEmpty {
                    SharedReadingLoadingState(label: copy.sharedReadingLoading, canManage: canManage)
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
                            BookclubSectionHeader(title: copy.sharedReadingHistory)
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
        .toolbar {
            if let localBook = linkedLibraryBookForCurrentRound {
                ToolbarItem(placement: .topBarTrailing) {
                    NavigationLink(value: AppRoute.book(localBook.id)) {
                        Image(systemName: "books.vertical")
                            .bookclubIcon(BookclubIcon.md)
                    }
                    .accessibilityLabel(copy.clubVaultOpenLibrary)
                    .accessibilityHint(copy.clubOpenBookHint)
                }
            }
        }
        .task { await load() }
        .refreshable { await load() }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != lastClubDataRefreshRevision else { return }
            lastClubDataRefreshRevision = revision

            // Club detail and the personal library have already reconciled through the
            // shared store signal. Rounds are a separate projection, so reload them
            // here while preserving the last valid rows if this follow-up fails.
            Task { @MainActor in await load() }
        }
        .onChange(of: showingSetup) { _, isPresented in
            guard !isPresented else { return }
            presentParticipantSelectionIfNeeded()
        }
        .onChange(of: rounds) { _, _ in
            presentParticipantSelectionIfNeeded()
        }
        .overlay {
            if let sharedReadingCompletion {
                SharedReadingCompletionCelebration(
                    completion: sharedReadingCompletion,
                    copy: copy,
                    onDismiss: {
                        withAnimation(reduceMotion ? nil : BookclubMotion.standard) {
                            self.sharedReadingCompletion = nil
                        }
                    }
                )
                .transition(.opacity)
            }
        }
        .animation(
            reduceMotion ? nil : BookclubMotion.standard,
            value: sharedReadingCompletion != nil
        )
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
        .sheet(item: $participantSelectionRound) { round in
            if canSelectPendingParticipant,
               let reading = round.readings.first(where: {
                $0.clubMembershipId == club?.viewerMembership?.id &&
                    $0.lifecycle == "pending" &&
                    $0.outcome == nil
            }) {
                let book = displayedBooks.first { $0.id == round.clubBookId }
                SharedReadingParticipantSelectionSheet(
                    book: book,
                    records: eligibleImportRecords(
                        for: round,
                        deadlinePassed: hasDeadlinePassed(round)
                    ),
                    preferredRecordID: preferredImportRecordID(for: round),
                    deadlinePassed: hasDeadlinePassed(round),
                    isSubmitting: isSubmitting,
                    errorMessage: errorMessage,
                    onSelect: { selection, recordID in
                        await select(reading, selection: selection, recordID: recordID)
                    },
                    onSelectionSucceeded: {
                        participantSelectionRound = nil
                    }
                )
            }
        }
    }

    private func roundCard(_ round: APISharedReadingRound) -> some View {
        let book = displayedBooks.first { $0.id == round.clubBookId }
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

                if canSelectPendingParticipant, round.state == .active, let viewerReading {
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
        .frame(maxWidth: .infinity, alignment: .center)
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

        if sharedReadingRoundCanStart(round) {
            Button(copy.sharedReadingStartNow) {
                Task { await perform(.start, on: round) }
            }
            .buttonStyle(.bordered)
            .disabled(isSubmitting)
        }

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

        SharedReadingParticipantSelectionOptions(
            records: imports,
            preferredRecordID: preferredImportRecordID(for: round),
            deadlinePassed: deadlinePassed,
            isSubmitting: isSubmitting,
            errorMessage: errorMessage,
            copy: copy,
            onSelect: { selection, recordID in
                await select(reading, selection: selection, recordID: recordID)
            }
        )
    }

    private func historyRow(_ round: APISharedReadingRound) -> some View {
        let title = displayedBooks.first { $0.id == round.clubBookId }?.book.title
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
            }
        }
    }

    private func eligibleImportRecords(
        for round: APISharedReadingRound,
        deadlinePassed: Bool
    ) -> [APIReadingRecord] {
        sharedReadingEligibleImportRecords(
            round: round,
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            club: club,
            store: store,
            deadlinePassed: deadlinePassed
        )
    }

    private func preferredImportRecordID(for round: APISharedReadingRound) -> String? {
        sharedReadingPreferredImportRecordID(
            clubBook: displayedBooks.first { $0.id == round.clubBookId },
            store: store
        )
    }

    private func hasDeadlinePassed(_ round: APISharedReadingRound) -> Bool {
        sharedReadingDeadlinePassed(round)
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

    private func beginLoadGeneration() -> UInt64 {
        loadGeneration &+= 1
        return loadGeneration
    }

    private func load() async {
        let generation = beginLoadGeneration()
        isLoading = true
        defer {
            if generation == loadGeneration {
                isLoading = false
                if !Task.isCancelled { hasLoaded = true }
            }
        }
        do {
            let fetchedRounds = try await service.contractService.listSharedReadingRounds(clubID: clubID)
            guard generation == loadGeneration, !Task.isCancelled else { return }
            let previousRounds = rounds
            rounds = fetchedRounds
            if hasObservedRoundResponse {
                presentCompletionIfNeeded(from: previousRounds, to: fetchedRounds)
            }
            hasObservedRoundResponse = true
            errorMessage = nil
        } catch is CancellationError {
            return
        } catch {
            guard generation == loadGeneration, !Task.isCancelled else { return }
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingLoadFailed)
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
            if startsAt == nil,
               sharedReadingRoundNeedsParticipantSelection(
                   round,
                   viewerMembershipID: club?.viewerMembership?.id
               ) {
                immediateRoundToSelectID = round.id
            }
            errorMessage = nil
            _ = await store.reload()
            return true
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.sharedReadingSelectFailed)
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
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    private enum RoundCommand: Equatable {
        case start
        case finalize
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
            }
            let previousState = round.state
            replaceRound(updated)
            if command == .finalize {
                let pastReadAt = updated.finalizedAt ?? updated.deadlineAt
                locallyFinalizedBookDates[updated.clubBookId] = pastReadAt
                if let snapshot = service.snapshot(for: clubID),
                   let currentBook = snapshot.books.first(where: { $0.id == updated.clubBookId }) {
                    let terminalBook = currentBook.asPastRead(at: pastReadAt)
                    _ = service.adoptReturnedClubBook(terminalBook, clubID: clubID)
                    for returnedReading in updated.readings {
                        guard let expectedReading = snapshot.readings.first(where: { $0.id == returnedReading.id }) else {
                            continue
                        }
                        _ = service.adoptReturnedClubReading(
                            returnedReading,
                            matching: expectedReading,
                            clubID: clubID
                        )
                    }
                }
                if sharedReadingDidFinalize(previousState: previousState, currentState: updated.state) {
                    presentCompletion(for: updated)
                }
            }
            errorMessage = nil
            _ = await store.reload()
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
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
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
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
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
        }
    }

    private func select(
        _ reading: APIClubReading,
        selection: ClubReadingSelection,
        recordID: String? = nil
    ) async -> Bool {
        guard !isSubmitting,
              club?.state == .open,
              club?.viewerMembership?.state == "active",
              let round = rounds.first(where: { round in
                  round.readings.contains { $0.id == reading.id }
              }),
              sharedReadingRoundNeedsParticipantSelection(
                  round,
                  viewerMembershipID: club?.viewerMembership?.id
              ),
              reading.sharedReadingRoundId == round.id,
              reading.clubBookId == round.clubBookId else {
            return false
        }
        // Invalidate any round GET that started before this selection. The accepted
        // mutation response becomes the next local source of truth.
        _ = beginLoadGeneration()
        isSubmitting = true
        defer { isSubmitting = false }
        let mutationKey = sharedReadingSelectionMutationKey(
            readingID: reading.id,
            selection: selection,
            recordID: recordID
        )
        let mutationID = pendingSelectionMutationIDs[mutationKey] ?? UUID().uuidString
        pendingSelectionMutationIDs[mutationKey] = mutationID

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
            guard updated.id == reading.id,
                  updated.clubMembershipId == reading.clubMembershipId,
                  updated.clubBookId == reading.clubBookId,
                  updated.sharedReadingRoundId == round.id else {
                throw ClubServiceError.unavailable
            }
            // A load may have started while the mutation was in flight. Fence it
            // before publishing the accepted response so it cannot restore pending.
            _ = beginLoadGeneration()
            rounds = rounds.map { $0.replacing(updated) }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            errorMessage = nil
            _ = await store.reload()
            // The list refresh updates Home/Clubs summaries, while this detail refresh
            // reconciles the ClubReading projection. A failed GET leaves the accepted
            // selection installed above.
            do {
                _ = try await service.refreshSnapshot(for: clubID, force: true)
            } catch {
                // The accepted mutation and cached Club projection remain valid.
            }
            _ = service.adoptReturnedClubReading(
                updated,
                matching: reading,
                clubID: clubID
            )
            pendingSelectionMutationIDs.removeValue(forKey: mutationKey)
            return true
        } catch {
            errorMessage = sharedReadingUpdateErrorMessage(
                error,
                copy: copy,
                fallback: copy.sharedReadingUpdateFailed
            )
            return false
        }
    }

    private func presentParticipantSelectionIfNeeded() {
        guard !showingSetup,
              participantSelectionRound == nil,
              canSelectPendingParticipant,
              let roundID = immediateRoundToSelectID,
              let round = rounds.first(where: { $0.id == roundID }) else {
            return
        }

        immediateRoundToSelectID = nil
        guard sharedReadingRoundNeedsParticipantSelection(
            round,
            viewerMembershipID: club?.viewerMembership?.id
        ) else { return }
        participantSelectionRound = round
    }

    private func replaceRound(_ updated: APISharedReadingRound) {
        if let index = rounds.firstIndex(where: { $0.id == updated.id }) {
            rounds[index] = updated
        } else {
            rounds.insert(updated, at: 0)
        }
    }

    private func presentCompletionIfNeeded(
        from previousRounds: [APISharedReadingRound],
        to updatedRounds: [APISharedReadingRound]
    ) {
        guard let updated = updatedRounds.first(where: { updated in
            sharedReadingDidFinalize(
                previousState: previousRounds.first(where: { $0.id == updated.id })?.state,
                currentState: updated.state
            )
        }) else {
            return
        }
        presentCompletion(for: updated)
    }

    private func presentCompletion(for round: APISharedReadingRound) {
        guard round.state == .finalized, !celebratedRoundIDs.contains(round.id) else {
            return
        }
        celebratedRoundIDs.insert(round.id)

        let title = displayedBooks.first { $0.id == round.clubBookId }?.book.title
            ?? copy.sharedReadingBookFallback
        let clubName: String
        if let club {
            clubName = club.isRestricted ? copy.clubRestrictedFallback : club.name
        } else {
            clubName = copy.clubRestrictedFallback
        }
        sharedReadingCompletion = SharedReadingCompletion(
            clubName: clubName,
            bookTitle: title,
            finishedDate: formattedDate(round.finalizedAt ?? round.deadlineAt)
        )
    }

    private static func isoString(_ date: Date) -> String {
        ISO8601DateFormatter().string(from: date)
    }
}

private struct SharedReadingCompletion: Equatable {
    let clubName: String
    let bookTitle: String
    let finishedDate: String
}

private struct SharedReadingCompletionCelebration: View {
    let completion: SharedReadingCompletion
    let copy: BookclubCopy
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            SharedReadingCompletionCard(
                completion: completion,
                copy: copy,
                onDismiss: onDismiss
            )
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

private struct SharedReadingCompletionCard: View {
    let completion: SharedReadingCompletion
    let copy: BookclubCopy
    let onDismiss: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Image(systemName: "checkmark.circle.fill")
                        .bookclubIcon(BookclubSpace.s5)
                        .foregroundStyle(BookclubColor.tertiary)
                        .accessibilityHidden(true)

                    Text(copy.sharedReadingCompletionTitle)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    completionFact(copy.clubNameLabel, completion.clubName)
                    completionFact(copy.sharedReadingBookSection, completion.bookTitle)
                    Text(copy.sharedReadingFinished(completion.finishedDate))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                Button(copy.sharedReadingCompletionDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .frame(maxWidth: .infinity)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    private func completionFact(_ label: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            Text(value)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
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
