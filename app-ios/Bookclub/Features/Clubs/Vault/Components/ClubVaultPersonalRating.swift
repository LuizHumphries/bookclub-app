import SwiftUI

/// The reader's own star rating for the book. Read-only while a save is in flight.
/// Android counterpart: `ClubVaultPersonalRating`.
struct ClubVaultPersonalRating: View {
    let rating: Double?
    let isSaving: Bool
    let copy: BookclubCopy
    let onChange: (Double?) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            BookclubSectionHeader(title: copy.clubVaultPersonalRatingTitle)
            BookclubRatingStars(
                rating: rating,
                onChange: isSaving ? nil : { value in
                    onChange(value)
                },
                accessibilityLabel: copy.clubVaultPersonalRatingTitle
            )
        }
    }
}
