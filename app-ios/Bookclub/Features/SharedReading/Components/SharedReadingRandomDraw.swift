import SwiftUI
import UIKit

struct SharedReadingRandomDraw: View {
    @State private var books: [APIClubBook]
    let copy: BookclubCopy
    let onChoose: (String) -> Void

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var plan: SharedReadingDrawPlan?
    @State private var position: CGFloat = 0
    @State private var revealed = false
    @State private var drawAttempt = 0

    private var winner: APIClubBook? { books.first { $0.id == plan?.winnerID } }

    init(books: [APIClubBook], copy: BookclubCopy, onChoose: @escaping (String) -> Void) {
        _books = State(initialValue: books)
        self.copy = copy
        self.onChoose = onChoose
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            Text(copy.sharedReadingDrawTitle)
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)
                .accessibilityAddTraits(.isHeader)

            if books.isEmpty {
                BookclubNotice(text: copy.sharedReadingNoEligibleBooks, tone: .info)
            } else {
                SharedReadingDrawStage(
                    books: books,
                    plan: plan,
                    position: position,
                    revealed: revealed,
                    allowsMotion: !reduceMotion
                )
                .accessibilityHidden(true)

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    Text(revealed ? copy.sharedReadingDrawWinner : copy.sharedReadingDrawing)
                        .bookclubText(.headlineMd)
                        .foregroundStyle(BookclubColor.onSurface)

                    if revealed, let winner {
                        Text(winner.book.title)
                            .bookclubText(.headlineSm)
                            .foregroundStyle(BookclubColor.primary)
                        Text(winner.book.authors.joined(separator: ", "))
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                        Button { onChoose(winner.id) } label: {
                            Text(copy.sharedReadingUseBook)
                        }
                        .buttonStyle(BookclubButtonStyle())
                        .padding(.top, BookclubSpace.stackSm)
                        .transition(.opacity)
                        Button(copy.sharedReadingReroll, action: reroll)
                            .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
        .task(id: drawAttempt) { await draw() }
        .onChange(of: reduceMotion) { _, _ in drawAttempt += 1 }
        .sensoryFeedback(.success, trigger: revealed) { _, isRevealed in isRevealed }
    }

    private func reroll() {
        guard revealed else { return }
        withAnimation(nil) {
            plan = nil
            position = 0
            revealed = false
            drawAttempt += 1
        }
    }

    @MainActor
    private func draw() async {
        guard !revealed, !books.isEmpty else { return }
        if plan == nil, let chosen = books.randomElement() {
            plan = SharedReadingDrawPlan(bookIDs: books.map(\.id), winnerID: chosen.id)
        }
        guard let plan else { return }

        if !reduceMotion, books.count > 1 {
            do {
                try await Task.sleep(for: .seconds(BookclubMotion.durationDrawEntrance))
                withAnimation(BookclubMotion.draw) { position = CGFloat(plan.landingIndex) }
                try await Task.sleep(for: .seconds(BookclubMotion.durationDraw))
            } catch { return }
        } else {
            position = CGFloat(plan.landingIndex)
        }
        guard !Task.isCancelled else { return }
        withAnimation(reduceMotion ? nil : BookclubMotion.burst) { revealed = true }
        if let winner {
            UIAccessibility.post(notification: .announcement, argument: copy.sharedReadingSelectedBook(winner.book.title))
        }
    }
}
