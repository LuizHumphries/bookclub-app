import SwiftUI

/// The year's goal as plain facts: the ring, "N of T books", and one pace sentence. A
/// reached goal says so calmly and stops there — no award, no countdown.
struct ReadingGoalSummaryCard: View {
    let snapshot: ReadingGoalSnapshot
    let isEditable: Bool
    let copy: BookclubCopy
    let onEdit: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        BookclubCard(padding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                if let target = snapshot.targetBooks {
                    goalContent(target: target)
                } else {
                    noGoalContent
                }

                if isEditable {
                    Button(snapshot.hasGoal ? copy.readingGoalEditAction : copy.readingGoalSetAction, action: onEdit)
                        .buttonStyle(BookclubButtonStyle(variant: snapshot.hasGoal ? .tonal : .solid, size: .md))
                        .accessibilityIdentifier("reading-goal.edit")
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }

    @ViewBuilder
    private func goalContent(target: Int) -> some View {
        let fraction = target > 0 ? Double(snapshot.finishedCount) / Double(target) : 0
        let ring = ReadingGoalRing(fraction: fraction) {
            VStack(spacing: 0) {
                Text("\(snapshot.finishedCount)")
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.primary)
                Text(String(target))
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
        }
        let facts = VStack(alignment: .leading, spacing: BookclubSpace.micro) {
            Text(copy.readingGoalBooksCount(snapshot.finishedCount, of: target))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.onSurface)
                .fixedSize(horizontal: false, vertical: true)
            if snapshot.isReached {
                Text(copy.readingGoalReached)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.primary)
                    .accessibilityIdentifier("reading-goal.reached")
                Text(copy.readingGoalReachedBody(books: snapshot.finishedCount, year: snapshot.year))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            } else if let pace = snapshot.pace {
                Text(copy.readingGoalPace(difference: pace.difference, expected: pace.expectedBooks))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityIdentifier("reading-goal.pace")
            }
        }

        Group {
            if dynamicTypeSize.isBookclubAccessibilitySize {
                VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                    ring
                    facts
                }
            } else {
                HStack(spacing: BookclubSpace.s3) {
                    ring
                    facts
                    Spacer(minLength: 0)
                }
            }
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(
            copy.readingGoalSummary(
                finished: snapshot.finishedCount,
                target: target,
                pace: snapshot.pace,
                reached: snapshot.isReached
            )
            + (snapshot.isReached ? ". \(copy.readingGoalReached)" : "")
        )
    }

    @ViewBuilder
    private var noGoalContent: some View {
        Text(isEditable ? copy.readingGoalInvitation(snapshot.year) : copy.readingGoalNoGoal(snapshot.year))
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurface)
            .fixedSize(horizontal: false, vertical: true)
        if !isEditable {
            Text(copy.readingGoalReadOnly(snapshot.year))
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .fixedSize(horizontal: false, vertical: true)
        }
    }
}
