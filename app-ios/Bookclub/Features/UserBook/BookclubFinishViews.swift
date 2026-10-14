import SwiftUI

struct BookclubCompletionStats: Equatable {
    let pagesRead: Int
    let durationDays: Int?
    let dayStreak: Int?

    init(pagesRead: Int, durationDays: Int?, dayStreak: Int? = nil) {
        self.pagesRead = max(0, pagesRead)
        self.durationDays = durationDays
        self.dayStreak = dayStreak
    }

    init(entry: LibraryBook, dayStreak: Int? = nil) {
        pagesRead = max(0, entry.currentPage)
        if let duration = entry.record?.elapsedDuration {
            durationDays = max(1, Int(duration / (24 * 60 * 60)))
        } else {
            durationDays = nil
        }
        self.dayStreak = dayStreak
    }
}

/// A small finish moment, kept native so it feels like part of the reading room rather
/// than a detached effect. The card is the result; the short burst simply gives the state
/// change a visible beginning and end.
struct BookclubFinishCelebration: View {
    let copy: BookclubCopy
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isCardVisible = false

    var body: some View {
        ZStack {
            Rectangle()
                .fill(BookclubColor.onSurface.opacity(0.12))
                .ignoresSafeArea()

            BookclubFinishCard(copy: copy, stats: stats, onDismiss: onDismiss)
                .frame(maxWidth: BookclubSpace.completionCardWidth)
                .padding(.horizontal, BookclubSpace.containerMargin)
                .overlay(alignment: .top) {
                    BookclubCompletionBurst()
                        .frame(height: BookclubSpace.s6)
                        .padding(.top, BookclubSpace.s2)
                }
                .scaleEffect(isCardVisible ? 1 : BookclubMotion.pressScale)
                .opacity(isCardVisible ? 1 : 0)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear {
            guard !isCardVisible else { return }

            if reduceMotion {
                isCardVisible = true
            } else {
                withAnimation(BookclubMotion.expressive) {
                    isCardVisible = true
                }
            }
        }
    }
}

struct BookclubFinishCard: View {
    let copy: BookclubCopy
    let stats: BookclubCompletionStats?
    let onDismiss: () -> Void

    init(
        copy: BookclubCopy,
        stats: BookclubCompletionStats? = nil,
        onDismiss: @escaping () -> Void
    ) {
        self.copy = copy
        self.stats = stats
        self.onDismiss = onDismiss
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPaddingLg) {
            VStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubSpace.s5)
                    .foregroundStyle(BookclubColor.tertiary)
                    .accessibilityHidden(true)

                Text(copy.bookCelebrationTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .multilineTextAlignment(.center)

                Text(copy.bookCelebrationBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .multilineTextAlignment(.center)

                if let stats {
                    BookclubCompletionStatsRow(stats: stats, copy: copy)
                }

                Button(copy.bookCelebrationDone, action: onDismiss)
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                    .padding(.top, BookclubSpace.s1)
            }
            .frame(maxWidth: .infinity)
        }
    }
}

private struct BookclubCompletionStatsRow: View {
    let stats: BookclubCompletionStats
    let copy: BookclubCopy

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            BookclubStatTile(
                value: stats.pagesRead,
                label: copy.bookCompletionPages,
                ink: BookclubColor.tertiary
            )
            if let durationDays = stats.durationDays {
                BookclubStatTile(value: durationDays, label: copy.bookCompletionDays)
            }
            if let dayStreak = stats.dayStreak {
                BookclubStatTile(value: dayStreak, label: copy.bookCompletionStreak)
            }
        }
        .frame(maxWidth: .infinity)
        .padding(.top, BookclubSpace.s3)
    }
}
