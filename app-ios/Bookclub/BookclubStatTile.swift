import SwiftUI

/// A number over its label. With an `action` it is one button whose VoiceOver name is the
/// label and the value together; without one it is plain text and carries no button trait.
struct BookclubStatTile: View {
    let value: Int
    let label: String
    var ink: Color = BookclubColor.onSurface
    var hint: String?
    var accessibilityID: String?
    var action: (() -> Void)?

    var body: some View {
        if let action {
            Button(action: action) { content }
                .buttonStyle(BookclubPressStyle(scale: BookclubStatCardMetric.pressScale))
                .accessibilityLabel(spokenLabel)
                .accessibilityHint(hint ?? "")
                .accessibilityIdentifier(accessibilityID ?? "")
        } else {
            content
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(spokenLabel)
                .accessibilityIdentifier(accessibilityID ?? "")
        }
    }

    private var spokenLabel: String { "\(label), \(value.formatted())" }

    private var content: some View {
        VStack(alignment: .center, spacing: BookclubStatCardMetric.valueLabelGap) {
            Text(value.formatted())
                .bookclubText(.headlineMd)
                .foregroundStyle(ink)
                .monospacedDigit()
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .contentTransition(.numericText(value: Double(value)))

            Text(label)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .multilineTextAlignment(.center)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, minHeight: BookclubStatCardMetric.minimumTarget, alignment: .center)
        .contentShape(Rectangle())
    }
}

/// Four tiles in a row, reflowing to two columns at accessibility Dynamic Type sizes.
struct BookclubStatStrip<Tiles: View>: View {
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @ViewBuilder let tiles: Tiles

    var body: some View {
        if dynamicTypeSize.isBookclubAccessibilitySize {
            LazyVGrid(
                columns: [
                    GridItem(.flexible(), spacing: BookclubStatCardMetric.reflowGap),
                    GridItem(.flexible())
                ],
                alignment: .center,
                spacing: BookclubStatCardMetric.reflowGap
            ) {
                tiles
            }
        } else {
            HStack(alignment: .top, spacing: BookclubStatCardMetric.stripGap) {
                tiles
            }
            .frame(maxWidth: .infinity)
        }
    }
}
