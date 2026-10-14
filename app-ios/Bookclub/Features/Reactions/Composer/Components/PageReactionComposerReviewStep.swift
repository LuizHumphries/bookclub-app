import SwiftUI

/// Step 4: audience, page and content summaries with per-section Edit actions.
struct PageReactionComposerReviewStep: View {
    let copy: BookclubCopy
    let audienceSummary: String
    let pageSummary: String
    let content: PageReactionContent?
    let mediaData: Data?
    let isAnimatedMedia: Bool
    let onEdit: (PageReactionComposerStep) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.reactionsReviewStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            PageReactionComposerReviewSection(
                title: copy.reactionsAudienceStep,
                value: audienceSummary,
                editLabel: copy.reactionsEdit,
                onEdit: { onEdit(.audience) }
            )
            PageReactionComposerReviewSection(
                title: copy.reactionsPagesStep,
                value: pageSummary,
                editLabel: copy.reactionsEdit,
                onEdit: { onEdit(.pages) }
            )
            if let content {
                PageReactionComposerReviewContentSection(
                    title: copy.reactionsComposeStep,
                    editLabel: copy.reactionsEdit,
                    onEdit: { onEdit(.compose) }
                ) {
                    PageReactionComposerContentSummary(
                        copy: copy,
                        content: content,
                        mediaData: mediaData,
                        isAnimatedMedia: isAnimatedMedia
                    )
                }
            }
        }
    }
}
