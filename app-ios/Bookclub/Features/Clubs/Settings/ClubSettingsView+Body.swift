import SwiftUI

extension ClubSettingsView {
    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    ClubSettingsNotices(club: club, copy: copy)

                    ClubSettingsFields(
                        copy: copy,
                        isRestricted: club.isRestricted,
                        remoteImage: club.isRestricted || clubImageChanged ? nil : club.image,
                        localImage: clubImage,
                        imageErrorMessage: clubImageErrorMessage,
                        pickedPhoto: $pickedPhoto,
                        name: nameBinding,
                        description: descriptionBinding,
                        nameWasEdited: nameWasEdited,
                        descriptionWasEdited: descriptionWasEdited,
                        nameError: nameError,
                        focus: $focusedField,
                        onRemoveImage: {
                            clubImage = nil
                            clubImageReference = nil
                            clubImageChanged = true
                            clubImageErrorMessage = nil
                        }
                    )

                    ClubSettingsRulesSection(
                        copy: copy,
                        readingMode: $readingMode,
                        sharedReadingDurationDays: $sharedReadingDurationDays,
                        lateJoinPolicy: $lateJoinPolicy,
                        allowsReadingImport: $allowsReadingImport,
                        onShowInfo: { isShowingRulesInfo = true }
                    )

                    if surfaceCapabilities.canManageInvitations {
                        ClubSettingsInvitationsLink(
                            clubID: club.id,
                            service: service,
                            copy: copy,
                            onClubUpdated: onInvitationsClubUpdated
                        )
                    }

                    if let errorMessage {
                        BookclubNotice(text: errorMessage, isError: true)
                    }

                    Button {
                        Task { await save() }
                    } label: {
                        Text(copy.clubSettingsSave)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
                    .disabled(isSaving || !canEditSettings)

                    if surfaceCapabilities.canDeleteClub {
                        ClubSettingsDeleteAction(
                            copy: copy,
                            isEnabled: deletionIsAvailable && !isSaving,
                            onDelete: { isShowingDelete = true }
                        )
                    }
                }
            }
            .navigationTitle(copy.clubSettingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ClubSettingsToolbar(copy: copy, onCancel: { dismiss() })
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
        .onChange(of: club.isRestricted) { _, isRestricted in
            guard isRestricted else { return }
            retireRestrictedFields()
        }
        .modifier(ClubSettingsSheets(
            club: club,
            service: service,
            copy: copy,
            canDelete: deletionIsAvailable,
            isShowingDelete: $isShowingDelete,
            isShowingRulesInfo: $isShowingRulesInfo,
            onDeleted: onDeleted
        ))
        .bookclubSheet([.medium, .large])
    }
}
