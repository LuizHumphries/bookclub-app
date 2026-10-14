import SwiftUI

/// Progress bar, optional error and the two actions. Back/Dismiss and Next/Done are measured
/// rather than split evenly. The owner decides what each action does.
struct WhatIsNewFooter: View {
    let page: WhatIsNewStep
    let copy: BookclubCopy
    let width: CGFloat
    let isAcknowledging: Bool
    let errorMessage: String?
    let onRetreat: () -> Void
    let onAdvance: () -> Void

    private var isFirstStep: Bool { page == .intro }
    private var isLastStep: Bool { page == WhatIsNewStep.allCases[WhatIsNewStep.allCases.count - 1] }

    private var primaryLabel: String {
        if isFirstStep { return copy.changelogCheckUpdates }
        return isLastStep ? copy.changelogComplete : copy.changelogNext
    }

    var body: some View {
        // The two actions carry different weights, so they are measured rather than split evenly.
        let usable = width - BookclubSpace.cardPaddingLg * 2 - BookclubChangelogMetric.footerGap
        let share = BookclubChangelogMetric.secondaryWeight + BookclubChangelogMetric.primaryWeight
        let secondaryWidth = usable * BookclubChangelogMetric.secondaryWeight / share

        return VStack(spacing: BookclubSpace.relatedSiblings) {
            HStack(spacing: BookclubChangelogMetric.progressGap) {
                ForEach(WhatIsNewStep.allCases) { item in
                    Capsule()
                        .fill(item.rawValue <= page.rawValue ? BookclubColor.primary : BookclubColor.surfaceContainerHigh)
                        .frame(height: BookclubChangelogMetric.progressHeight)
                }
            }
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(copy.changelogStepCounter(page.rawValue + 1, total: WhatIsNewStep.allCases.count))

            if let errorMessage {
                Text(errorMessage)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .accessibilityAddTraits(.isStaticText)
            }

            HStack(spacing: BookclubChangelogMetric.footerGap) {
                Button(action: onRetreat) {
                    Text(isFirstStep ? copy.changelogDismiss : copy.changelogBack)
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .ghost,
                        size: .lg,
                        isLoading: isAcknowledging && isFirstStep
                    )
                )
                .frame(width: secondaryWidth)
                .disabled(isAcknowledging)
                .accessibilityHint(isFirstStep ? copy.changelogDismissHint : "")

                Button(action: onAdvance) {
                    HStack(spacing: BookclubSpace.s1) {
                        Text(primaryLabel)
                        WhatIsNewTrailingGlyph(name: isLastStep ? "checkmark" : "arrow.right")
                    }
                }
                .buttonStyle(
                    BookclubButtonStyle(
                        variant: .solid,
                        size: .lg,
                        isLoading: isAcknowledging && isLastStep
                    )
                )
                .disabled(isAcknowledging)
                .accessibilityHint(isLastStep ? copy.changelogCompleteHint : "")
            }
        }
        .padding(.horizontal, BookclubSpace.cardPaddingLg)
        .padding(.bottom, BookclubSpace.cardPaddingLg)
        .padding(.top, BookclubSpace.s1)
    }
}
