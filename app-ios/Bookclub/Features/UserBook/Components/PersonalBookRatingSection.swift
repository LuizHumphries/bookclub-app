import SwiftUI

/// The reader's star rating. `onChange` is nil while the screen is busy, which leaves the
/// stars read-only.
struct PersonalBookRatingSection: View {
    let title: String
    let rating: Double?
    let onChange: ((Double?) -> Void)?

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: title)

            BookclubRatingStars(
                rating: rating,
                onChange: onChange,
                accessibilityLabel: title
            )
        }
    }
}
