import Foundation
import SwiftUI

struct ReactionsShowAllAction: View {
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(copy.reactionsShowAll, action: action)
            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
    }
}
