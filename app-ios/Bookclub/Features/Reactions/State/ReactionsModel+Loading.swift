import Foundation
import SwiftUI

extension ReactionsModel {
    func load(loadInitialClubData: Bool = true) async {
        let initialClubID = activeClubID
        let initialClubBookID = activeClubBookID
        let initialClubLoadGeneration = clubLoadGeneration
        if route.userBookID != nil {
            ownerLoadGeneration += 1
        }
        let ownerRequestGeneration = ownerLoadGeneration
        isLoading = true
        defer {
            let ownerRequestIsCurrent = route.userBookID == nil || ownerRequestGeneration == ownerLoadGeneration
            let clubRequestIsCurrent = initialClubID == nil
                || (initialClubID == activeClubID
                    && initialClubBookID == activeClubBookID
                    && initialClubLoadGeneration == clubLoadGeneration)
            if ownerRequestIsCurrent && clubRequestIsCurrent {
                isLoading = false
            }
        }
        loadError = nil
        ownerActionsLoadFailed = false
        pageReactionsLoadFailed = false
        ownerPageReactionsLoaded = false
        var personalLoadError: String?

        await store.loadIfNeeded()
        if let userBookID = route.userBookID {
            do {
                try await store.loadBookDetails(id: userBookID)
            } catch is CancellationError {
                return
            } catch {
                // A stale or unavailable personal projection must not prevent the
                // Club scope from loading on a route that carries both contexts.
                if ownerRequestGeneration == ownerLoadGeneration, loadInitialClubData {
                    ownerActionsLoadFailed = true
                }
                if ownerRequestGeneration == ownerLoadGeneration {
                    personalLoadError = localizedAPIErrorMessage(
                        for: error,
                        copy: copy,
                        fallback: copy.reactionsLoadFailed
                    )
                }
            }
            do {
                let loadedPageReactions = try await store.listPageReactions(for: userBookID)
                guard ownerRequestGeneration == ownerLoadGeneration,
                      !Task.isCancelled,
                      route.userBookID == userBookID else { return }
                pageReactions = loadedPageReactions
                ownerPageReactionsLoaded = true
            } catch is CancellationError {
                return
            } catch {
                if ownerRequestGeneration == ownerLoadGeneration {
                    pageReactionsLoadFailed = true
                    if personalLoadError == nil {
                        personalLoadError = localizedAPIErrorMessage(
                            for: error,
                            copy: copy,
                            fallback: copy.reactionsLoadFailed
                        )
                    }
                }
            }
        }
        if let personalBook = entry?.book {
            clubOptions = await store.annotationAudienceOptions(for: personalBook)
        }
        if loadInitialClubData, route.hasClubScope || selectedClub != nil {
            await loadClub()
        }
        if scope == .yours, loadError == nil, route.userBookID == nil || ownerRequestGeneration == ownerLoadGeneration {
            loadError = personalLoadError
        }
    }

    func loadClub(option: ClubBookAudienceOption? = nil) async {
        let clubID = option?.clubID ?? activeClubID
        let clubBookID = option?.clubBookID ?? activeClubBookID
        guard let clubID, let clubBookID else { return }
        clubLoadGeneration += 1
        let requestGeneration = clubLoadGeneration
        isLoading = true
        do {
            let snapshot = try await service.fetchSnapshot(for: clubID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            // Publish the fetched snapshot before the annotation request. This makes a
            // deleted or edition-mismatched ClubBook visible to the context gate even
            // when its annotations endpoint fails with 404.
            clubSnapshot = snapshot
            guard let clubBook = snapshot.books.first(where: { $0.id == clubBookID }),
                  reactionClubBookMatchesPersonalEdition(clubBook, personalBook: entry?.book) else {
                clubAnnotations = []
                loadError = copy.reactionsLoadFailed
                isLoading = false
                return
            }
            let annotations = try await service.listClubBookAnnotations(clubID: clubID, clubBookID: clubBookID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            clubAnnotations = annotations
            let pageReactions = try await service.listClubBookReactions(clubID: clubID, clubBookID: clubBookID)
            guard requestGeneration == clubLoadGeneration,
                  !Task.isCancelled,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            clubPageReactions = pageReactions
            loadError = nil
            isLoading = false
        } catch is CancellationError {
            if requestGeneration == clubLoadGeneration { isLoading = false }
            return
        } catch {
            guard requestGeneration == clubLoadGeneration,
                  clubID == activeClubID,
                  clubBookID == activeClubBookID else { return }
            isLoading = false
            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsLoadFailed)
        }
    }
}
