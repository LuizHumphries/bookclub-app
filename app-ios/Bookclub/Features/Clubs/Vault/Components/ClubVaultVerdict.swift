import SwiftUI

/// The club's number, the club's mood, and how the club got there.
struct ClubVaultVerdict: View {
    let verdicts: ClubVaultVerdicts
    let copy: BookclubCopy

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                if verdicts.count > 0 {
                    HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.stackSm) {
                        BookclubGradeNumeral(value: verdicts.average)

                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Text(copy.clubVaultOutOfFive)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)

                            Text(copy.clubVaultVerdicts(verdicts.count))
                                .bookclubText(.labelBold)
                                .foregroundStyle(BookclubColor.onSurface)
                        }

                        Spacer(minLength: 0)
                    }
                    .accessibilityElement(children: .combine)
                } else {
                    Text(copy.clubVaultUnrated)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }

                // The one line on the screen that is not a fact the reader could have
                // worked out. It is also the whole reason the average is worth showing:
                // a club that agrees and a club that has split are different news.
                Text(copy.clubVaultMood(
                    count: verdicts.count,
                    average: verdicts.average,
                    spread: verdicts.spread
                ))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)

                // One reader is not a distribution.
                if verdicts.count >= 2 {
                    ClubVaultSpread(histogram: verdicts.histogram, copy: copy)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
