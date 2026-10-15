import SwiftUI

/// The vector day marker; the dark variant is chosen from the resolved colour scheme.
struct ReadingVolumeMarkerImage: View {
    let marker: BookclubReadingVolumeMarker
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Image(colorScheme == .dark ? marker.darkAssetName : marker.lightAssetName)
            .resizable()
            .scaledToFit()
            .frame(width: BookclubReadingVolumeMarker.sizePoints, height: BookclubReadingVolumeMarker.sizePoints)
            .accessibilityHidden(true)
    }
}
