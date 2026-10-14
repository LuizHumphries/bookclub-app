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
