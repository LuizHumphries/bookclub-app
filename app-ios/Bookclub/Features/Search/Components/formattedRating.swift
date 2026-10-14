import SwiftUI

func formattedRating(_ rating: BookSearchItem.Rating) -> String {
    rating.value.formatted(.number.precision(.fractionLength(0...1)))
}
