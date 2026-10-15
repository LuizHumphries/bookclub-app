import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBooksDrawer<Content: View>: View {
    let title: String
    let closeLabel: String
    @ViewBuilder let content: () -> Content

    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            BookclubPage(
                flow: .form,
                backdrop: .none,
                topPadding: BookclubSpace.s2,
                bottomPadding: BookclubSpace.s3
            ) {
                content()
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button { dismiss() } label: {
                        Image(systemName: "xmark")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                            .contentShape(Rectangle())
                    }
                    .accessibilityLabel(closeLabel)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }
}
