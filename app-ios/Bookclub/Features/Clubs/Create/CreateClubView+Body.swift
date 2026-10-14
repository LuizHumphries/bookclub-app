import SwiftUI

extension CreateClubView {
    var body: some View {
        BookclubPage(flow: .form, backdrop: .none) {
            ClubCreateHeader(copy: copy)

            ClubImagePicker(
                copy: copy,
                selectedItem: $pickedPhoto,
                localImage: clubImage,
                remoteImage: nil,
                errorMessage: clubImageErrorMessage,
                onRemove: {
                    clubImage = nil
                    clubImageReference = nil
                    clubImageErrorMessage = nil
                }
            )

            ClubCreateFields(
                copy: copy,
                name: $name,
                description: $description,
                nameError: nameError,
                focus: $focusedField
            )

            ClubCreateRulesSection(
                copy: copy,
                readingMode: $readingMode,
                sharedReadingDurationDays: $sharedReadingDurationDays,
                lateJoinPolicy: $lateJoinPolicy,
                allowsReadingImport: $allowsReadingImport,
                onShowInfo: { isShowingRulesInfo = true }
            )

            if let errorMessage {
                BookclubNotice(text: errorMessage, isError: true)
            }

            Button {
                Task { await save() }
            } label: {
                Text(copy.clubCreateSubmit)
            }
            .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
            .accessibilityIdentifier("club.create.submit")
            .disabled(isSaving)
        }
        .navigationTitle(copy.clubCreateTitle)
        .navigationBarTitleDisplayMode(.inline)
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
    }
}
