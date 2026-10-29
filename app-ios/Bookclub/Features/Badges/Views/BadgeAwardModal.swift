import SwiftUI

/// A global, dismissible celebration shown after the server confirms one or more new
/// badges. The card is a horizontal carousel so a burst of awards stays one calm
/// interruption. Its scrim is a separate layer: it remains fixed to the window while
/// the card exits, then the shell advances the store after the animation completes.
struct BadgeAwardModal: View {
    let items: [BadgeDefinition]
    let copy: BookclubCopy
    var animatesEntrance = true
    var onPageAppeared: ((String) -> Void)?
    var onDone: (([String]) -> Void)?
    var onViewAll: (([String]) -> Void)?

    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var selectedIndex = 0
    @State private var presentedAwardIDs = Set<String>()
    @State private var pagerHeight: CGFloat = 0
    @State private var cardOpacity = 1.0
    @State private var cardOffset: CGFloat = 0
    @State private var scrimOpacity = 1.0
    @State private var hasRequestedDismissal = false

    init(
        items: [BadgeDefinition],
        copy: BookclubCopy,
        animatesEntrance: Bool = true,
        onPageAppeared: ((String) -> Void)? = nil,
        onDone: (([String]) -> Void)? = nil,
        onViewAll: (([String]) -> Void)? = nil
    ) {
        self.items = items
        self.copy = copy
        self.animatesEntrance = animatesEntrance
        self.onPageAppeared = onPageAppeared
        self.onDone = onDone
        self.onViewAll = onViewAll
    }

    /// Compatibility initializer for one-page previews and existing golden fixtures.
    init(item: BadgeDefinition, copy: BookclubCopy, animatesEntrance: Bool = true) {
        self.init(items: [item], copy: copy, animatesEntrance: animatesEntrance)
    }

    private var boundedIndex: Int {
        guard !displayedItems.isEmpty else { return 0 }
        return min(max(selectedIndex, 0), displayedItems.count - 1)
    }

    private var displayedItems: [BadgeDefinition] {
        guard !presentedAwardIDs.isEmpty else { return items }
        return items.filter { presentedAwardIDs.contains($0.id) }
    }

    private var initialPagerHeight: CGFloat {
        BookclubBadgeMetric.expandedArt
            + BookclubSpace.pageSection * 2
            + BookclubSpace.stackMd * 2
            + BookclubSpace.stackLg
    }

