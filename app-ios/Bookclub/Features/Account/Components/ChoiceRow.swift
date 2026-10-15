import SwiftUI

/// A settings row whose value is a choice rather than a fact, so the options sit under
/// the title instead of squeezing onto the trailing edge.
struct ChoiceRow<Options: View>: View {
    let title: String
    var note: String?
    @ViewBuilder let options: () -> Options

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            VStack(alignment: .leading, spacing: BookclubSpace.tightGap) {
                Text(title)
                    .bookclubText(.bodyMd)
                    .fontWeight(.medium)
                    .foregroundStyle(BookclubColor.onSurface)

                if let note {
                    Text(note)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            }

            HStack(alignment: .top, spacing: BookclubSpace.s1) {
                options()
                Spacer(minLength: 0)
            }
        }
        .padding(.horizontal, BookclubSpace.cardPadding)
        .padding(.vertical, BookclubSpace.stackSm)
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
