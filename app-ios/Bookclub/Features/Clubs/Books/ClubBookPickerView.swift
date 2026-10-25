import Foundation
import Observation
import SwiftUI
import UIKit

/// Sheet for adding a book (or an already-finished past read) to a club.
/// State, init and derived props live here, search
/// in `+Search`, add/submit mutations in `+Add`.
/// Android counterpart: `ClubBookPickerSheet`.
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

    @Environment(AppSettings.self) var settings
    @Environment(\.dismiss) var dismiss
    @State var term = ""
    @State var results: [BookSearchItem] = []
    @State var isSearching = false
    @State var hasSearched = false
    @State var addingID: String?
    @State var errorMessage: String?
    @State var searchTask: Task<Void, Never>?
    @State var searchGate = ClubBookSearchRequestGate()
    @State var addingPastRead = false
    @State var addingMutationID: String?
    @State var addingMutationKey: String?
    @State var pastReadSetupItem: BookSearchItem?
    @State var knownBookIDs: Set<String>
    @State var knownExternalBookIDs: Set<String> = []
    @State var detailItem: BookSearchItem?
    @State var detailModel: SearchViewModel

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

    var copy: BookclubCopy {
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
                    ClubBookLimitExplanation(copy: copy, maxAvailableClubBooks: clubBookPolicy?.maxAvailableClubBooks)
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

                    ClubBookPickerSearchSection(
                        copy: copy,
                        isPastRead: addingPastRead,
                        term: $term,
                        results: results,
                        isSearching: isSearching,
                        hasSearched: hasSearched,
                        knownBookIDs: knownBookIDs,
                        knownExternalBookIDs: knownExternalBookIDs,
                        addingID: addingID,
                        onSearch: search,
                        onAdd: { item in Task { await add(item) } },
                        onDetails: { detailItem = $0 }
                    )
                } else if errorMessage == nil {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }
            }
            .navigationTitle(addingPastRead ? copy.clubAddPastReadTitle : copy.clubAddBookTitle)
            .navigationBarTitleDisplayMode(.inline)
            .modifier(ClubBookPickerDetailDestination(detailItem: $detailItem, model: detailModel))
            .toolbar {
                ClubBookPickerToolbar(copy: copy, onCancel: { dismiss() })
            }
        }
        .bookclubSheet([.medium, .large])
        .modifier(ClubBookPickerSheets(
            clubID: clubID,
            service: service,
            copy: copy,
            pastReadSetupItem: $pastReadSetupItem,
            errorMessage: $errorMessage,
            onSubmitPastRead: { item, memberCompletion, notReadMembershipIDs, readOn in
                await submitPastRead(
                    item,
                    memberCompletion: memberCompletion,
                    notReadMembershipIDs: notReadMembershipIDs,
                    readOn: readOn
                )
            }
        ))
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
}
