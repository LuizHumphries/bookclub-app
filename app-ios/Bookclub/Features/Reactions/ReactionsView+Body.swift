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
        .modifier(sheets)
        .modifier(reportSheets)
        .modifier(deleteDialogs)
    }

    private var sheets: ReactionsSheets {
        ReactionsSheets(
            isShowingJump: $isShowingJump,
            isShowingClubPicker: $isShowingClubPicker,
            isShowingAudiencePicker: $isShowingAudiencePicker,
            isShowingReactionComposer: $isShowingReactionComposer,
            composerDetent: $reactionComposerDetent,
            copy: copy,
            totalPages: totalPages,
            exactPage: exactPage,
            clubOptions: clubOptions,
            audienceInitialSelection: audienceInitialSelection,
            isLoadingAudienceOptions: isLoadingAudienceOptions,
            isAudienceOptionsLoaded: isAudienceOptionsLoaded,
            audienceOptionsError: audienceOptionsError,
            isWorking: isWorking,
            composerPageCount: book?.pageCount,
            composerSaveError: pageReactionSaveError,
            onJump: { page in
                exactPage = page
                isShowingJump = false
            },
            onShowAll: {
                exactPage = nil
                isShowingJump = false
            },
            onSelectClub: { selectClub($0) },
            onApplyAudience: { applyAudience($0) },
            onRetryAudience: loadAudienceOptions,
            onPublish: { page, content, visibility, clubBookIDs in
                saveReaction(page: page, content: content, visibility: visibility, clubBookIDs: clubBookIDs)
            }
        )
    }

    private var reportSheets: ReactionsReportSheets {
        let noteTarget: SafetyReportTarget?
        if let annotation = reportAnnotation,
           let clubID = activeClubID,
           let clubBookID = activeClubBookID {
            noteTarget = .sharedNote(
                clubID: clubID,
                clubBookID: clubBookID,
                membershipID: annotation.membershipId,
                annotationID: annotation.annotationId
            )
        } else {
            noteTarget = nil
        }
        let pageReactionTarget: SafetyReportTarget?
        if let reaction = reportPageReaction,
           let clubID = activeClubID,
           let clubBookID = activeClubBookID,
           let membershipID = reaction.author?.membershipId {
            pageReactionTarget = .pageReaction(
                clubID: clubID,
                clubBookID: clubBookID,
                membershipID: membershipID,
                reactionID: reaction.reactionId
            )
        } else {
            pageReactionTarget = nil
        }
        return ReactionsReportSheets(
            isShowingNoteReport: $isShowingReport,
            isShowingPageReactionReport: $isShowingPageReactionReport,
            noteTarget: noteTarget,
            pageReactionTarget: pageReactionTarget,
            service: service.contractService
        )
    }

    private var deleteDialogs: ReactionsDeleteDialogs {
        ReactionsDeleteDialogs(
            isConfirmingDelete: $isConfirmingDelete,
            isConfirmingPageReactionDelete: $isConfirmingPageReactionDelete,
            copy: copy,
            onConfirmDelete: {
                guard let pendingDelete else { return }
                self.pendingDelete = nil
                Task { await delete(pendingDelete) }
            },
            onCancelDelete: { pendingDelete = nil },
            onConfirmPageReactionDelete: {
                guard let pendingPageReactionDelete else { return }
                self.pendingPageReactionDelete = nil
                confirmPageReactionDelete(pendingPageReactionDelete)
            },
            onCancelPageReactionDelete: { pendingPageReactionDelete = nil }
        )
    }
}
