import SwiftUI

/// A six-step, account-scoped release note surface. It is deliberately an in-shell overlay:
/// neither the scrim nor a back gesture can clear the pending marker. Only the two footer
/// actions write it — Dismiss on the opening page and Done on the last — so a reader who
/// declines the tour is never asked about this release again.
struct WhatIsNewModalView: View {
    let copy: BookclubCopy
    let language: AppLanguage
    @Binding var step: Int
    let isAcknowledging: Bool
    let errorMessage: String?
    let onAcknowledge: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    /// Flips once, on first appearance, and drives the whole staged arrival.
    @State private var hasEntered = false

    /// Each stage is a whole number of 80ms steps off the same curve, so the card, the art, the
    /// three lines of copy and the footer arrive as one movement rather than four animations.
    private func stage(_ steps: Double) -> Animation {
        BookclubMotion.changelogEntrance.delay(BookclubMotion.durationChangelogStagger * steps)
    }

    private var page: WhatIsNewStep { WhatIsNewStep.allCases[min(max(step, 0), WhatIsNewStep.allCases.count - 1)] }
    private var isFirstStep: Bool { page == .intro }
    private var isLastStep: Bool { page == WhatIsNewStep.allCases[WhatIsNewStep.allCases.count - 1] }

    var body: some View {
        GeometryReader { proxy in
            let modalWidth = proxy.size.width * BookclubChangelogMetric.modalWidthFraction
            let modalHeight = proxy.size.height * BookclubChangelogMetric.modalHeightFraction

            VStack(spacing: BookclubSpace.zero) {
                TabView(selection: $step) {
                    ForEach(WhatIsNewStep.allCases) { item in
                        WhatIsNewPage(
                            step: item,
                            copy: copy,
                            language: language,
                            width: modalWidth,
                            hasEntered: hasEntered,
                            reduceMotion: reduceMotion
                        )
                            .tag(item.rawValue)
                            .accessibilityElement(children: .combine)
                            .accessibilityLabel(item.accessibilityLabel(copy: copy))
                    }
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
                .disabled(isAcknowledging)
                .animation(reduceMotion ? nil : BookclubMotion.expressive, value: step)

                WhatIsNewFooter(
                    page: page,
                    copy: copy,
                    width: modalWidth,
                    isAcknowledging: isAcknowledging,
                    errorMessage: errorMessage,
                    onRetreat: retreat,
                    onAdvance: advance
                )
                    .opacity(hasEntered ? 1 : 0)
                    .offset(y: hasEntered ? 0 : BookclubChangelogMetric.entranceFooterRise)
                    .animation(
                        reduceMotion ? nil : stage(BookclubChangelogMetric.entranceFooterStep),
                        value: hasEntered
                    )
            }
            .frame(width: modalWidth, height: modalHeight)
            .background(BookclubColor.surfaceContainerLowest)
            .clipShape(RoundedRectangle(cornerRadius: BookclubChangelogMetric.modalRadius, style: .continuous))
            // Depth is the card's own shadow plus a single under-edge slipped below it. There is
            // no border: the raised object reads through light, not through an outline.
            .background {
                RoundedRectangle(cornerRadius: BookclubChangelogMetric.modalRadius, style: .continuous)
                    .stroke(
                        BookclubColor.primary.opacity(BookclubChangelogMetric.underEdgeOpacity),
                        lineWidth: BookclubChangelogMetric.underEdgeStroke
                    )
                    .offset(y: BookclubChangelogMetric.underEdgeOffset)
            }
            .bookclubShadow(BookclubShadow.level3)
            // The card itself carries only the slowest, simplest part of the arrival: it rises a
            // little and settles. Everything inside it is staged against this same curve.
            .scaleEffect(hasEntered ? 1 : BookclubChangelogMetric.entranceCardScale)
            .offset(y: hasEntered ? 0 : BookclubChangelogMetric.entranceCardRise)
            .opacity(hasEntered ? 1 : 0)
            .animation(reduceMotion ? nil : BookclubMotion.changelogEntrance, value: hasEntered)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .center)
        }
        .onAppear {
            // Reduce Motion keeps the end state and skips the travel: the modal is simply there.
            hasEntered = true
        }
    }

    private func advance() {
        guard !isAcknowledging else { return }
        if isLastStep {
            onAcknowledge()
        } else {
            withAnimation(reduceMotion ? nil : BookclubMotion.expressive) { step = page.rawValue + 1 }
        }
    }

    private func retreat() {
        guard !isAcknowledging else { return }
        // Dismiss is an answer, not an escape: it writes the same acknowledgement as finishing.
        if isFirstStep {
            onAcknowledge()
        } else {
            withAnimation(reduceMotion ? nil : BookclubMotion.expressive) { step = page.rawValue - 1 }
        }
    }
}
