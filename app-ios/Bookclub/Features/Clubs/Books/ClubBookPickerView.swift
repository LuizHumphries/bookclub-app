import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// Sheet for adding a book (or an already-finished past read) to a club.
/// State, init and derived props live here; composition is in `+Body`, search
/// in `+Search`, add/submit mutations in `+Add`.
/// Android counterpart: `ClubBookPickerScreen`.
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
}
