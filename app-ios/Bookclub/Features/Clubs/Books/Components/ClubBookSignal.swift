import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookSignal: View {
    let text: String
    let systemImage: String
    let tint: Color

    var body: some View {
        Label(text, systemImage: systemImage)
            .bookclubText(.labelSm)
            .foregroundStyle(tint)
            .lineLimit(1)
            .fixedSize(horizontal: true, vertical: false)
    }
}
