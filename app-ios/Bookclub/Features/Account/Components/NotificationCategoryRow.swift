import SwiftUI

/// One engagement-category switch row. The caller owns the model; this leaf only
/// renders the value and reports edits, so the guard on the master switch lives in
/// the `set` closure here and the mutation in `onChange`.
struct NotificationCategoryRow: View {
    let title: String
    let isOn: Bool
    let copy: BookclubCopy
    let notificationsEnabled: Bool
    /// Master switch on and engagement settings loaded; edits outside that are dropped.
    let acceptsChange: Bool
    let interactionReady: Bool
    let opacity: Double
    let onChange: (Bool) -> Void

    var body: some View {
        BookclubSettingsRow(
            title: title,
            role: .normal
        ) {
            Toggle(
                title,
                isOn: Binding(
                    get: { isOn },
                    set: { enabled in
                        guard acceptsChange else { return }
                        onChange(enabled)
                    }
                )
            )
            .labelsHidden()
            .tint(BookclubColor.primary)
            .allowsHitTesting(notificationsEnabled && interactionReady)
            .accessibilityRespondsToUserInteraction(notificationsEnabled && interactionReady)
            .disabled(!interactionReady)
            .accessibilityValue(isOn ? copy.notificationsOnValue : copy.notificationsOffValue)
        }
        .opacity(opacity)
    }
}
