import SwiftUI

/// Jump, Club picker, audience picker and composer sheets of the Reactions page.
/// All decisions and mutations stay in the host through closures.
struct ReactionsSheets: ViewModifier {
    @Binding var isShowingJump: Bool
    @Binding var isShowingClubPicker: Bool
    @Binding var isShowingAudiencePicker: Bool
    @Binding var isShowingReactionComposer: Bool
    @Binding var composerDetent: PresentationDetent
    let copy: BookclubCopy
    let totalPages: Int
    let exactPage: Int?
    let clubOptions: [ClubBookAudienceOption]
    let audienceInitialSelection: UserBookAnnotationAudience
    let isLoadingAudienceOptions: Bool
    let isAudienceOptionsLoaded: Bool
    let audienceOptionsError: String?
    let isWorking: Bool
    let composerPageCount: Int?
    let composerSaveError: String?
    let onJump: (Int) -> Void
    let onShowAll: () -> Void
    let onSelectClub: (ClubBookAudienceOption) -> Void
    let onApplyAudience: (UserBookAnnotationAudience) -> Void
    let onRetryAudience: () -> Void
    let onPublish: (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void

    func body(content: Content) -> some View {
        content
            .sheet(isPresented: $isShowingJump) {
                ReactionsJumpPageSheet(
                    copy: copy,
                    totalPages: totalPages,
                    initialPage: exactPage,
                    onJump: onJump,
                    onShowAll: onShowAll
                )
                .bookclubSheet([.medium])
            }
            .sheet(isPresented: $isShowingClubPicker) {
                ReactionsClubPicker(copy: copy, options: clubOptions, onSelect: onSelectClub)
                    .bookclubSheet([.medium, .large])
            }
            .sheet(isPresented: $isShowingAudiencePicker) {
                ReactionsAudiencePicker(
                    copy: copy,
                    initialSelection: audienceInitialSelection,
                    options: clubOptions,
                    isLoading: isLoadingAudienceOptions,
                    isApplying: isWorking,
                    onApply: onApplyAudience
                )
                .bookclubSheet([.medium, .large])
            }
            .sheet(isPresented: $isShowingReactionComposer) {
                if let composerPageCount {
                    PageReactionComposerSheet(
                        copy: copy,
                        audienceOptions: clubOptions,
                        audienceOptionsLoading: isLoadingAudienceOptions,
                        audienceOptionsLoaded: isAudienceOptionsLoaded,
                        audienceOptionsError: audienceOptionsError,
                        onRetryAudience: onRetryAudience,
                        isSaving: isWorking,
                        errorMessage: composerSaveError,
                        pageCount: composerPageCount,
                        onPublish: onPublish
                    )
                    .bookclubSheet([.medium, .large], selection: $composerDetent)
                }
            }
    }
}
