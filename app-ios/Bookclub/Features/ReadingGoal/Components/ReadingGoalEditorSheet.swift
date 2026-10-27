import SwiftUI

/// Sets, changes or removes one year's goal. The number is the only input: a field and a
/// stepper that agree, bounded to the API's 1…500. Removing the goal is its own action.
struct ReadingGoalEditorSheet: View {
    let year: Int
    let initialTarget: Int?
    let isSaving: Bool
    let saveFailed: Bool
    let copy: BookclubCopy
    let onSave: (Int) -> Void
    let onRemove: () -> Void
    let onCancel: () -> Void

    @State private var text: String
    @State private var contentHeight: CGFloat = BookclubSheetMetric.formMinimumHeight
    @FocusState private var isFieldFocused: Bool

    static let range = 1...500

    init(
        year: Int,
        initialTarget: Int?,
        isSaving: Bool,
        saveFailed: Bool,
        copy: BookclubCopy,
        onSave: @escaping (Int) -> Void,
        onRemove: @escaping () -> Void,
        onCancel: @escaping () -> Void
    ) {
        self.year = year
        self.initialTarget = initialTarget
        self.isSaving = isSaving
        self.saveFailed = saveFailed
        self.copy = copy
        self.onSave = onSave
        self.onRemove = onRemove
        self.onCancel = onCancel
        _text = State(initialValue: initialTarget.map(String.init) ?? "")
    }

    private var value: Int? {
        guard let number = Int(text.trimmingCharacters(in: .whitespaces)),
              Self.range.contains(number) else { return nil }
        return number
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
            VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
                Text(copy.readingGoalEditorTitle(year))
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                Text(copy.readingGoalEditorHint(year))
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }

            HStack(alignment: .bottom, spacing: BookclubSpace.s1) {
                BookclubField(
                    label: copy.readingGoalBooksField,
                    placeholder: "12",
                    text: $text,
                    inputAccessibilityIdentifier: "reading-goal.editor.field",
                    keyboardType: .numberPad,
                    submitLabel: .done
                )

                Stepper(
                    copy.readingGoalBooksField,
                    value: Binding(
                        get: { value ?? min(initialTarget ?? 12, Self.range.upperBound) },
                        set: { text = String($0) }
                    ),
                    in: Self.range
                )
                .labelsHidden()
                .frame(minHeight: BookclubSpace.tapTarget)
            }

            if saveFailed {
                BookclubNotice(text: copy.readingGoalSaveFailed, isError: true)
            }

            BookclubActionGroup {
                Button(copy.readingGoalSaveAction) {
                    if let value { onSave(value) }
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md))
                .disabled(value == nil || isSaving)
                .accessibilityIdentifier("reading-goal.editor.save")

                if initialTarget != nil {
                    Button(copy.readingGoalRemoveAction, action: onRemove)
                        .buttonStyle(BookclubButtonStyle(variant: .danger, size: .md))
                        .disabled(isSaving)
                        .accessibilityIdentifier("reading-goal.editor.remove")
                }

                Button(copy.cancelAction, action: onCancel)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
        }
        .padding(.horizontal, BookclubSpace.pageHorizontalInset)
        .padding(.top, BookclubSpace.stackLg)
        .padding(.bottom, BookclubSpace.stackMd)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(key: ReadingGoalEditorHeightKey.self, value: proxy.size.height)
            }
        }
        .onPreferenceChange(ReadingGoalEditorHeightKey.self) { height in
            guard height > 0 else { return }
            contentHeight = height
        }
        .bookclubContentSizedSheet(
            contentHeight: contentHeight,
            minimumHeight: BookclubSheetMetric.formMinimumHeight
        )
    }
}

struct ReadingGoalEditorHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}
