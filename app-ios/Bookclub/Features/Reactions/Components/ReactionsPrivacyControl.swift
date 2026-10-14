import SwiftUI

/// Audience filter button with its own popover of filter choices.
struct ReactionsPrivacyControl: View {
    let selection: ReactionsPrivacyFilter
    let copy: BookclubCopy
    let isEnabled: Bool
    let showsDisclosure: Bool
    let onSelect: (ReactionsPrivacyFilter) -> Void

    @State private var isShowingPopover = false

    var body: some View {
        Button {
            isShowingPopover = true
        } label: {
            ReactionsUtilityControl(
                icon: selection.symbol,
                title: selection.label(copy: copy),
                showsDisclosure: showsDisclosure
            )
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsFilter)
        .accessibilityValue(selection.label(copy: copy))
        .disabled(!isEnabled)
        .popover(isPresented: $isShowingPopover, attachmentAnchor: .rect(.bounds), arrowEdge: .bottom) {
            VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                ForEach(ReactionsPrivacyFilter.allCases, id: \.self) { filter in
                    Button {
                        onSelect(filter)
                        isShowingPopover = false
                    } label: {
                        Label(filter.label(copy: copy), systemImage: filter.symbol)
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
}

extension ReactionsPrivacyFilter {
    func label(copy: BookclubCopy) -> String {
        switch self {
        case .all: copy.reactionsFilterAll
        case .shared: copy.reactionsFilterShared
        case .private: copy.reactionsFilterPrivate
        }
    }

    var symbol: String {
        switch self {
        case .all: "line.3.horizontal.decrease.circle"
        case .shared: "globe"
        case .private: "lock.fill"
        }
    }
}
