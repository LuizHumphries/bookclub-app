import SwiftUI

/// Step 1: who can see the reaction. Selection and the personalized picker are decided by the
/// host through `onSelect`; this view only renders the current audience and loading state.
struct PageReactionComposerAudienceStep: View {
    let copy: BookclubCopy
    let audience: PageReactionComposerAudience
    let hasAudienceOptions: Bool
    let audienceOptionsLoading: Bool
    let audienceOptionsLoaded: Bool
    let audienceOptionsError: String?
    let selectedClubNames: String
    let onSelect: (PageReactionComposerAudience) -> Void
    let onRetryAudience: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsAudienceStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            choice(
                .onlyYou,
                title: copy.reactionsAudienceOnlyYou,
                detail: copy.reactionsAudienceOnlyYouBody,
                icon: "lock.fill",
                accent: .clay,
                identifier: "reactions.audience.only-you"
            )
            choice(
                .everyone,
                title: copy.reactionsAudienceEveryone,
                detail: copy.reactionsAudienceEveryoneBody,
                icon: "globe",
                accent: .moss,
                identifier: "reactions.audience.everyone"
            )
            if !audienceOptionsLoaded || hasAudienceOptions {
                choice(
                    .personalized,
                    title: copy.reactionsAudiencePersonalized,
                    detail: copy.reactionsAudiencePersonalizedBody,
                    icon: "person.2.fill",
                    accent: .amber,
                    identifier: "reactions.audience.personalized"
                )
            }
            if audienceOptionsLoading {
                BookclubNotice(text: copy.reactionsAudienceLoading, leading: .progress)
            } else if let audienceOptionsError {
                BookclubNotice(text: audienceOptionsError, isError: true)
                Button(copy.reactionsAudienceRetry, action: onRetryAudience)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            } else if audienceOptionsLoaded && !hasAudienceOptions {
                BookclubNotice(text: copy.reactionsAudienceNoEligibleClubs)
            }
            if audience == .personalized, !selectedClubNames.isEmpty {
                Text(selectedClubNames)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubAccent.amber.ink)
                    .lineLimit(2)
                    .accessibilityLabel(selectedClubNames)
            }
        }
    }

    private func choice(
        _ value: PageReactionComposerAudience,
        title: String,
        detail: String,
        icon: String,
        accent: BookclubAccent,
        identifier: String
    ) -> some View {
        PageReactionComposerAudienceChoice(
            title: title,
            detail: detail,
            icon: icon,
            accent: accent,
            identifier: identifier,
            isSelected: audience == value,
            onTap: { onSelect(value) }
        )
    }
}