    var body: some View {
        ZStack {
            Button(action: { requestDismissal(.done) }) {
                BookclubColor.sheetScrim
                    .ignoresSafeArea()
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel(copy.badgeClose)
            .opacity(scrimOpacity)
            .accessibilityHidden(hasRequestedDismissal)

            GeometryReader { proxy in
                ScrollView {
                    VStack(spacing: BookclubSpace.zero) {
                        Spacer(minLength: BookclubSpace.pageSection)
                        BookclubCard(fill: BookclubColor.surfaceContainerLowest) {
                            VStack(spacing: BookclubSpace.stackMd) {
                                TabView(selection: $selectedIndex) {
                                    ForEach(Array(displayedItems.enumerated()), id: \.element.id) { index, item in
                                        BadgeAwardPage(
                                            item: item,
                                            copy: copy,
                                            animatesEntrance: animatesEntrance && index == boundedIndex
                                        )
                                        .tag(index)
                                        .background {
                                            GeometryReader { pageProxy in
                                                Color.clear.preference(
                                                    key: BadgeAwardPageHeightKey.self,
                                                    value: [item.id: pageProxy.size.height]
                                                )
                                            }
                                        }
                                        .frame(maxHeight: .infinity, alignment: .top)
                                        .background { BadgeAwardPagerBounceLock() }
                                    }
                                }
                                .tabViewStyle(.page(indexDisplayMode: .never))
                                // TabView has no useful intrinsic height. Page preferences
                                // measure the full hero-plus-copy stack; the estimate only
                                // covers the first frame. The surrounding scroll view handles
                                // any overflow at large Dynamic Type.
                                .frame(height: pagerHeight > 0 ? pagerHeight : initialPagerHeight)
                                .onPreferenceChange(BadgeAwardPageHeightKey.self) { heights in
                                    pagerHeight = heights.values.max() ?? pagerHeight
                                }

                                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                                    if displayedItems.count > 1 {
                                        // A swipeable carousel reads its position from dots, the
                                        // same marker the Home carousels use, instead of a
                                        // "Badge 1 of 3" sentence. VoiceOver keeps the sentence
                                        // and swipes up/down to change page.
                                        HStack(spacing: BookclubSpace.micro) {
                                            ForEach(displayedItems.indices, id: \.self) { index in
                                                Circle()
                                                    .fill(
                                                        index == boundedIndex
                                                            ? BookclubColor.onSurface
                                                            : BookclubColor.onSurfaceVariant.opacity(
                                                                BookclubEmphasis.homeCarouselInactiveDotOpacity
                                                            )
                                                    )
                                                    .frame(
                                                        width: BookclubCoverMetric.compactTitleInset,
                                                        height: BookclubCoverMetric.compactTitleInset
                                                    )
                                            }
                                        }
                                        .frame(maxWidth: .infinity)
                                        .accessibilityElement(children: .ignore)
                                        .accessibilityLabel(copy.badgeAwardPage(boundedIndex + 1, displayedItems.count))
                                        .accessibilityAdjustableAction { direction in
                                            switch direction {
                                            case .increment: move(to: boundedIndex + 1)
                                            case .decrement: move(to: boundedIndex - 1)
                                            @unknown default: break
                                            }
                                        }
                                    }

                                    // One emphasized action: browsing the collection is the
                                    // invitation; Done stays quiet beside it.
                                    HStack(spacing: BookclubSpace.stackSm) {
                                        Button(copy.badgeAwardDone) {
                                            requestDismissal(.done)
                                        }
                                        .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, fullWidth: true))

                                        Button(copy.badgeAwardViewAll) {
                                            requestDismissal(.viewAll)
                                        }
                                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: true))
                                    }
                                }
                                .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                                .padding(.bottom, BookclubSpace.pageSection)
                            }
                        }
                        .padding(.horizontal, BookclubSpace.pageHorizontalInset)

                        Spacer(minLength: BookclubSpace.pageSection)
                    }
                    .frame(minHeight: proxy.size.height)
                }
                .scrollIndicators(.hidden)
            }
            .frame(maxWidth: BookclubBadgeMetric.awardMaxWidth)
            .opacity(cardOpacity)
            .offset(y: cardOffset)
        }
        .ignoresSafeArea()
        .presentationBackground(.clear)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear {
            if presentedAwardIDs.isEmpty {
                presentedAwardIDs = Set(items.map(\.id))
            }
            announceCurrentPage()
            present()
        }
        .onChange(of: selectedIndex) { _, _ in announceCurrentPage() }
        .onChange(of: items.map(\.id)) { _, newIDs in
            let newIDSet = Set(newIDs)
            if presentedAwardIDs.isEmpty || presentedAwardIDs.isDisjoint(with: newIDSet) {
                presentedAwardIDs = newIDSet
                selectedIndex = 0
                hasRequestedDismissal = false
                present()
            } else {
                selectedIndex = boundedIndex
            }
            announceCurrentPage()
        }
        .onChange(of: reduceMotion) { _, reduced in
            if reduced { settlePresentation() }
        }
    }

    private enum Dismissal {
        case done
        case viewAll
    }

    private func announceCurrentPage() {
        guard displayedItems.indices.contains(boundedIndex) else { return }
        onPageAppeared?(displayedItems[boundedIndex].id)
    }

    private func move(to index: Int) {
        guard displayedItems.indices.contains(index), index != boundedIndex else { return }
        withAnimation(BookclubMotion.standard) {
            selectedIndex = index
        }
    }

    private func present() {
        guard animatesEntrance, !reduceMotion else {
            settlePresentation()
            return
        }

        cardOpacity = 0
        cardOffset = BookclubSpace.s2
        scrimOpacity = 0
        withAnimation(BookclubMotion.standard) {
            scrimOpacity = 1
        }
        withAnimation(BookclubMotion.exit) {
            cardOpacity = 1
            cardOffset = 0
        }
    }

    private func requestDismissal(_ dismissal: Dismissal) {
        guard !hasRequestedDismissal else { return }
        hasRequestedDismissal = true

        guard !reduceMotion else {
            settlePresentation()
            finishDismissal(dismissal, ids: presentedAwardIDs.isEmpty ? items.map(\.id) : Array(presentedAwardIDs))
            return
        }

        // The scrim is deliberately animated in its own transaction. It never inherits
        // the card's offset, so an exit frame cannot drag the dimmed window with it.
        withAnimation(BookclubMotion.exit) {
            cardOpacity = 0
            cardOffset = BookclubSpace.s2
        }
        withAnimation(BookclubMotion.standard) {
            scrimOpacity = 0
        }
        Task { @MainActor in
            try? await Task.sleep(for: .seconds(BookclubMotion.durationBase))
            guard !Task.isCancelled else { return }
            finishDismissal(dismissal, ids: presentedAwardIDs.isEmpty ? items.map(\.id) : Array(presentedAwardIDs))
        }
    }

    private func finishDismissal(_ dismissal: Dismissal, ids: [String]) {
        switch dismissal {
        case .done:
            if let onDone {
                onDone(ids)
            } else {
                dismiss()
            }
        case .viewAll:
            if let onViewAll {
                onViewAll(ids)
            } else {
                dismiss()
            }
        }
    }

    private func settlePresentation() {
        var transaction = Transaction()
        transaction.disablesAnimations = true
        withTransaction(transaction) {
            cardOpacity = 1
            cardOffset = 0
            scrimOpacity = 1
        }
    }
}

/// The paged TabView rubber-bands past its first and last award, exposing the bare card
/// behind the hero band. SwiftUI has no modifier for that, so this finds the pager's own
/// paging scroll view (not the outer vertical one) and stops it bouncing at the edges.
private struct BadgeAwardPagerBounceLock: UIViewRepresentable {
    func makeUIView(context: Context) -> UIView {
        let view = UIView()
        view.isUserInteractionEnabled = false
        return view
    }

    func updateUIView(_ uiView: UIView, context: Context) {
        DispatchQueue.main.async {
            var ancestor = uiView.superview
            while let current = ancestor {
                if let scrollView = current as? UIScrollView, scrollView.isPagingEnabled {
                    scrollView.bounces = false
                    return
                }
                ancestor = current.superview
            }
        }
    }
}
