import Foundation
import SwiftUI

struct SharedReadingHeader: View {
    let title: String
    let subtitle: String

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(title)
                .bookclubText(.headlineMd)
                .foregroundStyle(BookclubColor.onSurface)
            Text(subtitle)
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}
