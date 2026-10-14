import SwiftUI

/// Every move the actions menu can offer. The host decides which apply to the current
/// status because the server rejects the rest.
enum BookMenuAction: Hashable {
    case transition(ReadingTransition)
    case readAgain
    case didNotFinish
    case startAgain
}

/// One menu row, already localized.
struct PersonalBookMenuItem: Identifiable {
    let action: BookMenuAction
    let label: String
    let symbol: String

    var id: BookMenuAction { action }
}

/// The ellipsis menu: the status moves, then Remove. While work is in flight the glyph
/// gives way to a spinner.
struct PersonalBookMenu: View {
    let items: [PersonalBookMenuItem]
    let isWorking: Bool
    let moreLabel: String
    let removeLabel: String
    let onAction: (BookMenuAction) -> Void
    let onRemove: () -> Void

    var body: some View {
        Menu {
            ForEach(items, id: \.action) { item in
                Button {
                    onAction(item.action)
                } label: {
                    Label(item.label, systemImage: item.symbol)
                }
            }

            Divider()

            Button(removeLabel, systemImage: "trash", role: .destructive, action: onRemove)
        } label: {
            Image(systemName: "ellipsis")
                .bookclubIcon(BookclubIcon.sm)
                .foregroundStyle(BookclubColor.onSurface)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                .contentShape(Rectangle())
                .opacity(isWorking ? 0 : 1)
                .overlay {
                    if isWorking {
                        ProgressView()
                            .tint(BookclubColor.primary)
                    }
                }
                .animation(BookclubMotion.standard, value: isWorking)
        }
        .menuOrder(.fixed)
        .disabled(isWorking)
        .accessibilityLabel(moreLabel)
    }
}
