import Foundation
import SwiftUI

struct ReactionGlyph: View {
    let kind: ReactionKind

    private var markColor: Color {
        if case .unknown = kind { return BookclubColor.onSurfaceVariant }
        return kind.accent.ink
    }

    var body: some View {
        Image(systemName: kind.symbolName)
            .bookclubIcon(BookclubIcon.lg)
            .foregroundStyle(markColor)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphMark, height: BookclubReactionsPageMetric.reactionGlyphMark)
            .frame(width: BookclubReactionsPageMetric.reactionGlyphBox, height: BookclubReactionsPageMetric.reactionGlyphBox)
            .accessibilityHidden(true)
    }
}
