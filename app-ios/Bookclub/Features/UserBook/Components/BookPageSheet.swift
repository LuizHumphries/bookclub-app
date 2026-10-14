import SwiftUI

// MARK: - Page sheet

/// Where the page actually gets set. A number the size of a headline, a track wide
/// enough to drag with a thumb, and bounded chapter-sized jumps that remain useful at
/// both ends of the book.
///
/// Home presents this too: updating a page is the one thing worth doing without first
/// going somewhere to do it.
struct BookPageSheet: View {
    let entry: LibraryBook
    let copy: BookclubCopy
    let onSave: (Int, Bool, PartialDate?) async -> Bool

    @Environment(\.dismiss) private var dismiss
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var page: Double
    @State private var readAt: PartialDate? = PartialDate.today()
    @State private var isSaving = false

    init(entry: LibraryBook, copy: BookclubCopy, onSave: @escaping (Int, Bool, PartialDate?) async -> Bool) {
        self.entry = entry
        self.copy = copy
        self.onSave = onSave
        _page = State(initialValue: Double(entry.currentPage))
    }

    private var pageCount: Double { Double(max(entry.pageCount, 1)) }
    private var current: Int { Int(page.rounded()) }
    private var fraction: Double { min(1, max(0, page / pageCount)) }
    private var savesAtLastPage: Bool {
        !entry.isFinished && current >= entry.pageCount
    }

    var body: some View {
        ScrollView {
            content
        }
        .scrollBounceBehavior(.basedOnSize)
        .background(BookclubColor.surface)
    }

    private var content: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: 2) {
                Text(entry.hasStarted ? copy.bookUpdatePrompt : copy.bookStartPrompt)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(entry.title)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .lineLimit(1)
            }

            HStack {
                HStack(alignment: .lastTextBaseline, spacing: BookclubSpace.s1) {
                    Text(current.formatted())
                        .bookclubText(.displayLg)
                        .monospacedDigit()
                        .contentTransition(.numericText(value: page))
                        .foregroundStyle(BookclubColor.onSurface)

                    Text("/ \(entry.pageCount.formatted())")
                        .bookclubText(.bodyMd)
                        .monospacedDigit()
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                .animation(reduceMotion ? nil : BookclubMotion.spring, value: current)
                .accessibilityElement(children: .combine)
                .accessibilityLabel(copy.bookPageField(entry.pageCount))
                .accessibilityValue(current.formatted())
                .accessibilityIdentifier("reading.progress.value")

                Spacer(minLength: 0)

                Button(copy.bookFinishAction) {
                    save(page: entry.pageCount, finishing: true)
                }
                .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: false))
                .frame(minHeight: BookclubSpace.tapTarget)
                .disabled(entry.isFinished || isSaving)
            }

            Slider(value: $page, in: 0...pageCount, step: 1)
                .tint(BookclubColor.tertiary)
                .sensoryFeedback(.selection, trigger: current)
                .disabled(isSaving)

            HStack(spacing: BookclubSpace.pageJumpGap) {
                ForEach(bookPageJumpOffsets, id: \.self) { jump in
                    Button(jump > 0 ? "+\(jump)" : "\(jump)") {
                        page = Double(clampedBookPage(from: current, by: jump, maximum: Int(pageCount)))
                    }
                    .buttonStyle(
                        BookclubButtonStyle(
                            variant: .ghost,
                            size: .sm,
                            fullWidth: true,
                            accent: jump > 0 ? BookclubColor.tertiary : BookclubColor.error
                        )
                    )
                    .frame(maxWidth: .infinity, minHeight: BookclubSpace.tapTarget)
                    .disabled(isSaving)
                }
            }

            BookclubPartialDatePicker(
                title: copy.bookPageReadDateLabel,
                unknownLabel: copy.partialDateReadingDateUnknown,
                copy: copy,
                identifier: "reading.progress.read-date",
                value: $readAt
            )
            .disabled(isSaving)

            Button(copy.bookSavePage) {
                save(page: current, finishing: savesAtLastPage)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, fullWidth: true, isLoading: isSaving))
            .accessibilityIdentifier("reading.progress.save")
            .disabled(isSaving)
        }
        .padding(BookclubSpace.containerMargin)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
    }

    private func save(page target: Int, finishing: Bool) {
        guard !isSaving else { return }
        isSaving = true

        Task {
            let didSave = await onSave(target, finishing, readAt)
            isSaving = false
            if didSave {
                dismiss()
            }
        }
    }
}

let bookPageJumpOffsets = [-10, -5, -1, 1, 5, 10]

func clampedBookPage(from page: Int, by jump: Int, maximum: Int) -> Int {
    min(max(page + jump, 0), max(maximum, 0))
}
