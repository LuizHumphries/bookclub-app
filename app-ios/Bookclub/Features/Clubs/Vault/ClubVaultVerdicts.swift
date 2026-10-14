import SwiftUI

/// Where the club landed, counted once.
///
/// The viewer's own rating is folded in: this is the club's number, and the reader is in
/// the club. Halves round to the nearest rung for the rail — a 3.5 is drawn on 4 — while
/// the average keeps them, because that is where the halves show up as anything.
struct ClubVaultVerdicts {
    /// Counts per rung, index 0 for one star through index 4 for five.
    let histogram: [Int]
    let count: Int
    let average: Double
    /// Highest rating minus lowest. Zero means the club agreed, which is news.
    let spread: Double

    init(shared: [APIClubBookShared], viewerRating: Double?) {
        var histogram = [Int](repeating: 0, count: 5)
        var total: Double = 0
        var count = 0
        var lowest = Double.greatestFiniteMagnitude
        var highest = -Double.greatestFiniteMagnitude

        for rating in shared.compactMap(\.rating) + [viewerRating].compactMap({ $0 }) {
            let rung = min(5, max(1, Int(rating.rounded())))
            histogram[rung - 1] += 1
            total += rating
            count += 1
            lowest = min(lowest, rating)
            highest = max(highest, rating)
        }

        self.histogram = histogram
        self.count = count
        average = count == 0 ? 0 : total / Double(count)
        spread = count == 0 ? 0 : highest - lowest
    }
}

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

/// Five bars, one per rung, in the rung's own gold. A club's taste has a shape, and this
/// is the only place in the app that draws it.
private struct ClubVaultSpread: View {
    let histogram: [Int]
    let copy: BookclubCopy

    private var tallest: Int { max(1, histogram.max() ?? 1) }

    var body: some View {
        HStack(alignment: .bottom, spacing: BookclubSpace.s1) {
            ForEach(Array(histogram.enumerated()), id: \.offset) { index, count in
                let star = index + 1

                VStack(spacing: BookclubSpace.s1) {
                    // Bottom-aligned inside a fixed track, so the bars share a floor and
                    // the tallest is always the full height rather than a fraction of a
                    // number the reader cannot see.
                    ZStack(alignment: .bottom) {
                        Color.clear

                        RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                            .fill(
                                count > 0
                                    ? BookclubGrade.style(forStar: star)
                                    : AnyShapeStyle(BookclubColor.surfaceContainerHigh)
                            )
                            .frame(
                                height: count > 0
                                    ? BookclubSpace.s6 * CGFloat(count) / CGFloat(tallest)
                                    : BookclubRadius.ghostBorder
                            )
                    }
                    .frame(height: BookclubSpace.s6)

                    Text(star.formatted())
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .monospacedDigit()
                }
                .frame(maxWidth: .infinity)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(copy.clubVaultStarCount(star, count))
            }
        }
    }
}

/// The viewer's progress stays at the top of the vault, before the club's verdicts.
/// It is the same control as the personal book screen: a mint dial, one page readout,
/// and a single tap target that opens the page sheet. The vault still owns the notes and
/// rating below, so adding this does not move or duplicate any of that club data.
struct ClubVaultProgress: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            BookclubCard(
                padding: BookclubSpace.cardPadding,
                fill: BookclubColor.tertiaryTint10
            ) {
                HStack(spacing: BookclubSpace.gutter) {
                    BookclubReadingDial(
                        page: entry.hasStarted ? entry.currentPage : nil,
                        pageCount: entry.pageCount,
                        label: copy.bookUpdatePrompt,
                        showsPercent: true
                    )

                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.onSurface)
                            .multilineTextAlignment(.leading)
                            .fixedSize(horizontal: false, vertical: true)

                        if entry.hasStarted {
                            Text(copy.homePageOf(entry.currentPage, entry.pageCount))
                                .bookclubText(.bodyMd)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .monospacedDigit()
                                .contentTransition(.numericText(value: Double(entry.currentPage)))
                        }
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)

                    Image(systemName: "chevron.right")
                        .bookclubIcon(BookclubIcon.xs)
                        .foregroundStyle(BookclubColor.tertiary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityHint(copy.bookUpdatePrompt)
    }
}
