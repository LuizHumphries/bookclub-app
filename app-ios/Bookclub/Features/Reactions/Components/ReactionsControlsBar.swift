import SwiftUI

/// Privacy filter plus sort and jump controls.
struct ReactionsControlsBar: View {
    let scope: ReactionsScope
    let privacyFilter: ReactionsPrivacyFilter
    let hasPersonalScope: Bool
    let sort: ReactionsSort
    let isLoading: Bool
    let copy: BookclubCopy
    let onFilter: (ReactionsPrivacyFilter) -> Void
    let onSort: (ReactionsSort) -> Void
    let onJump: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.layoutDirection) private var layoutDirection

    var body: some View {
        VStack(spacing: BookclubSpace.s1) {
            ReactionsPrivacyControl(
                // Club projections are inherently shared. Keep the filter slot in the stable
                // header geometry, but do not show a stale Yours selection while Club is active.
                selection: scope == .club ? .shared : privacyFilter,
                copy: copy,
                isEnabled: hasPersonalScope && scope == .yours,
                showsDisclosure: scope == .yours,
                onSelect: onFilter
            )
            ReactionsUtilityLayout(
                forceStack: dynamicTypeSize.isAccessibilitySize,
                layoutDirection: layoutDirection
            ) {
                ReactionsSortControl(sort: sort, copy: copy, onSelect: onSort)
                ReactionsJumpControl(
                    label: copy.reactionsJumpToPage,
                    isDisabled: isLoading,
                    onTap: onJump
                )
            }
        }
    }
}
