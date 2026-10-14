import SwiftUI
import UIKit

struct SharedReadingDurationPicker: View {
    @Binding var duration: Int
    let copy: BookclubCopy
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    private var layout: AnyLayout {
        dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(spacing: BookclubSpace.stackSm))
            : AnyLayout(HStackLayout(alignment: .top, spacing: BookclubSpace.s1))
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.gutter) {
            Text(copy.sharedReadingRoundDuration)
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
            layout {
                preset(14, title: copy.sharedReadingPaceQuick)
                preset(30, title: copy.sharedReadingPaceSteady)
                preset(60, title: copy.sharedReadingPaceLeisurely)
            }
            BookclubSelectionSurface {
                Stepper(value: $duration, in: 1...365) {
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(copy.sharedReadingCustomDuration)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                        Text(copy.sharedReadingDays(duration))
                            .bookclubText(.labelBold)
                            .foregroundStyle(BookclubColor.onSurface)
                    }
                }
                .padding(BookclubSpace.gutter)
            }
        }
    }

    private func preset(_ days: Int, title: String) -> some View {
        let selected = duration == days
        return Button {
            withAnimation(reduceMotion ? nil : BookclubMotion.standard) { duration = days }
        } label: {
            BookclubSelectionSurface(
                fill: selected ? BookclubColor.primaryFixed : BookclubColor.surfaceContainerLowest,
                rim: selected ? BookclubColor.primaryTint10 : BookclubColor.surfaceContainerLow
            ) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    HStack(alignment: .firstTextBaseline, spacing: BookclubSpace.micro) {
                        Text(days.formatted()).bookclubText(.headlineLg)
                        Text(copy.sharedReadingDaysUnit).bookclubText(.labelSm)
                    }
                    calendar(days: days)
                    Group {
                        if dynamicTypeSize.isAccessibilitySize {
                            Text(title)
                        } else {
                            Text(title).lineLimit(2, reservesSpace: true)
                        }
                    }
                    .bookclubText(.labelSm)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .fixedSize(horizontal: false, vertical: true)
                    Image(systemName: selected ? "checkmark.circle.fill" : "circle")
                        .bookclubIcon(BookclubIcon.md)
                        .accessibilityHidden(true)
                }
                .foregroundStyle(selected ? BookclubColor.onPrimaryFixedVariant : BookclubColor.onSurface)
                .padding(BookclubSpace.stackSm)
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(copy.sharedReadingDays(days))
        .accessibilityValue(title)
        .accessibilityAddTraits(selected ? .isSelected : [])
    }

    private func calendar(days: Int) -> some View {
        Canvas { context, size in
            let columns = BookclubSelection.calendarColumns
            let rows = BookclubSelection.calendarRows
            let gap = BookclubSelection.calendarGap
            let width = (size.width - CGFloat(columns - 1) * gap) / CGFloat(columns)
            let height = (size.height - CGFloat(rows - 1) * gap) / CGFloat(rows)
            let filledRows = days == 14 ? 1 : days == 30 ? 2 : 4
            for row in 0..<rows {
                for column in 0..<columns {
                    let rect = CGRect(x: CGFloat(column) * (width + gap), y: CGFloat(row) * (height + gap), width: width, height: height)
                    context.fill(
                        Path(roundedRect: rect, cornerRadius: BookclubSelection.calendarDotRadius),
                        with: .color(BookclubColor.primary.opacity(row < filledRows ? 1 : BookclubSelection.quietOpacity))
                    )
                }
            }
        }
        .frame(height: BookclubSelection.calendarHeight)
        .accessibilityHidden(true)
    }
}
