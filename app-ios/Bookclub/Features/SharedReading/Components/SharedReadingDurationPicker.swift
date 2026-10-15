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

    private func preset(_ days: Int, title: String) -> some View {
        SharedReadingDurationPreset(
            days: days,
            title: title,
            isSelected: duration == days,
            copy: copy,
            onSelect: { withAnimation(reduceMotion ? nil : BookclubMotion.standard) { duration = days } }
        )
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
}
