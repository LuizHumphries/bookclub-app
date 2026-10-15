import Foundation
import SwiftUI

extension ClubBookPickerView {
    func search() {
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

    func cancelSearch() {
        searchGate.cancel()
        searchTask?.cancel()
        searchTask = nil
        isSearching = false
    }
}
