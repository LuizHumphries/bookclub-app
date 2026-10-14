import Foundation
import SwiftUI

extension ReactionsView {
    var body: some View {
        BookclubPage(flow: .form, backdrop: .reactions, topPadding: BookclubSpace.stackSm) {
            heroStage
            utilityControls
            reactionAddControl

            if let loadError {
                BookclubNotice(text: loadError, isError: true)
            }
            if scope == .club, ownerActionsLoadFailed {
                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    BookclubNotice(text: copy.reactionsLoadFailed, tone: .error)
                    Button(copy.retryAction) {
                        Task { await load() }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                }
            }

            content
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await load(loadInitialClubData: loadInitialClubData) }
        .refreshable { await load() }
        .onChange(of: hasClubScope, initial: true) { _, isAvailable in
            guard !isAvailable, scope == .club, hasPersonalScope else { return }
            scope = .yours
            exactPage = nil
            expandedGroups.removeAll()
        }
        .sheet(isPresented: $isShowingJump) {
            ReactionsJumpPageSheet(
                copy: copy,
                totalPages: totalPages,
                initialPage: exactPage,
                onJump: { page in
                    exactPage = page
                    isShowingJump = false
                },
                onShowAll: {
                    exactPage = nil
                    isShowingJump = false
                }
            )
            .bookclubSheet([.medium])
        }
        .sheet(isPresented: $isShowingClubPicker) {
            ReactionsClubPicker(copy: copy, options: clubOptions) { option in
                selectedClub = option
                clubSnapshot = nil
                clubAnnotations = []
                clubPageReactions = []
                isShowingClubPicker = false
                scope = .club
                expandedGroups.removeAll()
                Task { await loadClub(option: option) }
            }
            .bookclubSheet([.medium, .large])
        }
        .sheet(isPresented: $isShowingAudiencePicker) {
            ReactionsAudiencePicker(
                copy: copy,
                initialSelection: audienceInitialSelection,
                options: clubOptions,
                isLoading: isLoadingAudienceOptions,
                isApplying: isWorking
            ) { selection in
                if let reaction = audiencePageReaction, let userBookID = route.userBookID {
                    let visibility: PageReactionVisibility
                    switch selection.visibility {
                    case .allClubs: visibility = .allClubs
                    case .private: visibility = .private
                    case .club: visibility = .club
                    case .unknown: return
                    }
                    isWorking = true
                    Task { @MainActor in
                        do {
                            let updated = try await store.updatePageReaction(
                                reaction,
                                visibility: visibility,
                                clubBookIDs: selection.clubBookIDs,
                                for: userBookID
                            )
                            ownerLoadGeneration += 1
                            pageReactions = pageReactions.map {
                                $0.reactionId == reaction.reactionId ? updated : $0
                            }
                            invalidateClubPageReactionFeed(after: updated)
                            isWorking = false
                            isShowingAudiencePicker = false
                            audiencePageReaction = nil
                            toasts.show(copy.reactionsPrivacySaved)
                        } catch {
                            isWorking = false
                            loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                            toasts.show(copy.reactionsPrivacySaveFailed)
                        }
                    }
                    return
                }
                guard let annotationID = audienceAnnotationID, let userBookID = route.userBookID else { return }
                isWorking = true
                Task { @MainActor in
                    do {
                        try await store.updateNoteAudience(selection, annotationID: annotationID, for: userBookID)
                        isWorking = false
                        isShowingAudiencePicker = false
                        audienceAnnotationID = nil
                        toasts.show(copy.reactionsPrivacySaved)
                    } catch {
                        isWorking = false
                        loadError = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.reactionsPrivacySaveFailed)
                        toasts.show(copy.reactionsPrivacySaveFailed)
                    }
                }
            }
            .bookclubSheet([.medium, .large])
        }
        .sheet(isPresented: $isShowingReactionComposer) {
            if let sourceBook = book {
                PageReactionComposerSheet(
                    copy: copy,
                    audienceOptions: clubOptions,
                    audienceOptionsLoading: isLoadingAudienceOptions,
                    audienceOptionsLoaded: isAudienceOptionsLoaded,
                    audienceOptionsError: audienceOptionsError,
                    onRetryAudience: loadAudienceOptions,
                    isSaving: isWorking,
                    errorMessage: pageReactionSaveError,
                    pageCount: sourceBook.pageCount
                ) { page, content, visibility, clubBookIDs in
                    let celebrateFirstReaction = shouldCelebrateFirstOwnerReaction
                    pageReactionSaveError = nil
                    isWorking = true
                    Task { @MainActor in
                        do {
                            let reaction: APIPageReaction
                            if let userBookID = route.userBookID {
                                reaction = try await store.addPageReaction(
                                    content: content,
                                    page: page,
                                    visibility: visibility,
                                    clubBookIDs: clubBookIDs,
                                    for: userBookID
                                )
                                // An in-flight owner feed must not overwrite the
                                // accepted mutation when it resumes after this point.
                                ownerLoadGeneration += 1
                                pageReactions.append(reaction)
                                invalidateClubPageReactionFeed(after: reaction)
                            } else if let clubID = activeClubID, let clubBookID = activeClubBookID {
                                reaction = try await store.addClubPageReaction(
                                    content: content,
                                    page: page,
                                    visibility: visibility,
                                    clubBookIDs: clubBookIDs,
                                    clubID: clubID,
                                    clubBookID: clubBookID
                                )
                                // A Club create can be private or personalized. The Club
                                // response is not a visibility projection for this viewer,
                                // so refresh the authoritative shared feed instead of
                                // appending the mutation response into it.
                                _ = reaction
                                // The server ensures the owner UserBook for a Club-only
                                // create. Refresh the shared library projection so the
                                // private result is discoverable from Yours later; a
                                // refresh failure must not turn an accepted create into
                                // a failed publish.
                                _ = await store.reload()
                                await loadClub()
                            } else {
                                throw BookNoteDeletionError.unavailable
                            }
                            isWorking = false
                            isShowingReactionComposer = false
                            if route.userBookID != nil { scope = .yours }
                            privacyFilter = .all
                            exactPage = nil
                            expandedGroups.removeAll()
                            if celebrateFirstReaction && !firstReactionCelebrated {
                                firstReactionCelebrated = true
                                firstReactionSparkleTrigger += 1
                                toasts.show(copy.reactionsFirstSaved)
                            } else {
                                toasts.show(copy.reactionsSaved)
                            }
                        } catch {
                            isWorking = false
                            pageReactionSaveError = localizedAPIErrorMessage(
                                for: error,
                                copy: copy,
                                fallback: copy.reactionsSaveFailed
                            )
                            toasts.show(copy.reactionsSaveFailed, isError: true)
                        }
                    }
                }
                .bookclubSheet([.medium, .large], selection: $reactionComposerDetent)
            }
        }
        .sheet(isPresented: $isShowingReport) {
            if let annotation = reportAnnotation,
               let clubID = activeClubID,
               let clubBookID = activeClubBookID {
                SafetyReportSheet(
                    target: .sharedNote(
                        clubID: clubID,
                        clubBookID: clubBookID,
                        membershipID: annotation.membershipId,
                        annotationID: annotation.annotationId
                    ),
                    service: service.contractService
                )
            }
        }
        .sheet(isPresented: $isShowingPageReactionReport) {
            if let reaction = reportPageReaction,
               let clubID = activeClubID,
               let clubBookID = activeClubBookID,
               let membershipID = reaction.author?.membershipId {
                SafetyReportSheet(
                    target: .pageReaction(
                        clubID: clubID,
                        clubBookID: clubBookID,
                        membershipID: membershipID,
                        reactionID: reaction.reactionId
                    ),
                    service: service.contractService
                )
            }
        }
        .confirmationDialog(
            copy.reactionsDeleteTitle,
            isPresented: $isConfirmingDelete,
            titleVisibility: .visible
        ) {
            Button(copy.reactionsDeleteAction, role: .destructive) {
                guard let pendingDelete else { return }
                self.pendingDelete = nil
                Task { await delete(pendingDelete) }
            }
            Button(copy.bookCancel, role: .cancel) { pendingDelete = nil }
        } message: {
            Text(copy.reactionsDeleteBody)
        }
        .confirmationDialog(
            copy.reactionsDeleteTitle,
            isPresented: $isConfirmingPageReactionDelete,
            titleVisibility: .visible
        ) {
            Button(copy.reactionsDeleteAction, role: .destructive) {
                guard let pendingPageReactionDelete else { return }
                self.pendingPageReactionDelete = nil
                confirmPageReactionDelete(pendingPageReactionDelete)
            }
            Button(copy.bookCancel, role: .cancel) { pendingPageReactionDelete = nil }
        } message: {
            Text(copy.reactionsPageReactionDeleteBody)
        }
    }
}
