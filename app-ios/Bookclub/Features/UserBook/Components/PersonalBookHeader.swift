import SwiftUI

/// The top of the book screen: the club tape when a club reads it too, the back/menu bar
/// and the cover-and-title summary. The menu carries the status moves and the two
/// confirmations that hang off it (correct a completion, remove the book).
struct PersonalBookHeader: View {
    let entry: LibraryBook
    let clubName: String?
    let hasPendingCompletionCorrection: Bool
    let copy: BookclubCopy
    let language: AppLanguage
    var namespace: Namespace.ID?
    @Bindable var model: UserBookModel

    var body: some View {
        if let clubName {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                BookclubClubTape(clubName: clubName, activity: tapeActivity)
                    .accessibilityLabel(copy.bookReadingWithClubAccessibility(clubName))

                bar
            }
        } else {
            bar
        }
    }

    private var tapeActivity: BookclubClubTape.Activity {
        switch entry.status {
        case .reading: .reading
        case .none, .paused, .completed, .abandoned, .unknown: .inactive
        }
    }

    private var bar: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            PersonalBookTopBar(
                backLabel: copy.backAction,
                onBack: { model.leave() },
                menu: { menu }
            )

            PersonalBookSummary(
                title: entry.title,
                author: entry.author,
                publisher: entry.book.publisher,
                detailsLabel: copy.bookViewMoreDetails,
                detailsRoute: AppRoute.bookDetails(entry.id),
                cover: { cover },
                badges: {
                    PersonalBookBadges(
                        statusLabel: copy.statusLabel(for: entry.status),
                        isProgress: entry.status == .reading || entry.status == .completed,
                        category: copy.bookCategory(for: entry)
                    )
                }
            )
        }
    }

    @ViewBuilder
    private var cover: some View {
        let art = BookclubCover(title: entry.title, url: entry.coverURL, size: .lg)

        if let namespace {
            art.bookclubZoomSource(id: entry.id, in: namespace)
        } else {
            art
        }
    }

    private var menu: some View {
        PersonalBookMenu(
            items: BookMenuAction.actions(
                for: entry.status,
                hasPendingCompletionCorrection: hasPendingCompletionCorrection
            ).map {
                PersonalBookMenuItem(action: $0, label: copy.label(for: $0), symbol: $0.symbol)
            },
            isWorking: model.isWorking,
            moreLabel: copy.bookMoreActions,
            removeLabel: copy.bookRemove,
            onAction: { model.performMenuAction($0) },
            onRemove: { model.isConfirmingRemove = true }
        )
        .modifier(
            PersonalBookCorrectCompletionDialog(
                isPresented: $model.isConfirmingDidNotFinish,
                title: copy.bookDidNotFinish,
                confirmLabel: copy.bookDidNotFinishConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookDidNotFinishBody,
                onConfirm: { model.confirmCompletionCorrection() }
            )
        )
        .modifier(
            PersonalBookRemoveDialog(
                isPresented: $model.isConfirmingRemove,
                title: copy.bookRemoveTitle,
                confirmLabel: copy.bookRemoveConfirm,
                cancelLabel: copy.bookCancel,
                message: copy.bookRemoveBody,
                onConfirm: { model.confirmRemove() }
            )
        )
    }
}
