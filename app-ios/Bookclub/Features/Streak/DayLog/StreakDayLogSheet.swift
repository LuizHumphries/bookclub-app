import Foundation
import Observation
import SwiftUI

/// Bottom sheet opened by tapping a day of the Home streak calendar.
struct StreakDayLogSheet: View {
    @State private var model: StreakDayLogModel
    let copy: BookclubCopy
    let dateLabel: String
    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    init(model: StreakDayLogModel, copy: BookclubCopy, dateLabel: String) {
        _model = State(initialValue: model)
        self.copy = copy
        self.dateLabel = dateLabel
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.streakDayLogTitle(date: dateLabel))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .accessibilityAddTraits(.isHeader)
                if model.books.isEmpty {
                    Text(copy.streakDayLogNoBooks)
                        .bookclubText(.bodyMd)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityIdentifier("home.streak.daylog.empty")
                } else if model.isFinished {
                    resultBlock
                } else {
                    form.disabled(model.isSaving)
                }
            }
            .padding(BookclubSpace.containerMargin)
        }
        .scrollBounceBehavior(.basedOnSize)
        .safeAreaInset(edge: .bottom, spacing: 0) { actionBar }
        .bookclubSheet([.large])
        .interactiveDismissDisabled(model.phase == .saving)
        .accessibilityIdentifier("home.streak.daylog.sheet")
    }

    /// The primary action stays pinned below the scrolling form so it is never
    /// pushed off screen by the keyboard, a note, or a long book list.
    @ViewBuilder
    private var actionBar: some View {
        if model.books.isEmpty {
            EmptyView()
        } else {
            Group {
                if model.isFinished {
                    Button(copy.doneAction) { dismiss() }
                        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true))
                        .accessibilityIdentifier("home.streak.daylog.done")
                } else {
                    Button(copy.streakDayLogConfirm) {
                        Task { await model.confirm() }
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: model.phase == .saving))
                    .disabled(!model.canConfirm)
                    .accessibilityIdentifier("home.streak.daylog.confirm")
                }
            }
            .padding(.horizontal, BookclubSpace.containerMargin)
            .padding(.vertical, BookclubSpace.s1)
            .background(BookclubColor.surface)
        }
    }

    @ViewBuilder
    private var form: some View {
        if model.kind == .catchUp {
            note(copy.streakDayLogCatchUpNote)
        } else if model.kind == .tooOld {
            note(copy.streakDayLogTooOldNote)
        }
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(copy.streakDayLogBookLabel)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            ForEach(model.books) { book in
                StreakDayLogBookRow(book: book, isSelected: book.id == model.selectedBookID) {
                    model.select(book.id)
                }
            }
        }
        if let book = model.selectedBook {
            Text(copy.streakDayLogCurrent(page: book.currentPage, total: book.pageCount))
                .bookclubText(.labelSm)
                .monospacedDigit()
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .accessibilityIdentifier("home.streak.daylog.current")
            StreakDayLogPagesStepper(
                copy: copy,
                book: book,
                input: $model.input,
                errorText: errorText(for: model.visibleError)
            )
            if let page = model.validation.page {
                StreakDayLogPreviewCard(copy: copy, from: book.currentPage, to: page)
            }
        }
        if model.phase == .failed {
            BookclubNotice(text: copy.bookUpdateFailed, tone: .error)
                .accessibilityIdentifier("home.streak.daylog.error")
        }
    }

    private var resultBlock: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            if case let .done(reason) = model.phase {
                BookclubNotice(
                    text: copy.streakDayLogResult(reason),
                    tone: reason == .noAdvancement ? .info : .success
                )
                .accessibilityIdentifier("home.streak.daylog.result")
            }
        }
    }

    private func note(_ text: String) -> some View {
        Text(text)
            .bookclubText(.bodyMd)
            .foregroundStyle(BookclubColor.onSurfaceVariant)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityIdentifier("home.streak.daylog.note")
    }

    private func errorText(for validation: StreakDayLogValidation?) -> String? {
        switch validation {
        case let .notHigher(current): copy.streakDayLogErrorNotHigher(current: current)
        case let .tooHigh(total): copy.streakDayLogErrorTooHigh(total: total)
        case .invalid: copy.streakDayLogErrorNotHigher(current: model.selectedBook?.currentPage ?? 0)
        default: nil
        }
    }

}
