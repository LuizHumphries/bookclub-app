import Foundation
import SwiftUI

extension ReactionsView {
    @ViewBuilder
    var heroStage: some View {
        VStack(spacing: BookclubSpace.zero) {
            ZStack {
                HStack {
                    Button { dismiss() } label: {
                        Image(systemName: "chevron.left")
                            .bookclubIcon(BookclubIcon.md)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubReactionsPageMetric.rowActionBox, height: BookclubReactionsPageMetric.rowActionBox)
                    }
                    .buttonStyle(BookclubPressStyle(scale: 0.9))
                    .accessibilityLabel(copy.backAction)

                    Spacer(minLength: BookclubSpace.zero)

                }

                Text(copy.reactionsTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)
                    .frame(maxWidth: .infinity)
                    .allowsTightening(false)
            }
            .frame(minHeight: BookclubReactionsPageMetric.rowActionBox)

            VStack(spacing: BookclubSpace.tightGap) {
                Text(book?.title ?? copy.reactionsBookLoading)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)
                    .fixedSize(horizontal: false, vertical: true)

                if hasClubScope {
                    Text(clubName ?? copy.reactionsClub)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .multilineTextAlignment(.center)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }
            .padding(.top, BookclubSpace.s1)

            if hasBothScopes {
                scopeSelector
                    .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    private var scopeSelector: some View {
        HStack(spacing: BookclubSpace.zero) {
            scopeButton(.yours, label: copy.reactionsYours)
            scopeButton(.club, label: copy.reactionsClub)
        }
        .padding(BookclubSpace.micro)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay { Capsule().stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline) }
        .clipShape(Capsule())
        .fixedSize(horizontal: true, vertical: false)
        .frame(maxWidth: .infinity, alignment: .center)
        .accessibilityElement(children: .contain)
    }

    private func scopeButton(_ value: ReactionsScope, label: String) -> some View {
        Button {
            selectScope(value)
        } label: {
            Text(label)
                .bookclubText(.labelBold)
                .foregroundStyle(scope == value ? BookclubColor.onPrimary : BookclubColor.onSurface)
                .padding(.horizontal, BookclubSpace.s2)
                .frame(minHeight: BookclubSpace.tapTarget)
                .background(scope == value ? BookclubColor.primary : BookclubColor.surfaceContainerLowest)
                .clipShape(Capsule())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(label)
        .accessibilityAddTraits(scope == value ? .isSelected : [])
    }

    @ViewBuilder
    var utilityControls: some View {
        VStack(spacing: BookclubSpace.s1) {
            privacyControl
            ReactionsUtilityLayout(
                forceStack: dynamicTypeSize.isAccessibilitySize,
                layoutDirection: layoutDirection
            ) {
                sortControl
                jumpControl
            }
        }
    }

    @ViewBuilder
    var reactionAddControl: some View {
        if route.userBookID != nil || route.hasClubScope {
            Button {
                guard book != nil else { return }
                pageReactionSaveError = nil
                reactionComposerDetent = .large
                isShowingReactionComposer = true
                loadAudienceOptions()
            } label: {
                Label(copy.reactionsAdd, systemImage: "plus")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
            .disabled(isWorking || book == nil)
            .accessibilityIdentifier("reactions.add")
            .overlay {
                ReactionSparkleBurst(trigger: firstReactionSparkleTrigger)
            }
        }
    }

    func loadAudienceOptions() {
        guard let sourceBook = book else { return }
        isLoadingAudienceOptions = true
        isAudienceOptionsLoaded = false
        audienceOptionsError = nil
        Task { @MainActor in
            defer { isLoadingAudienceOptions = false }
            do {
                clubOptions = try await store.pageReactionAudienceOptions(for: sourceBook)
                isAudienceOptionsLoaded = true
            } catch is CancellationError {
                return
            } catch {
                audienceOptionsError = localizedAPIErrorMessage(
                    for: error,
                    copy: copy,
                    fallback: copy.reactionsAudienceLoadFailed
                )
            }
        }
    }

    private var displayedPrivacyFilter: ReactionsPrivacyFilter {
        // Club projections are inherently shared. Keep the filter slot in the stable
        // header geometry, but do not show a stale Yours selection while Club is active.
        scope == .club ? .shared : privacyFilter
    }

    private var privacyControl: some View {
        Button {
            isShowingFilterPopover = true
        } label: {
            reactionsUtilityLabel(
                icon: privacySymbol(displayedPrivacyFilter),
                title: privacyLabel(displayedPrivacyFilter),
                showsDisclosure: scope == .yours
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsFilter)
        .accessibilityValue(privacyLabel(displayedPrivacyFilter))
        .disabled(!hasPersonalScope || scope != .yours)
        .popover(isPresented: $isShowingFilterPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                ForEach(ReactionsPrivacyFilter.allCases, id: \.self) { filter in
                    Button {
                        privacyFilter = filter
                        exactPage = nil
                        isShowingFilterPopover = false
                    } label: {
                        Label(privacyLabel(filter), systemImage: privacySymbol(filter))
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                    .buttonStyle(.plain)
                    .frame(minHeight: BookclubSpace.tapTarget)
                }
            }
            .padding(BookclubSpace.cardPadding)
            .presentationCompactAdaptation(.popover)
        }
    }

    private var sortControl: some View {
        Button {
            isShowingSortPopover = true
        } label: {
            reactionsUtilityLabel(
                icon: "list.number",
                title: sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsSort)
        .accessibilityValue(sort == .bookOrder ? copy.reactionsBookOrder : copy.reactionsLatestFirst)
        .popover(isPresented: $isShowingSortPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                Button {
                    sort = .bookOrder
                    expandedGroups.removeAll()
                    isShowingSortPopover = false
                } label: {
                    Label(copy.reactionsBookOrder, systemImage: "list.number")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
                Button {
                    sort = .latestFirst
                    expandedGroups.removeAll()
                    isShowingSortPopover = false
                } label: {
                    Label(copy.reactionsLatestFirst, systemImage: "clock")
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(minHeight: BookclubSpace.tapTarget)
            }
            .buttonStyle(.plain)
            .padding(BookclubSpace.cardPadding)
            .presentationCompactAdaptation(.popover)
        }
    }

    private var jumpControl: some View {
        Button {
            isShowingJump = true
        } label: {
            reactionsUtilityLabel(icon: "magnifyingglass", title: copy.reactionsJumpToPage)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsJumpToPage)
        .disabled(isLoading)
    }

    private func reactionsUtilityLabel(
        icon: String,
        title: String,
        showsDisclosure: Bool = true
    ) -> some View {
        HStack(spacing: BookclubSpace.zero) {
            Image(systemName: icon)
                .bookclubIcon(BookclubIcon.md)
                .padding(.trailing, BookclubSpace.stackSm)
            Text(title)
                .bookclubText(.labelSm)
                .lineLimit(2)
                .fixedSize(horizontal: false, vertical: true)
            Spacer(minLength: BookclubSpace.zero)
            if showsDisclosure {
                Image(systemName: "chevron.down").bookclubIcon(BookclubIcon.sm)
            }
        }
        .foregroundStyle(BookclubColor.onSurface)
        .padding(.horizontal, BookclubSpace.s2)
        .frame(minHeight: BookclubSpace.tapTarget)
        .background(BookclubColor.surfaceContainerLowest)
        .overlay {
            Capsule()
                .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
        }
        .clipShape(Capsule())
    }

    @ViewBuilder
    var content: some View {
        if isLoading && rows.isEmpty && visiblePageReactions.isEmpty {
            ReactionsLoadingState(copy: copy, isClub: scope == .club)
        } else if !feedSections.isEmpty {
            VStack(alignment: .leading, spacing: BookclubSpace.zero) {
                ReactionsFeedView(
                    sections: feedSections,
                    copy: copy,
                    scope: scope,
                    expandedGroups: expandedGroups,
                    loadMedia: { reaction in
                        if scope == .yours, let userBookID = route.userBookID {
                            return try await store.pageReactionMedia(reaction, for: userBookID).value
                        }
                        if scope == .club,
                           let clubID = activeClubID,
                           let clubBookID = activeClubBookID {
                            return try await service.getClubBookPageReactionMedia(
                                clubID: clubID,
                                clubBookID: clubBookID,
                                page: reaction.bookPage,
                                reactionID: reaction.reactionId
                            ).value
                        }
                        throw BookNoteDeletionError.unavailable
                    },
                    onToggleSection: toggle,
                    onAudienceLegacy: beginAudienceEdit,
                    onDeleteLegacy: beginDelete,
                    onHideLegacy: hide,
                    onReportLegacy: report,
                    onDeletePageReaction: deletePageReaction,
                    onAudiencePageReaction: { reaction in
                        beginPageReactionAudienceEdit(reaction)
                    },
                    onHidePageReaction: { reaction in
                        hidePageReaction(reaction)
                    },
                    onReportPageReaction: { reaction in
                        reportPageReaction = reaction
                        isShowingPageReactionReport = true
                    },
                    viewerMembershipID: clubSnapshot?.club.viewerMembership?.id,
                    viewerName: viewerName,
                    viewerImage: viewerImage,
                    canMutateViewer: route.userBookID != nil,
                    canMutatePageReaction: scope == .club && clubSnapshot?.club.viewerMembership != nil
                )
                if exactPage != nil {
                    ReactionsShowAllAction(copy: copy) {
                        exactPage = nil
                    }
                    .padding(.top, BookclubSpace.stackSm)
                }
            }
        } else if let exactPage {
            ReactionsExactPageEmpty(copy: copy, page: exactPage) { self.exactPage = nil }
        } else {
            // intentionally no CTA: Add reaction is already the primary action above the feed when this route permits it.
            BookclubEmptyState(
                title: copy.reactionsEmptyTitle,
                message: scope == .club ? copy.reactionsClubEmptyBody : copy.reactionsYoursEmptyBody,
                glyph: "face.smiling",
                accent: .amber
            ) { EmptyView() }
        }
    }

    private func privacyLabel(_ filter: ReactionsPrivacyFilter) -> String {
        switch filter {
        case .all: copy.reactionsFilterAll
        case .shared: copy.reactionsFilterShared
        case .private: copy.reactionsFilterPrivate
        }
    }

    private func privacySymbol(_ filter: ReactionsPrivacyFilter) -> String {
        switch filter {
        case .all: "line.3.horizontal.decrease.circle"
        case .shared: "globe"
        case .private: "lock.fill"
        }
    }

    private func selectScope(_ value: ReactionsScope) {
        guard value != scope else { return }
        if value == .club, !route.hasClubScope {
            switch clubOptions.count {
            case 0: return
            case 1:
                selectedClub = clubOptions[0]
                clubSnapshot = nil
                clubAnnotations = []
                clubPageReactions = []
                scope = .club
                expandedGroups.removeAll()
                Task { await loadClub(option: clubOptions[0]) }
            default:
                isShowingClubPicker = true
            }
        } else {
            scope = value
            exactPage = nil
            expandedGroups.removeAll()
        }
    }

    private func toggle(_ section: ReactionsFeedSection) {
        if expandedGroups.contains(section.id) {
            expandedGroups.remove(section.id)
        } else {
            expandedGroups.insert(section.id)
        }
    }
}
