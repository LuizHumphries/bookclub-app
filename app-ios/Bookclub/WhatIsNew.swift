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

                footer(width: modalWidth)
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

    private func footer(width: CGFloat) -> some View {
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
                Button(action: retreat) {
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

                Button(action: advance) {
                    HStack(spacing: BookclubSpace.s1) {
                        Text(primaryLabel)
                        TrailingGlyph(name: isLastStep ? "checkmark" : "arrow.right")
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

    private var primaryLabel: String {
        if isFirstStep { return copy.changelogCheckUpdates }
        return isLastStep ? copy.changelogComplete : copy.changelogNext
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

/// The arrow never sits naked beside the label; it rides in its own well on the button's edge.
private struct TrailingGlyph: View {
    let name: String

    var body: some View {
        Image(systemName: name)
            .bookclubIcon(BookclubIcon.sm)
            .frame(width: BookclubChangelogMetric.trailingIconWell, height: BookclubChangelogMetric.trailingIconWell)
            .background(BookclubColor.onPrimary.opacity(BookclubChangelogMetric.trailingIconWellOpacity), in: Circle())
            .accessibilityHidden(true)
    }
}

private struct WhatIsNewPage: View {
    let step: WhatIsNewStep
    let copy: BookclubCopy
    let language: AppLanguage
    let width: CGFloat
    let hasEntered: Bool
    let reduceMotion: Bool

    private func stage(_ steps: Double) -> Animation? {
        guard !reduceMotion else { return nil }
        return BookclubMotion.changelogEntrance.delay(BookclubMotion.durationChangelogStagger * steps)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.zero) {
            // Transparent page art painted straight onto the card: it bleeds through the top
            // corners and falls off in alpha at its lower edge, so the two fuse.
            Image(step.artworkName(language: language), bundle: .main)
                .resizable()
                .scaledToFit()
                .frame(width: width, height: width / BookclubChangelogMetric.artworkAspect)
                .accessibilityHidden(true)
                // The devices drift down into focus rather than snapping in at full size: the
                // art is the page's subject, so it is the one thing given room to move.
                .scaleEffect(hasEntered ? 1 : BookclubChangelogMetric.entranceArtScale, anchor: .top)
                .offset(y: hasEntered ? 0 : -BookclubChangelogMetric.entranceArtRise)
                .opacity(hasEntered ? 1 : 0)
                .animation(stage(BookclubChangelogMetric.entranceArtStep), value: hasEntered)

            // The art's height follows the card's width, so on a short screen the copy is what
            // must yield. It scrolls rather than being cut off mid-sentence.
            ScrollView(.vertical, showsIndicators: false) {
                VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
                    Text("\(copy.changelogTitle) · \(copy.changelogStepCounter(step.rawValue + 1, total: WhatIsNewStep.allCases.count))")
                        .bookclubText(.labelBold)
                        .tracking(1.4)
                        .foregroundStyle(BookclubColor.primary)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(3)))
                    Text(step.title(copy: copy))
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(4)))
                    Text(step.body(copy: copy))
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                        .modifier(EntranceRise(shown: hasEntered, animation: stage(5)))
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.horizontal, BookclubSpace.cardPaddingLg)
                .padding(.top, BookclubSpace.relatedSiblings)
                .padding(.bottom, BookclubSpace.relatedSiblings)
            }
            .scrollBounceBehavior(.basedOnSize)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// One line of copy joining the arrival: it lifts into place and fades up, nothing else.
private struct EntranceRise: ViewModifier {
    let shown: Bool
    let animation: Animation?

    func body(content: Content) -> some View {
        content
            .opacity(shown ? 1 : 0)
            .offset(y: shown ? 0 : BookclubChangelogMetric.entranceCopyRise)
            .animation(animation, value: shown)
    }
}

private enum WhatIsNewStep: Int, CaseIterable, Identifiable {
    case intro
    case calendar
    case flame
    case backdate
    case badges
    case reviews

    var id: Int { rawValue }

    func title(copy: BookclubCopy) -> String {
        switch self {
        case .intro: return copy.changelogIntroTitle
        case .calendar: return copy.changelogCalendarTitle
        case .flame: return copy.changelogFlameTitle
        case .backdate: return copy.changelogBackdateTitle
        case .badges: return copy.changelogBadgesTitle
        case .reviews: return copy.changelogReviewsTitle
        }
    }

    func body(copy: BookclubCopy) -> String {
        switch self {
        case .intro: return copy.changelogIntroBody
        case .calendar: return copy.changelogCalendarBody
        case .flame: return copy.changelogFlameBody
        case .backdate: return copy.changelogBackdateBody
        case .badges: return copy.changelogBadgesBody
        case .reviews: return copy.changelogReviewsBody
        }
    }

    func accessibilityLabel(copy: BookclubCopy) -> String {
        "\(title(copy: copy)). \(body(copy: copy))"
    }

    /// v3 artwork is text-free and locale-neutral, so one asset per step regardless of language.
    func artworkName(language: AppLanguage) -> String {
        switch self {
        case .intro: return "bookclub-update-v3-intro"
        case .calendar: return "bookclub-update-v3-calendar"
        case .flame: return "bookclub-update-v3-flame"
        case .backdate: return "bookclub-update-v3-backdate"
        case .badges: return "bookclub-update-v3-badges"
        // No dedicated art yet: the review page borrows the opening illustration.
        case .reviews: return "bookclub-update-v3-intro"
        }
    }
}
