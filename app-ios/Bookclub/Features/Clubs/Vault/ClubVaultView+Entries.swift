import SwiftUI

extension ClubVaultView {
    @ViewBuilder
    var vault: some View {
        if isInitialLoad {
            ClubVaultLoadingRows(label: copy.clubVaultLoading)
        } else if let vaultError, entries.isEmpty {
            BookclubNotice(text: vaultError, isError: true)
        } else {
            VStack(spacing: BookclubSpace.gutter) {
                if let vaultError {
                    BookclubNotice(text: vaultError, isError: true)
                }
                if tabEntries.isEmpty {
                    BookclubEmptyState(
                        title: vaultTab == .review ? copy.clubVaultReviewsEmptyTitle : copy.clubVaultEmptyTitle,
                        message: vaultTab == .review ? copy.clubVaultReviewsEmptyBody : copy.clubVaultEmptyBody,
                        glyph: vaultTab == .review ? "star.bubble" : "quote.bubble",
                        accent: vaultTab == .review ? .lagoon : .amber
                    ) {
                        if let localBook {
                            Button(addActionLabel) {
                                preparingFromEmptyState = true
                                prepareNoteComposer(for: localBook, kind: vaultTab)
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md, isLoading: isPreparingNote && preparingFromEmptyState))
                        }
                    }
                } else {
                    let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
                    let viewerTrackedPages = viewerActiveReading?.trackedPages
                    ForEach(tabEntries.prefix(1)) { entry in
                        ClubVaultEntry(
                            entry: entry,
                            kind: vaultTab,
                            copy: copy,
                            isViewer: entry.membershipId == viewerMembershipID,
                            viewerRating: localBook?.rating,
                            viewerTrackedPages: viewerTrackedPages,
                            onReport: reportAnnotation
                        )
                    }
                    if tabEntries.count > 1 {
                        Button(copy.bookViewMore) {
                            allEntriesPage = 1
                            isShowingAllEntries = true
                        }
                        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))
                        .accessibilityIdentifier("club.annotations.view-more")
                    }
                }
            }
        }
    }

    @ViewBuilder
    func loadFailureState(message: String) -> some View {
        BookclubEmptyState(
            title: copy.clubLoadFailedTitle,
            message: message,
            glyph: "book.closed",
            accent: .lagoon
        ) {
            Button(copy.clubRetry) { Task { await load() } }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
        }
    }

    /// A report opens from whichever sheet is on top, since a sheet cannot stack from its parent.
    func safetyReportBinding(inEntriesSheet: Bool) -> Binding<Bool> {
        Binding(
            get: { isShowingSafetyReport && isShowingAllEntries == inEntriesSheet },
            set: { isShowingSafetyReport = $0 }
        )
    }

    @ViewBuilder
    var safetyReportSheet: some View {
        if let annotation = safetyReportAnnotation {
            SafetyReportSheet(
                target: .sharedNote(
                    clubID: clubID,
                    clubBookID: clubBookID,
                    membershipID: annotation.membershipId,
                    annotationID: annotation.annotationId
                ),
                service: service.contractService
            )
        }
    }

    private static let entriesPageSize = 5

    private var allEntriesPageCount: Int {
        max(1, (tabEntries.count + Self.entriesPageSize - 1) / Self.entriesPageSize)
    }

    /// Every member's entry for the selected tab, five per page, so the club page itself
    /// only ever shows one.
    var allEntriesSheet: some View {
        let page = min(max(allEntriesPage, 1), allEntriesPageCount)
        let start = (page - 1) * Self.entriesPageSize
        let pageEntries = Array(tabEntries.dropFirst(start).prefix(Self.entriesPageSize))
        let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
        return NavigationStack {
            ScrollViewReader { proxy in
                BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                    VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
                        Color.clear.frame(height: 0).id("club.entries.sheet.top")
                        ForEach(pageEntries) { entry in
                            ClubVaultEntry(
                                entry: entry,
                                kind: vaultTab,
                                copy: copy,
                                isViewer: entry.membershipId == viewerMembershipID,
                                viewerRating: localBook?.rating,
                                viewerTrackedPages: viewerActiveReading?.trackedPages,
                                reviewDisplay: .preview(open: { annotation in
                                    openedReview = OpenedClubReview(entry: entry, annotationID: annotation.id)
                                }),
                                onReport: reportAnnotation
                            )
                        }
                        if allEntriesPageCount > 1 {
                            entriesPager(page: page)
                        }
                    }
                }
                .onChange(of: allEntriesPage) {
                    proxy.scrollTo("club.entries.sheet.top", anchor: .top)
                }
            }
            .navigationTitle(vaultTab == .review ? copy.bookTabReviews : copy.bookTabNotes)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { isShowingAllEntries = false }
                }
            }
        }
        .sheet(isPresented: safetyReportBinding(inEntriesSheet: true)) {
            safetyReportSheet
        }
        .sheet(item: $openedReview) { opened in
            openedReviewSheet(opened)
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("club.entries.sheet")
    }

    private func openedReviewSheet(_ opened: OpenedClubReview) -> some View {
        let viewerMembershipID = clubSnapshot?.club.viewerMembership?.id
        return NavigationStack {
            BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.stackSm) {
                ClubVaultEntry(
                    entry: opened.entry,
                    kind: .review,
                    copy: copy,
                    isViewer: opened.entry.membershipId == viewerMembershipID,
                    viewerRating: localBook?.rating,
                    viewerTrackedPages: viewerActiveReading?.trackedPages,
                    reviewDisplay: .full(annotationID: opened.annotationID),
                    onReport: reportAnnotation
                )
            }
            .navigationTitle(copy.bookTabReviews)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button(copy.bookNoteAudienceDone) { openedReview = nil }
                }
            }
        }
        .bookclubSheet([.large])
        .accessibilityIdentifier("club.review.sheet")
    }

    private func entriesPager(page: Int) -> some View {
        let previous = Button { allEntriesPage = page - 1 } label: {
            Label(copy.communityNotesPreviousPage, systemImage: "chevron.left")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page <= 1)
        .accessibilityIdentifier("club.entries.previous")
        let label = Text(copy.homePageOf(page, allEntriesPageCount))
            .bookclubText(.labelBold)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .frame(maxWidth: .infinity)
            .accessibilityIdentifier("club.entries.page")
        let next = Button { allEntriesPage = page + 1 } label: {
            Label(copy.communityNotesNextPage, systemImage: "chevron.right")
                .labelStyle(.titleAndIcon)
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .disabled(page >= allEntriesPageCount)
        .accessibilityIdentifier("club.entries.next")
        return ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.stackSm) {
                previous
                label
                next
            }
            VStack(spacing: BookclubSpace.stackSm) {
                label
                HStack(spacing: BookclubSpace.stackSm) {
                    previous
                    next
                }
            }
        }
    }

    private func reportAnnotation(_ annotation: APIClubBookAnnotation) {
        safetyReportAnnotation = annotation
        isShowingSafetyReport = true
    }
}
