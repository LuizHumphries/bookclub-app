import Foundation
import SwiftUI

/// Round setup and lifecycle live on their own route so the Club detail remains a
/// scannable overview. Random suggestions are local previews; only confirmation writes.
struct SharedReadingView: View {
    let clubID: String
    let club: APIClub?
    let books: [APIClubBook]
    let store: LibraryStore
    let service: ClubService

    @State private var model: SharedReadingModel

    @Environment(AppSettings.self) private var settings
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(
        clubID: String,
        club: APIClub?,
        books: [APIClubBook],
        store: LibraryStore,
        service: ClubService
    ) {
        self.clubID = clubID
        self.club = club
        self.books = books
        self.store = store
        self.service = service
        _model = State(initialValue: SharedReadingModel(clubID: clubID, store: store, service: service))
    }

    var body: some View {
        let copy = BookclubCopy(language: settings.language)
        let _ = model.bind(club: club, books: books, copy: copy, locale: settings.language.locale)
        BookclubPage(
            flow: .page,
            backdrop: .literary,
            topPadding: BookclubSpace.zero,
            bottomPadding: BookclubSpace.s1
        ) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                SharedReadingHeader(title: copy.sharedReadingTitle, subtitle: copy.sharedReadingSubtitle)

                if !model.hasLoaded, model.rounds.isEmpty {
                    SharedReadingLoadingState(label: copy.sharedReadingLoading, canManage: model.canManage)
                } else {
                    if let errorMessage = model.errorMessage {
                        BookclubNotice(text: errorMessage, tone: .error)
                    }

                    if let currentRound = model.currentRound {
                        SharedReadingCurrentRound(model: model, round: currentRound, copy: copy)
                    } else if model.errorMessage == nil {
                        SharedReadingNoRoundCard(label: copy.sharedReadingNoRound)
                    }

                    if model.canManage, model.currentRound == nil {
                        if model.eligibleBooks.isEmpty {
                            BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
                        } else {
                            SharedReadingChooseAction(
                                label: copy.sharedReadingChoose,
                                isSubmitting: model.isSubmitting,
                                onChoose: { model.showingSetup = true }
                            )
                        }
                    }

                    if !model.finalizedRounds.isEmpty {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                            BookclubSectionHeader(title: copy.sharedReadingHistory)
                            ForEach(model.finalizedRounds) { round in
                                SharedReadingHistoryRow(
                                    title: model.displayedBooks.first { $0.id == round.clubBookId }?.book.title
                                        ?? copy.sharedReadingBookFallback,
                                    finishedText: copy.sharedReadingFinished(
                                        model.formattedDate(round.finalizedAt ?? round.deadlineAt)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        .navigationTitle("")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar {
            SharedReadingToolbar(libraryBookID: model.linkedLibraryBookForCurrentRound?.id, copy: copy)
        }
        .task { await model.load() }
        .refreshable { await model.load() }
        .onChange(of: store.clubDataRevision) { _, _ in
            let revision = store.clubDataRefreshRevision(for: clubID)
            guard revision != model.lastClubDataRefreshRevision else { return }
            model.lastClubDataRefreshRevision = revision

            // Club detail and the personal library have already reconciled through the
            // shared store signal. Rounds are a separate projection, so reload them
            // here while preserving the last valid rows if this follow-up fails.
            Task { @MainActor in await model.load() }
        }
        .onChange(of: model.showingSetup) { _, isPresented in
            guard !isPresented else { return }
            model.presentParticipantSelectionIfNeeded()
        }
        .onChange(of: model.rounds) { _, _ in
            model.presentParticipantSelectionIfNeeded()
        }
        .modifier(
            SharedReadingCompletionOverlay(
                completion: $model.sharedReadingCompletion,
                copy: copy,
                reduceMotion: reduceMotion
            )
        )
        .modifier(SharedReadingSheets(model: model))
    }
}
