import SwiftUI

/// Home's entry to the reading goal: progress and pace for this year, or an invitation to
/// set one. Tapping opens the Meta de leitura screen. A failed load says nothing — the
/// screen itself carries the retry.
struct ReadingGoalHomeCard: View {
    let store: ReadingGoalStore
    let copy: BookclubCopy
    let onOpen: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        if store.isInitialLoading {
            BookclubCard {
                HStack(spacing: BookclubSpace.s2) {
                    Circle()
                        .fill(BookclubColor.surfaceContainerHigh)
                        .frame(
                            width: BookclubReadingGoalRingMetric.diameterCompact,
                            height: BookclubReadingGoalRingMetric.diameterCompact
                        )
                    VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                        BookclubSkeletonLine(.headlineSm)
                        BookclubSkeletonLine(.labelSm, width: 150)
                    }
                }
                .padding(.horizontal, BookclubSpace.s2)
                .padding(.vertical, BookclubSpace.stackSm)
            }
            .bookclubSkeleton(label: copy.readingGoalLoading)
        } else if let snapshot = store.currentView {
            card(snapshot)
        }
    }

    private func card(_ snapshot: ReadingGoalSnapshot) -> some View {
        Button(action: onOpen) {
            Group {
                if dynamicTypeSize.isBookclubAccessibilitySize {
                    VStack(alignment: .leading, spacing: BookclubSpace.s2) {
                        ring(snapshot)
                        text(snapshot)
                        chevron
                    }
                } else {
                    HStack(spacing: BookclubSpace.s2) {
                        ring(snapshot)
                        text(snapshot)
                        Spacer(minLength: BookclubSpace.s1)
                        chevron
                    }
                }
            }
            .padding(.horizontal, BookclubSpace.s2)
            .padding(.vertical, BookclubSpace.stackSm)
            .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget, alignment: .leading)
        }
        .buttonStyle(BookclubPressStyle())
        .background(BookclubColor.surfaceContainerLowest)
        .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.card, style: .continuous))
        .bookclubShadow(.level1)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(accessibilityLabel(snapshot))
        .accessibilityAddTraits(.isButton)
        .accessibilityIdentifier("home.reading-goal.card")
    }

    private func ring(_ snapshot: ReadingGoalSnapshot) -> some View {
        ReadingGoalRing(fraction: fraction(snapshot), isCompact: true) {
            Image(systemName: snapshot.hasGoal ? "book.closed" : "plus")
                .bookclubIcon(BookclubIcon.sm)
                .foregroundStyle(BookclubColor.primary)
        }
        .accessibilityHidden(true)
    }

    @ViewBuilder
    private func text(_ snapshot: ReadingGoalSnapshot) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.micro) {
            Text(copy.readingGoalHomeTitle(snapshot.year))
                .bookclubText(.headlineSm)
                .foregroundStyle(BookclubColor.primary)
                .fixedSize(horizontal: false, vertical: true)

            if let target = snapshot.targetBooks {
                Text(copy.readingGoalBooksCount(snapshot.finishedCount, of: target))
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                if snapshot.isReached {
                    Text(copy.readingGoalReached)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                } else if let pace = snapshot.pace {
                    Text(copy.readingGoalPace(difference: pace.difference, expected: pace.expectedBooks))
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .fixedSize(horizontal: false, vertical: true)
                }
            } else {
                Text(copy.readingGoalInvitation(snapshot.year))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

    private var chevron: some View {
        Image(systemName: "chevron.right")
            .bookclubIcon(BookclubIcon.sm)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
    }

    private func fraction(_ snapshot: ReadingGoalSnapshot) -> Double {
        guard let target = snapshot.targetBooks, target > 0 else { return 0 }
        return Double(snapshot.finishedCount) / Double(target)
    }

    private func accessibilityLabel(_ snapshot: ReadingGoalSnapshot) -> String {
        guard let target = snapshot.targetBooks else {
            return "\(copy.readingGoalHomeTitle(snapshot.year)). \(copy.readingGoalInvitation(snapshot.year))"
        }
        return "\(copy.readingGoalHomeTitle(snapshot.year)). "
            + copy.readingGoalSummary(
                finished: snapshot.finishedCount,
                target: target,
                pace: snapshot.pace,
                reached: snapshot.isReached
            )
    }
}
