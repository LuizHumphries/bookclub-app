import SwiftUI

struct AccountDataExportGroup: View {
    let copy: BookclubCopy
    let email: String?
    let isEmailVerified: Bool
    let request: AccountExportRequest?
    let isLoading: Bool
    let isRequesting: Bool
    let needsStatusRefresh: Bool
    let errorMessage: String?
    let onRequest: (String) -> Void
    let onRefreshStatus: () -> Void

    @State private var isChoosingFormat = false
    @State private var cooldownClock = Date()

    private var cooldownTaskID: String? {
        guard let request else { return nil }
        return "\(request.id):\(request.nextAllowedAt)"
    }

    private var cooldownDate: Date? {
        guard let date = request?.nextAllowedDate, date > cooldownClock else { return nil }
        return date
    }

    private var requiresStatusRefresh: Bool {
        needsStatusRefresh || (request.map {
            $0.status == "processing" || !["sent", "failed", "delivery_unknown"].contains($0.status)
        } ?? false)
    }

    private var isBusy: Bool {
        isLoading || isRequesting || request?.status == "processing"
    }

    private var rowNote: String {
        isEmailVerified
            ? copy.accountExportDeliveryNote(email: email ?? "")
            : copy.accountExportVerificationRequired
    }

    var body: some View {
        BookclubSettingsGroup(title: copy.accountSectionData) {
            BookclubSettingsRow(
                title: copy.accountExportRow,
                note: rowNote,
                role: isEmailVerified && cooldownDate == nil && !isBusy && !requiresStatusRefresh ? .action : .disabled,
                action: isEmailVerified && cooldownDate == nil && !isBusy && !requiresStatusRefresh ? { isChoosingFormat = true } : nil,
                hasTrailingContent: true
            ) {
                if isBusy {
                    ProgressView().tint(BookclubColor.primary)
                        .accessibilityLabel(isLoading ? copy.accountExportLoading : copy.accountExportPending)
                        .accessibilityIdentifier("account.data-export.progress")
                } else if cooldownDate != nil {
                    Image(systemName: "clock")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityIdentifier("account.data-export.cooldown")
                        .accessibilityHidden(true)
                } else {
                    Image(systemName: "chevron.down")
                        .bookclubIcon(BookclubIcon.sm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .accessibilityHidden(true)
                }
            }
            .accessibilityIdentifier("account.data-export.open")

            if let message = statusMessage {
                BookclubRowDivider()
                BookclubNotice(
                    text: message,
                    tone: noticeTone,
                    leading: .automatic
                )
                .padding(.horizontal, BookclubSpace.cardPadding)
                .padding(.vertical, BookclubSpace.stackSm)
                .accessibilityIdentifier("account.data-export.status")
            }
            if let errorMessage {
                BookclubRowDivider()
                BookclubNotice(text: errorMessage, tone: .error)
                    .padding(.horizontal, BookclubSpace.cardPadding)
                    .padding(.vertical, BookclubSpace.stackSm)
                    .accessibilityIdentifier("account.data-export.error")
            }
            if requiresStatusRefresh {
                BookclubRowDivider()
                BookclubSettingsRow(
                    title: copy.accountExportRefreshStatus,
                    role: .action,
                    action: onRefreshStatus,
                    hasTrailingContent: true
                ) {
                    if isLoading {
                        ProgressView().tint(BookclubColor.primary)
                    } else {
                        Image(systemName: "arrow.clockwise")
                            .bookclubIcon(BookclubIcon.sm)
                            .foregroundStyle(BookclubColor.primary)
                            .accessibilityHidden(true)
                    }
                }
                .accessibilityIdentifier("account.data-export.refresh")
                .disabled(isLoading || isRequesting)
            }
        }
        .confirmationDialog(
            copy.accountExportChooseFormatTitle,
            isPresented: $isChoosingFormat,
            titleVisibility: .visible
        ) {
            Button(copy.accountExportCSV) { onRequest("csv") }
                .accessibilityIdentifier("account.data-export.csv")
            Button(copy.accountExportJSON) { onRequest("json") }
                .accessibilityIdentifier("account.data-export.json")
            Button(copy.cancelAction, role: .cancel) {}
        } message: {
            Text(copy.accountExportFormatMessage)
        }
        .task(id: cooldownTaskID) {
            cooldownClock = Date()
            guard let deadline = request?.nextAllowedDate else { return }
            let remaining = deadline.timeIntervalSinceNow
            guard remaining > 0 else { return }
            do {
                try await Task.sleep(for: .seconds(remaining))
            } catch {
                return
            }
            guard !Task.isCancelled else { return }
            cooldownClock = Date()
        }
    }

    private var statusMessage: String? {
        if let request {
            let base: String
            switch request.status {
            case "processing": base = copy.accountExportPending
            case "sent": base = copy.accountExportSent
            case "failed":
                switch request.failureCode {
                case "export_too_large": base = copy.accountExportTooLarge
                case "daily_capacity_reached": base = copy.accountExportDailyCapacityReached
                default: base = copy.accountExportFailed
                }
            case "delivery_unknown": base = copy.accountExportDeliveryUnknown
            default: base = copy.accountExportStatusUnavailable
            }
            guard let cooldownDate else { return base }
            return "\(base)\n\n\(copy.accountExportCooldownPrefix)\(formattedDate(cooldownDate))."
        }
        if isLoading { return copy.accountExportLoading }
        return nil
    }

    private var noticeTone: BookclubNoticeTone {
        switch request?.status {
        case "sent": .success
        case "failed": .error
        default: .info
        }
    }

    private func formattedDate(_ date: Date) -> String {
        let formatter = DateFormatter()
        formatter.locale = copy.language == .portugueseBR ? Locale(identifier: "pt_BR") : Locale(identifier: "en_US")
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }
}
