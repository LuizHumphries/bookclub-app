import SwiftUI

struct NotificationsGroup: View {
    let copy: BookclubCopy
    @Bindable var model: PushSettingsModel

    @Environment(AppSettings.self) private var settings

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionNotifications) {
            BookclubSettingsRow(
                title: copy.notificationsRow,
                role: .action,
                action: {
                    model.setNotificationsEnabled(
                        !model.notificationsEnabled,
                        language: settings.language
                    )
                }
            ) {
                Toggle(
                    copy.notificationsRow,
                    isOn: Binding(
                        get: { model.notificationsEnabled },
                        set: { model.setNotificationsEnabled($0, language: settings.language) }
                    )
                )
                .labelsHidden()
                .tint(BookclubColor.primary)
                // The settings-row Button owns the whole-row interaction. Keep the
                // switch as visual state only so a tap cannot fire both controls.
                .allowsHitTesting(false)
                .accessibilityHidden(true)
                .disabled(
                    model.isUpdating ||
                        model.isLoading ||
                        model.isSignOutInProgress ||
                        model.engagementSettings == nil
                )
                .accessibilityValue(model.notificationsEnabled ? copy.notificationsOnValue : copy.notificationsOffValue)
            }
            .background(BookclubColor.primaryTint08)
            .accessibilityValue(model.notificationsEnabled ? copy.notificationsOnValue : copy.notificationsOffValue)
            .disabled(
                model.isUpdating ||
                    model.isLoading ||
                    model.isSignOutInProgress ||
                    model.engagementSettings == nil
            )

            BookclubRowDivider()

            NotificationCategoryRow(
                title: copy.streakReminderRow,
                isOn: model.engagementSettings?.streakReminderEnabled ?? false,
                copy: copy,
                notificationsEnabled: model.notificationsEnabled,
                acceptsChange: model.notificationsEnabled && model.engagementSettings != nil,
                interactionReady: categoryInteractionReady,
                opacity: categoryOpacity,
                onChange: { enabled in
                    model.setStreakReminder(enabled, language: settings.language)
                }
            )

            BookclubRowDivider()

            NotificationCategoryRow(
                title: copy.newClubBookNotificationsRow,
                isOn: model.engagementSettings?.newClubBookNotificationsEnabled ?? false,
                copy: copy,
                notificationsEnabled: model.notificationsEnabled,
                acceptsChange: model.notificationsEnabled && model.engagementSettings != nil,
                interactionReady: categoryInteractionReady,
                opacity: categoryOpacity,
                onChange: { enabled in
                    model.setNewClubBookNotifications(enabled, language: settings.language)
                }
            )

            BookclubRowDivider()

            NotificationCategoryRow(
                title: copy.milestoneNotificationsRow,
                isOn: model.engagementSettings?.milestoneNotificationEnabled ?? false,
                copy: copy,
                notificationsEnabled: model.notificationsEnabled,
                acceptsChange: model.notificationsEnabled && model.engagementSettings != nil,
                interactionReady: categoryInteractionReady,
                opacity: categoryOpacity,
                onChange: { enabled in
                    model.setMilestoneNotifications(enabled, language: settings.language)
                }
            )
        }
    }

    private var categoryInteractionReady: Bool {
        model.engagementSettings != nil &&
            !model.isUpdating &&
            !model.isLoading &&
            !model.isSignOutInProgress
    }

    private var categoryOpacity: Double {
        model.notificationsEnabled ? 1 : BookclubEmphasis.notificationCategoriesDisabledOpacity
    }
}
