import SwiftUI
import UIKit

extension View {
    /// Reserves room for the tab bar without letting it slide away with a push.
    func bookclubTabBarInset(_ height: CGFloat) -> some View {
        safeAreaInset(edge: .bottom, spacing: 0) {
            Color.clear.frame(height: height)
        }
    }
}
