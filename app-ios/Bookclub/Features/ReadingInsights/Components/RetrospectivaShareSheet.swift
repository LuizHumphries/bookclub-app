import SwiftUI
import UIKit
/// iOS-only system adapter; Android uses ACTION_SEND rather than a composed share UI.
struct RetrospectivaShareSheet: UIViewControllerRepresentable {
    let url: URL
    let onFinished: () -> Void
    func makeUIViewController(context: Context) -> UIActivityViewController {
        let controller = UIActivityViewController(activityItems: [url], applicationActivities: nil)
        controller.completionWithItemsHandler = { _, _, _, _ in onFinished() }
        return controller
    }
    func updateUIViewController(_ controller: UIActivityViewController, context: Context) {}
}
