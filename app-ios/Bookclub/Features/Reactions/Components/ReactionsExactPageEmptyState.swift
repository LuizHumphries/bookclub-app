import Foundation
import SwiftUI

struct ReactionsExactPageEmptyState: View {
    let copy: BookclubCopy
    let page: Int
    let clear: () -> Void

    var body: some View {
        BookclubEmptyState(
            title: copy.reactionsEmptyTitle,
            message: copy.reactionsNoPage(page),
            glyph: "face.smiling",
            accent: .amber
        ) {
            ReactionsShowAllAction(copy: copy, action: clear)
        }
        .padding(.top, BookclubSpace.pageSection)
    }
}
