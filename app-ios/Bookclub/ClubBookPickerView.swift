import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubBookPickerView: View {
    let clubID: String
    let service: ClubService
    let searchService: BookSearchService
    let existingBookIDs: Set<String>
    let clubBookPolicy: ClubBookPolicy?
    let canAddClubBook: Bool
    let canAddPastRead: Bool
    let onCapacityReached: () async -> Void
    let onAdded: (APIClubBook) -> Void
    let previewResults: [BookSearchItem]
    let previewTerm: String
    let previewPastRead: Bool?

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @State private var term = ""
    @State private var results: [BookSearchItem] = []
    @State private var isSearching = false
    @State private var hasSearched = false
    @State private var addingID: String?
    @State private var errorMessage: String?
    @State private var searchTask: Task<Void, Never>?
    @State private var searchGate = ClubBookSearchRequestGate()
    @State private var addingPastRead = false
    @State private var addingMutationID: String?
    @State private var addingMutationKey: String?
    @State private var pastReadSetupItem: BookSearchItem?
    @State private var knownBookIDs: Set<String>
    @State private var knownExternalBookIDs: Set<String> = []
    @State private var detailItem: BookSearchItem?
    @State private var detailModel: SearchViewModel

    init(
        clubID: String,
        service: ClubService,
        searchService: BookSearchService,
        existingBookIDs: Set<String>,
        clubBookPolicy: ClubBookPolicy?,
        canAddClubBook: Bool,
        canAddPastRead: Bool,
        onCapacityReached: @escaping () async -> Void,
        onAdded: @escaping (APIClubBook) -> Void,
        previewResults: [BookSearchItem] = [],
        previewTerm: String = "",
        previewPastRead: Bool? = nil
    ) {
        self.clubID = clubID
        self.service = service
        self.searchService = searchService
        self.existingBookIDs = existingBookIDs
        self.clubBookPolicy = clubBookPolicy
        self.canAddClubBook = canAddClubBook
        self.canAddPastRead = canAddPastRead
        self.onCapacityReached = onCapacityReached
        self.onAdded = onAdded
        self.previewResults = previewResults
        self.previewTerm = previewTerm
        self.previewPastRead = previewPastRead
        _term = State(initialValue: previewTerm)
        _knownBookIDs = State(initialValue: existingBookIDs)
        _detailModel = State(initialValue: SearchViewModel(service: searchService))
    }

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                Text(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                if let errorMessage,
                   clubBookPolicy?.isAtCapacity != true {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canAddPastRead {
                    ClubBookCollectionTabs(
                        selected: addingPastRead ? .pastRead : .toRead,
                        copy: copy,
                        onSelect: { addingPastRead = $0 == .pastRead }
                    )
                    .disabled(addingID != nil)
                }

                // Capacity applies only to future books. The plus entry point opens here;
                // readers can switch to Lidos to import an already-finished book.
                if clubBookPolicy?.isAtCapacity == true, !addingPastRead {
                    ClubBookLimitExplanation(copy: copy)
                }

                if !addingPastRead && clubBookPolicy?.isAtCapacity == true {
                    BookclubNotice(
                        text: errorMessage ?? copy.clubBookFull,
                        isError: true
                    )
                } else if addingPastRead || canAddClubBook {
                    if clubBookPolicy?.isAtCapacity == true, let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    BookclubSearchField(
                        placeholder: addingPastRead ? copy.clubAddPastReadTitle : copy.clubBookSearchPlaceholder,
                        text: $term,
                        clearLabel: copy.searchClear,
                        onSubmit: search
                    )

                    if isSearching && results.isEmpty {
                        ClubBookSearchLoading(label: copy.clubLoading)
                    } else if !results.isEmpty {
                        VStack(spacing: BookclubSpace.gutter) {
                            ForEach(results) { item in
                                ClubBookSearchRow(
                                    item: item,
                                    copy: copy,
                                    isAlreadyAdded: knownBookIDs.contains(item.bookID ?? "") ||
                                        (item.externalId.map(knownExternalBookIDs.contains) ?? false),
                                    isAdding: addingID == item.id,
                                    isAddInFlight: addingID != nil,
                                    addActionLabel: addingPastRead ? copy.clubAddToClubAction : copy.clubAddBookAction,
                                    onAdd: { Task { await add(item) } },
                                    onDetails: { detailItem = item }
                                )
                            }
                        }
                    } else if hasSearched {
                        Text(copy.clubBookSearchNoResults)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                    } else {
                        // intentionally no CTA: the search field above is the resolving action.
                        BookclubEmptyState(
                            title: copy.clubBooksTitle,
                            message: copy.clubBookSearchEmpty,
                            glyph: "book.closed",
                            accent: .amber
                        ) { EmptyView() }
                    }
                } else if errorMessage == nil {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }
            }
            .navigationTitle(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
            .navigationBarTitleDisplayMode(.inline)
            .navigationDestination(isPresented: Binding(
                get: { detailItem != nil },
                set: { if !$0 { detailItem = nil } }
            )) {
                if let detailItem {
                    BookSearchDetailView(item: detailItem, model: detailModel, showsAddAction: false)
                }
            }
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
        .sheet(item: $pastReadSetupItem) { item in
            PastReadSetupSheet(
                clubID: clubID,
                item: item,
                service: service,
                copy: copy,
                submissionErrorMessage: $errorMessage,
                onSubmit: { memberCompletion, notReadMembershipIDs, readOn in
                    await submitPastRead(
                        item,
                        memberCompletion: memberCompletion,
                        notReadMembershipIDs: notReadMembershipIDs,
                        readOn: readOn
                    )
                }
            )
        }
        .onAppear {
            if let previewPastRead {
                addingPastRead = previewPastRead
            }
            if !previewResults.isEmpty {
                results = previewResults
                hasSearched = true
            }
        }
        .onDisappear { cancelSearch() }
    }

    private func search() {
        let query = term.trimmingCharacters(in: .whitespacesAndNewlines)
        guard query.count >= 2 else { return }

        switch searchGate.begin(query: query) {
        case .inFlight:
            return
        case .cached(let cachedResults):
            searchTask?.cancel()
            searchTask = nil
            results = cachedResults
            isSearching = false
            hasSearched = true
            errorMessage = nil
            return
        case .start(let generation):
            searchTask?.cancel()
            isSearching = true
            hasSearched = true
            errorMessage = nil

            let searchService = searchService
            searchTask = Task {
                do {
                    let items = try await searchService.search(query: query, page: 1).items
                    guard !Task.isCancelled,
                          searchGate.complete(
                              query: query,
                              generation: generation,
                              results: items
                          ) else { return }
                    results = items
                    isSearching = false
                    errorMessage = nil
                    searchTask = nil
                } catch is CancellationError {
                    return
                } catch {
                    guard searchGate.fail(query: query, generation: generation) else { return }
                    results = []
                    isSearching = false
                    errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubBookSearchFailed)
                    searchTask = nil
                }
            }
        }
    }

    private func cancelSearch() {
        searchGate.cancel()
        searchTask?.cancel()
        searchTask = nil
        isSearching = false
    }

    private func add(_ item: BookSearchItem) async {
        guard addingID == nil else { return }
        // Capture mode at tap time so completion semantics stay stable while in flight.
        let requestedPastRead = addingPastRead
        let canAdd = requestedPastRead ? canAddPastRead : canAddClubBook
        guard canAdd, let externalId = item.externalId, item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return
        }

        if requestedPastRead {
            errorMessage = nil
            pastReadSetupItem = item
            return
        }

        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }
        let mutationKey = "\(requestedPastRead ? "past" : "available"):\(externalId)"
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID

        do {
            let clubBook: APIClubBook
            if requestedPastRead {
                clubBook = try await service.createPastReadClubBook(
                    clubID: clubID,
                    externalID: externalId,
                    mutationID: mutationID
                )
            } else {
                clubBook = try await service.createClubBook(
                    clubID: clubID,
                    externalID: externalId
                )
            }
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            if !requestedPastRead {
                dismiss()
            }
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
        }
    }

    private func submitPastRead(
        _ item: BookSearchItem,
        memberCompletion: String,
        notReadMembershipIDs: [String],
        readOn: PartialDate?
    ) async -> Bool {
        guard addingID == nil,
              canAddPastRead,
              let externalID = item.externalId,
              item.isAddable else {
            errorMessage = copy.clubBookNotAddable
            return false
        }

        let mutationKey = [
            "past", externalID, memberCompletion,
            notReadMembershipIDs.joined(separator: ","), readOn.map { "\($0.wireValue)/\($0.precision.rawValue)" } ?? ""
        ].joined(separator: ":")
        let mutationID = addingMutationKey == mutationKey
            ? (addingMutationID ?? UUID().uuidString)
            : UUID().uuidString
        addingMutationKey = mutationKey
        addingMutationID = mutationID
        addingID = item.id
        errorMessage = nil
        defer { addingID = nil }

        do {
            let clubBook = try await service.createPastReadClubBook(
                clubID: clubID,
                externalID: externalID,
                memberCompletion: memberCompletion,
                notReadMembershipIds: notReadMembershipIDs,
                readOn: readOn,
                mutationID: mutationID
            )
            knownBookIDs.insert(clubBook.book.id)
            if let externalID = clubBook.book.externalId, !externalID.isEmpty {
                knownExternalBookIDs.insert(externalID)
            }
            onAdded(clubBook)
            addingMutationKey = nil
            addingMutationID = nil
            return true
        } catch {
            if !isRetryableShelfMutationError(error) {
                addingMutationID = nil
                addingMutationKey = nil
            }
            errorMessage = clubBookAddErrorMessage(for: error, copy: copy)
            if isClubBookCapacityError(error) {
                await onCapacityReached()
            }
            return false
        }
    }
}

