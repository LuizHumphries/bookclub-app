import SwiftUI

/// Jump, Club picker, audience picker and composer sheets of the Reactions page.
/// All decisions and mutations stay in the model.
struct ReactionsSheets: ViewModifier {
    @Bindable var model: ReactionsModel
    let copy: BookclubCopy

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $model.isShowingJump) {
                ReactionsJumpSheet(
                    copy: copy,
                    totalPages: model.totalPages,
                    initialPage: model.exactPage,
                    onJump: { page in
                        model.exactPage = page
                        model.isShowingJump = false
                    },
                    onShowAll: {
                        model.exactPage = nil
                        model.isShowingJump = false
                    }
                )
                .bookclubSheet([.medium])
            }
            .sheet(isPresented: $model.isShowingClubPicker) {
                ReactionsClubPickerSheet(copy: copy, options: model.clubOptions, onSelect: model.selectClub)
                    .bookclubSheet([.medium, .large])
            }
            .sheet(isPresented: $model.isShowingAudiencePicker) {
                ReactionAudienceSheet(
                    copy: copy,
                    initialSelection: model.audienceInitialSelection,
                    options: model.clubOptions,
                    isLoading: model.isLoadingAudienceOptions,
                    isApplying: model.isWorking,
                    onApply: model.applyAudience
                )
                .bookclubSheet([.medium, .large])
            }
            .sheet(isPresented: $model.isShowingReactionComposer) {
                if let pageCount = model.book?.pageCount {
                    PageReactionComposerSheet(
                        copy: copy,
                        audienceOptions: model.clubOptions,
                        audienceOptionsLoading: model.isLoadingAudienceOptions,
                        audienceOptionsLoaded: model.isAudienceOptionsLoaded,
                        audienceOptionsError: model.audienceOptionsError,
                        onRetryAudience: model.loadAudienceOptions,
                        isSaving: model.isWorking,
                        errorMessage: model.pageReactionSaveError,
                        pageCount: pageCount,
                        onPublish: { page, content, visibility, clubBookIDs in
                            model.saveReaction(page: page, content: content, visibility: visibility, clubBookIDs: clubBookIDs)
                        }
                    )
                    .bookclubSheet([.medium, .large], selection: $model.reactionComposerDetent)
                }
            }
    }
}
