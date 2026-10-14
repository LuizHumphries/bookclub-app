import SwiftUI

/// The two ways into a club, read as one lockup on a single baseline: the tonal pill
/// for a link someone sent you, then the prominent create action. The pill carries the
/// resting floating elevation so it separates from the scrolling list the way the
/// squircle does instead of looking pasted on. Accessibility text sizes stack them,
/// because by then the label needs more width than the row can spare.
struct ClubsFloatingActions: View {
    let copy: BookclubCopy
    let dynamicTypeSize: DynamicTypeSize
    let isEnterBlocked: Bool
    let isCreateBlocked: Bool
    let onEnterClub: () -> Void
    let onClubLimit: () -> Void

    var body: some View {
        HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
            Spacer(minLength: 0)

            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .trailing, spacing: BookclubSpace.stackSm) {
                    enterClubAction
                    createClubAction
                }
            } else {
                enterClubAction
                createClubAction
            }
        }
        .zIndex(1)
    }

    private var enterClubAction: some View {
        Button {
            if isEnterBlocked {
                onClubLimit()
            } else {
                onEnterClub()
            }
        } label: {
            Label(copy.clubEnterAction, systemImage: "link")
        }
        .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md, fullWidth: false))
        .bookclubShadow(BookclubShadow.level1)
        .accessibilityLabel(copy.clubsEnterAccessibility)
    }

    private var createClubAction: some View {
        Group {
            if isCreateBlocked {
                Button {
                    onClubLimit()
                } label: {
                    createClubActionLabel
                }
            } else {
                NavigationLink(value: AppRoute.createClub) {
                    createClubActionLabel
                }
            }
        }
        .buttonStyle(BookclubFloatingActionStyle(size: .prominent))
        .accessibilityLabel(copy.clubsCreateAccessibility)
        .accessibilityIdentifier("club.create.open")
    }

    private var createClubActionLabel: some View {
        BookclubFloatingActionLabel(
            systemImage: "plus",
            size: .prominent
        )
    }
}