struct ClubBookSearchRequestGate {
    enum Decision {
        case start(generation: UInt64)
        case cached([BookSearchItem])
        case inFlight
    }

    private var generation: UInt64 = 0
    private var inFlightQuery: String?
    /// Community ratings change whenever any reader rates, so a cached answer is only
    /// reusable briefly; after that the term is searched again.
    private var cache: [String: (results: [BookSearchItem], storedAt: Date)] = [:]
    private let now: @Sendable () -> Date
    private let lifetime: TimeInterval

    init(
        now: @escaping @Sendable () -> Date = { Date() },
        lifetime: TimeInterval = SearchViewModel.cachedPageLifetime
    ) {
        self.now = now
        self.lifetime = lifetime
    }

    mutating func begin(query: String) -> Decision {
        if inFlightQuery == query { return .inFlight }

        generation &+= 1
        if let cached = cache[query] {
            if now().timeIntervalSince(cached.storedAt) < lifetime {
                inFlightQuery = nil
                return .cached(cached.results)
            }
            cache[query] = nil
        }

        inFlightQuery = query
        return .start(generation: generation)
    }

    mutating func complete(
        query: String,
        generation: UInt64,
        results: [BookSearchItem]
    ) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        cache[query] = (results, now())
        inFlightQuery = nil
        return true
    }

    mutating func fail(query: String, generation: UInt64) -> Bool {
        guard self.generation == generation, inFlightQuery == query else { return false }
        inFlightQuery = nil
        return true
    }

    mutating func cancel() {
        generation &+= 1
        inFlightQuery = nil
    }
}

func clubBookAddErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubBookAddFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubBookAddFailed
    )
}

func clubCreateErrorMessage(for error: Error, copy: BookclubCopy) -> String {
    guard let clientError = error as? APIClientError else {
        return copy.clubCreateFailed
    }
    return copy.apiErrorMessage(
        code: clientError.errorCode?.rawValue,
        fallback: copy.clubCreateFailed
    )
}

func isClubBookCapacityError(_ error: Error) -> Bool {
    guard let clientError = error as? APIClientError else { return false }
    return clientError.errorCode?.rawValue == "CLUB_BOOK_LIMIT_REACHED"
}

struct ClubBookSearchRow: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAlreadyAdded: Bool
    let isAdding: Bool
    let isAddInFlight: Bool
    let addActionLabel: String?
    let onAdd: () -> Void
    let onDetails: () -> Void

    @ViewBuilder private var statusControl: some View {
        if isAlreadyAdded {
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                Text(copy.clubBookAlreadyAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView()
                .tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(action: onAdd) {
                Text(addActionLabel ?? copy.clubAddBookAction)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .allowsTightening(true)
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
            .disabled(isAddInFlight)
        } else {
            Text(copy.clubBookNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }

    private var detailsButton: some View {
        Button(action: onDetails) {
            HStack(spacing: BookclubSpace.micro) {
                Text(copy.clubBookDetailsAction)
                    .bookclubText(.labelBold)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.book-picker.details.\(item.id)")
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .md)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(item.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(item.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(2)

                    if let community = item.communityRating {
                        BookclubCommunityRating(rating: community, language: copy.language, style: .inline)
                    }

                    // Quiet Details link on the left, status or Add on the right where the eye and thumb
                    // land; at large type sizes Add wraps under Details, still trailing.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: BookclubSpace.gutter) {
                            detailsButton
                            Spacer(minLength: 0)
                            statusControl
                        }
                        VStack(alignment: .trailing, spacing: BookclubSpace.s1) {
                            detailsButton
                            statusControl
                        }
                        .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}

struct ClubBookSearchLoading: View {
    let label: String
    var body: some View { BookclubSearchLoadingRows(label: label, showsDetails: false) }
}
