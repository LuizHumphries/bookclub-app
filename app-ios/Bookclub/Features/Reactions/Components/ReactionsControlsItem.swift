import SwiftUI

/// Header, controls bar and add action at the top of the feed.
struct ReactionsControlsItem: View {
    let model: ReactionsModel
    let copy: BookclubCopy
    let onBack: () -> Void

    var body: some View {
        Group {
            ReactionsHeader(
                title: copy.reactionsTitle,
                bookTitle: model.book?.title ?? copy.reactionsBookLoading,
                clubName: model.hasClubScope ? (model.clubName ?? copy.reactionsClub) : nil,
                backLabel: copy.backAction,
                onBack: onBack
            ) {
                if model.hasBothScopes {
                    ReactionsScopeSelector(
                        scope: model.scope,
                        yoursLabel: copy.reactionsYours,
                        clubLabel: copy.reactionsClub,
                        onSelect: model.selectScope
                    )
                    .padding(.top, BookclubSpace.stackSm)
                }
            }
            ReactionsControlsBar(
                scope: model.scope,
                privacyFilter: model.privacyFilter,
                hasPersonalScope: model.hasPersonalScope,
                sort: model.sort,
                isLoading: model.isLoading,
                copy: copy,
                onFilter: { filter in
                    model.privacyFilter = filter
                    model.exactPage = nil
                },
                onSort: { value in
                    model.sort = value
                    model.expandedGroups.removeAll()
                },
                onJump: { model.isShowingJump = true }
            )
            if model.route.userBookID != nil || model.route.hasClubScope {
                ReactionsAddAction(
                    label: copy.reactionsAdd,
                    isDisabled: model.isWorking || model.book == nil,
                    sparkleTrigger: model.firstReactionSparkleTrigger,
                    onAdd: model.openComposer
                )
            }
        }
    }
}
