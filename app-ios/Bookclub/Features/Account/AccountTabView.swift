import SwiftUI

/// The account tab: who you are, how you get in, how the app looks, and the two ways
/// out.
///
/// Grouped rows rather than a stack of cards — a settings screen is a list of facts and
/// switches, and drawing each one as its own panel makes finding anything harder.
/// Deleting keeps its own group at the bottom, its own colour, and a confirmation that
/// says what disappears before it asks for the password.
struct AccountTabView: View {
    let user: AuthUser?
    var sessionIsMemoryOnly = false
    var onSignOut: () async -> Void = {}
    @Bindable var model: AccountTabViewModel
    var pushSettingsModel: PushSettingsModel?
    let badges: BadgesStore?
    let onOpenBadges: () -> Void
    var legalAccess = LegalAccessConfiguration()
    let canOpenRetrospectiva: Bool
    let canImportLibrary: Bool
    let onOpenRetrospectiva: () -> Void
    let onOpenLibraryImport: () -> Void

    init(
        user: AuthUser?,
        sessionIsMemoryOnly: Bool = false,
        onSignOut: @escaping () async -> Void = {},
        model: AccountTabViewModel,
        pushSettingsModel: PushSettingsModel? = nil,
        badges: BadgesStore? = nil,
        onOpenBadges: @escaping () -> Void = {},
        legalAccess: LegalAccessConfiguration = LegalAccessConfiguration(),
        canOpenRetrospectiva: Bool = false, canImportLibrary: Bool = false,
        onOpenRetrospectiva: @escaping () -> Void = {}, onOpenLibraryImport: @escaping () -> Void = {}
    ) {
        self.user = user
        self.sessionIsMemoryOnly = sessionIsMemoryOnly
        self.onSignOut = onSignOut
        _model = Bindable(wrappedValue: model)
        self.pushSettingsModel = pushSettingsModel
        self.badges = badges
        self.onOpenBadges = onOpenBadges
        self.legalAccess = legalAccess
        self.canOpenRetrospectiva = canOpenRetrospectiva; self.canImportLibrary = canImportLibrary
        self.onOpenRetrospectiva = onOpenRetrospectiva; self.onOpenLibraryImport = onOpenLibraryImport
    }

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .literary) {
            // No "Account" title above this: the tab bar already says where you are,
            // and the answer to "whose account is this" deserves the display slot.
            IdentityHeader(user: user, copy: copy)

            // A session that will not survive the next launch is a fault, not a
            // confirmation — it takes the alert hue rather than the mint one.
            if sessionIsMemoryOnly {
                BookclubNotice(text: copy.sessionNotPersisted, isError: true)
            }

            if let errorMessage = model.errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            ProfileGroup(user: user, copy: copy, model: model, badges: badges, onOpenBadges: onOpenBadges)

            AccountPerksGroup(canOpenRetrospectiva: canOpenRetrospectiva, canImportLibrary: canImportLibrary,
                copy: copy, onOpenRetrospectiva: onOpenRetrospectiva, onOpenLibraryImport: onOpenLibraryImport)

            SecurityGroup(
                copy: copy,
                model: model,
                isEmailVerified: user?.emailVerified == true
            )

            if let pushSettingsModel {
                NotificationsGroup(copy: copy, model: pushSettingsModel)
                if let engagement = pushSettingsModel.engagementSettings {
                    ProtectionsGroup(copy: copy, settings: engagement)
                }
            }

            PreferencesGroup(copy: copy)

            LegalGroup(copy: copy, legalAccess: legalAccess)

            AccountDataExportGroup(
                copy: copy,
                email: user?.email,
                isEmailVerified: user?.emailVerified == true,
                request: model.accountExportRequest,
                isLoading: model.isLoadingAccountExport,
                isRequesting: model.isRequestingAccountExport,
                needsStatusRefresh: model.needsAccountExportStatusRefresh,
                errorMessage: model.accountExportErrorMessage,
                onRequest: { format in model.requestAccountExport(format: format, language: settings.language) },
                onRefreshStatus: { Task { await model.loadAccountExportStatus(language: settings.language) } }
            )

            BookclubSettingsGroup(title: copy.accountSectionDanger) {
                BookclubSettingsRow(
                    title: copy.signOutAction,
                    role: .action,
                    action: {
                        guard !model.isSigningOut else { return }
                        Task { await onSignOut() }
                    },
                    hasTrailingContent: model.isSigningOut
                ) {
                    if model.isSigningOut {
                        ProgressView().tint(BookclubColor.primary)
                    }
                }
                .accessibilityIdentifier("account.sign-out")
                .disabled(model.isSigningOut)

                BookclubRowDivider()

                BookclubSettingsRow(
                    title: copy.deleteAccountAction,
                    note: copy.deleteAccountBody,
                    role: .destructive,
                    action: { model.startDelete() }
                )
                .accessibilityIdentifier("account.delete.open")
            }
        }
        .sheet(isPresented: $model.isConfirmingDelete, onDismiss: { model.cancelDelete() }) {
            DeleteAccountSheet(model: model)
        }
        .sheet(isPresented: $model.isChangingPassword, onDismiss: { model.cancelPasswordChange() }) {
            ChangePasswordSheet(email: user?.email ?? "", model: model)
        }
        .task(id: user?.id) {
            await model.loadAccountExportStatus(language: settings.language)
            if user != nil, let badges { await badges.loadIfNeeded() }
        }
    }
}
