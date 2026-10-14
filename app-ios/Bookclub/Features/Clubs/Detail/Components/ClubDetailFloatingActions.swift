import SwiftUI

/// The two floating actions pinned to the bottom-trailing corner of the club detail:
/// invite a reader and add a book. Each one shows only when the capability snapshot
/// offers it, and disables while a lifecycle refresh is in flight.
struct ClubDetailFloatingActions: View {
    let copy: BookclubCopy
    let capabilities: ClubDetailSurfaceCapabilities
    let onInvite: () -> Void
    let onAddBook: () -> Void

    var body: some View {
        HStack(alignment: .bottom, spacing: BookclubSpace.stackSm) {
            Spacer(minLength: 0)

            VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                if capabilities.canInvite {
                    BookclubFloatingAction(
                        systemImage: "person.badge.plus",
                        label: copy.clubInviteAction,
                        size: .compact,
                        tone: .tonal
                    ) {
                        onInvite()
                    }
                    .disabled(!capabilities.allowsMutation(capabilities.canInvite))
                    .accessibilityIdentifier("club.invite.open")
                    .accessibilityValue(
                        capabilities.isRefreshing
                            ? copy.clubLifecycleRefreshing
                            : ""
                    )
                }

                if capabilities.canAddClubBook || capabilities.canAddPastRead {
                    BookclubFloatingAction(
                        systemImage: "plus",
                        label: copy.clubAddBookAction
                    ) {
                        onAddBook()
                    }
                    .disabled(!capabilities.allowsMutation(capabilities.canAddClubBook || capabilities.canAddPastRead))
                    .accessibilityValue(
                        capabilities.isRefreshing
                            ? copy.clubLifecycleRefreshing
                            : ""
                    )
                }
            }
            .zIndex(1)
        }
        .padding(.trailing, BookclubSpace.containerMargin)
        .padding(.top, BookclubSpace.gutter)
        .padding(.bottom, BookclubSpace.stackSm)
    }
}
