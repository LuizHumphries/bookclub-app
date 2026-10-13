import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit


struct ClubReadingSetupSheet: View {
    let clubID: String
    let book: APIClubBook
    let service: ClubService
    let bookSearchService: BookSearchService
    let store: LibraryStore
    let copy: BookclubCopy
    let canStartReading: Bool
    let allowsReadingImport: Bool
    let onStarted: (APIClubReading) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isSaving = false
    @State private var errorMessage: String?

    private var currentBook: LibraryBook? {
        store.books.first {
            $0.book.id == book.book.id ||
                ($0.book.externalId != nil && $0.book.externalId == book.book.externalId)
        }
    }

    /// Existing passes are eligible only when the Club permits imports. Keep the
    /// current pass and terminal history together, deduplicate by record identity,
    /// and sort by server activity so a reader can choose the exact pass to join.
    private var importRecords: [APIReadingRecord] {
        guard allowsReadingImport, let currentBook else { return [] }
        var seen = Set<String>()
        return ([currentBook.record].compactMap { $0 } + currentBook.history)
            .filter { [.reading, .paused, .completed].contains($0.status) }
            .filter { seen.insert($0.id).inserted }
            .sorted {
                (APITimestamp.parse($0.updatedAt) ?? .distantPast)
                    > (APITimestamp.parse($1.updatedAt) ?? .distantPast)
            }
    }

    private func importStatusLabel(_ status: ReadingStatus) -> String {
        switch status {
        case .reading: copy.bookStatusReading
        case .paused: copy.bookStatusPaused
        case .completed: copy.clubReadingFinished
        case .abandoned, .unknown: copy.clubReadingUnavailable
        }
    }

    private func formattedImportDate(_ value: String) -> String {
        guard let date = APITimestamp.parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = copy.language.locale
        formatter.dateStyle = .medium
        formatter.timeStyle = .short
        return formatter.string(from: date)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                if !canStartReading {
                    BookclubNotice(text: copy.clubClosedNotice, tone: .info)
                }

                HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                    BookclubCover(title: book.book.title, url: book.book.coverURL, size: .lg)

                    VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                        Text(book.book.title)
                            .bookclubText(.headlineMd)
                            .foregroundStyle(BookclubColor.onSurface)

                        Text(book.book.authorLine)
                            .bookclubText(.bodyMd)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                            .lineLimit(2)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                Text(importRecords.isEmpty
                    ? copy.clubReadingSetupFreshSubtitle
                    : copy.clubReadingSetupImportSubtitle)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                if canStartReading {
                    Button {
                        Task { await start(selection: .startNew, readingRecordID: nil) }
                    } label: {
                        Text(copy.clubStartFresh)
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                    .disabled(isSaving)

                    if !importRecords.isEmpty {
                        Text(copy.sharedReadingImportTitle)
                            .bookclubText(.labelSm)
                            .foregroundStyle(BookclubColor.onSurfaceVariant)

                        ForEach(importRecords) { record in
                            Button {
                                Task {
                                    await start(
                                        selection: .importExisting,
                                        readingRecordID: record.id
                                    )
                                }
                            } label: {
                                Label(
                                    copy.sharedReadingImportRecord(
                                        importStatusLabel(record.status),
                                        formattedImportDate(record.updatedAt)
                                    ),
                                    systemImage: "arrow.trianglehead.merge"
                                )
                            }
                            .buttonStyle(BookclubButtonStyle(variant: .ghost, size: .md))
                            .disabled(isSaving)
                        }
                    }
                }
            }
            .navigationTitle(copy.clubReadingSetupTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .bookclubSheet([.medium, .large])
    }

    private func start(selection: ClubReadingSelection, readingRecordID: String?) async {
        guard canStartReading, !isSaving else { return }
        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            // Best-effort, deliberately. The reading POST is the request that matters;
            // this one only makes sure the book is in the reader's library first. It
            // fails when the library is stale and the reader already owns the book — and
            // reporting *that* meant the sheet blamed a book the reader already had,
            // while the reading was never even attempted. If the club reading genuinely
            // needs the user-book, the POST below fails on its own and says why.
            if currentBook == nil,
               selection == .startNew,
               let externalID = book.book.externalId,
               !externalID.isEmpty {
                do {
                    let userBook = try await bookSearchService.addToLibrary(
                        externalId: externalID,
                        mutationID: UUID().uuidString
                    )
                    store.insert(userBook)
                } catch is CancellationError {
                    return
                } catch {}
            }

            let reading = try await service.createClubReading(
                clubID: clubID,
                clubBookID: book.id,
                selection: selection,
                readingRecordID: readingRecordID
            )
            onStarted(reading)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(
                for: error,
                copy: copy,
                fallback: copy.clubReadingSetupFailed
            )
        }
    }
}

struct ClubSettingsView: View {
    let club: APIClub
    let service: ClubService
    let onSaved: (APIClub) -> Void
    let onInvitationsClubUpdated: @MainActor (APIClub) -> Void
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @Environment(AppSettings.self) private var settings
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var clubImage: UIImage?
    @State private var clubImageReference: String?
    @State private var clubImageChanged = false
    @State private var clubImageErrorMessage: String?
    @State private var name: String
    @State private var nameWasEdited = false
    @State private var description: String
    @State private var descriptionWasEdited = false
    @State private var allowsReadingImport: Bool
    @State private var readingMode: ClubReadingMode
    @State private var sharedReadingDurationDays: Int
    @State private var lateJoinPolicy: ClubLateJoinPolicy
    @State private var isSaving = false
    @State private var errorMessage: String?
    @State private var isShowingDelete = false
    @State private var isShowingRulesInfo = false
    @FocusState private var focusedField: Field?

    private enum Field {
        case description
    }

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    private var surfaceCapabilities: ClubDetailSurfaceCapabilities {
        ClubDetailSurfaceCapabilities.resolve(club: club)
    }

    private var canEditSettings: Bool {
        surfaceCapabilities.canEditSettings
    }

    private var nameBinding: Binding<String> {
        Binding(
            get: { name },
            set: {
                nameWasEdited = true
                name = $0
            }
        )
    }

    private var descriptionBinding: Binding<String> {
        Binding(
            get: { description },
            set: {
                descriptionWasEdited = true
                description = $0
            }
        )
    }

    init(
        club: APIClub,
        service: ClubService,
        onSaved: @escaping (APIClub) -> Void,
        onInvitationsClubUpdated: @escaping @MainActor (APIClub) -> Void,
        onDeleted: @escaping () -> Void
    ) {
        self.club = club
        self.service = service
        self.onSaved = onSaved
        self.onInvitationsClubUpdated = onInvitationsClubUpdated
        self.onDeleted = onDeleted
        _clubImage = State(
            initialValue: club.isRestricted
                ? nil
                : (ClubImageCache.shared.image(for: club.id, version: club.updatedAt)
                    ?? club.image?.bookclubImage)
        )
        _clubImageReference = State(initialValue: club.isRestricted ? nil : club.image)
        _name = State(initialValue: club.isRestricted ? "" : club.name)
        _description = State(initialValue: club.isRestricted ? "" : (club.description ?? ""))
        _allowsReadingImport = State(initialValue: club.allowsReadingImport ?? true)
        _readingMode = State(initialValue: ClubReadingMode(rawValue: club.readingMode ?? "free_choice") ?? .freeChoice)
        _sharedReadingDurationDays = State(initialValue: club.sharedReadingDurationDays ?? 30)
        _lateJoinPolicy = State(initialValue: ClubLateJoinPolicy(rawValue: club.lateJoinPolicy ?? "wait_for_next") ?? .waitForNext)
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                    if club.isRestricted {
                        BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
                    }
                    if club.isReadOnly {
                        BookclubNotice(
                            text: club.state == .closed
                                ? copy.clubClosedNotice
                                : copy.clubUnknownStateNotice,
                            tone: .info
                        )
                    }

                    ClubImagePicker(
                        copy: copy,
                        selectedItem: $pickedPhoto,
                        localImage: clubImage,
                        remoteImage: club.isRestricted || clubImageChanged ? nil : club.image,
                        errorMessage: clubImageErrorMessage,
                        onRemove: {
                            clubImage = nil
                            clubImageReference = nil
                            clubImageChanged = true
                            clubImageErrorMessage = nil
                        }
                    )

                    BookclubField(
                        label: copy.clubSettingsNameLabel,
                        placeholder: club.isRestricted && !nameWasEdited
                            ? copy.clubRestrictedFallback
                            : copy.clubNamePlaceholder,
                        text: nameBinding,
                        isFocused: false,
                        errorMessage: name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
                            && errorMessage != nil ? copy.enterName : nil,
                        inputAutocapitalization: .sentences
                    )
                    .accessibilityIdentifier("club.settings.name")

                    BookclubField(
                        label: copy.clubSettingsDescriptionLabel,
                        placeholder: club.isRestricted && !descriptionWasEdited
                            ? copy.clubRestrictedNotice
                            : copy.clubSettingsDescriptionPlaceholder,
                        text: descriptionBinding,
                        isFocused: focusedField == .description,
                        submitLabel: .return,
                        inputAutocapitalization: .sentences,
                        axis: .vertical,
                        lineLimit: 4...6,
                        minHeight: BookclubSpace.controlHeight * 2,
                        fieldAlignment: .topLeading
                    )
                    .focused($focusedField, equals: .description)

                    policySection

                    if surfaceCapabilities.canManageInvitations {
                        invitationsLink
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
                        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                            Button(copy.clubDeleteAction) {
                                isShowingDelete = true
                            }
                            .buttonStyle(
                                BookclubButtonStyle(
                                    variant: .danger,
                                    size: .md
                                )
                            )
                            .disabled(!deletionIsAvailable || isSaving)

                        }
                    }
                }
            }
            .navigationTitle(copy.clubSettingsTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(copy.cancelAction) { dismiss() }
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.primary)
                }
            }
        }
        .onChange(of: pickedPhoto) { _, item in
            guard item != nil else { return }
            Task { await loadClubImage(item) }
        }
        .onChange(of: club.isRestricted) { _, isRestricted in
            guard isRestricted else { return }
            // A refresh can replace the projection while this sheet is presented.
            // Retire every field that belonged to the formerly visible profile so a
            // stale name, description, or locally cached artwork cannot be submitted
            // or remain on screen after access is masked.
            clubImage = nil
            clubImageReference = nil
            clubImageChanged = false
            name = ""
            nameWasEdited = false
            description = ""
            descriptionWasEdited = false
        }
        .sheet(isPresented: $isShowingDelete) {
            ClubDeleteSheet(
                clubID: club.id,
                clubName: club.name,
                service: service,
                copy: copy,
                canDelete: deletionIsAvailable,
                onDeleted: onDeleted
            )
        }
        .sheet(isPresented: $isShowingRulesInfo) {
            ClubRulesInfoSheet(copy: copy)
        }
        .bookclubSheet([.medium, .large])
    }

    private var deletionIsAvailable: Bool {
        surfaceCapabilities.canDeleteClub
    }

    private var invitationsLink: some View {
        NavigationLink {
            ClubInvitationsView(
                clubID: club.id,
                service: service,
                onClubUpdated: onInvitationsClubUpdated
            )
        } label: {
            HStack(spacing: BookclubSpace.stackSm) {
                Image(systemName: "envelope.badge")
                    .bookclubIcon(BookclubIcon.md)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.clubInvitationsAction)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)
                Spacer(minLength: 0)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.settings.invitations")
    }

    private var policySection: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.sectionContent) {
            HStack(spacing: BookclubSpace.stackSm) {
                Text(copy.clubRulesTitle)
                    .bookclubText(.headlineSm)
                    .foregroundStyle(BookclubColor.onSurface)

                Spacer(minLength: 0)

                Button {
                    isShowingRulesInfo = true
                } label: {
                    Image(systemName: "info.circle")
                        .bookclubIcon(BookclubIcon.md)
                        .foregroundStyle(BookclubColor.primary)
                        .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.clubRulesInfoTitle)
            }

            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                policyPicker(title: copy.sharedReadingModeLabel, options: ClubReadingMode.allCases.map { PolicyOption(id: $0.rawValue, label: $0 == .sharedReading ? copy.sharedReadingModeShared : copy.sharedReadingModeFree) }, selectedID: readingMode.rawValue, onSelect: { id in if let value = ClubReadingMode(rawValue: id) { readingMode = value } })
                if readingMode == .sharedReading {
                    VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                        ClubDurationField(days: $sharedReadingDurationDays, copy: copy)
                        policyPicker(title: copy.sharedReadingLateJoinLabel, options: ClubLateJoinPolicy.allCases.map { PolicyOption(id: $0.rawValue, label: $0 == .joinCurrent ? copy.sharedReadingLateJoinCurrent : copy.sharedReadingLateJoinNext) }, selectedID: lateJoinPolicy.rawValue, onSelect: { id in if let value = ClubLateJoinPolicy(rawValue: id) { lateJoinPolicy = value } })
                    }
                    .transition(.opacity.combined(with: .move(edge: .top)))
                }

                policyPicker(
                    title: copy.clubRuleImportLabel,
                    options: [
                        PolicyOption(id: "yes", label: copy.clubRuleImportAllowed),
                        PolicyOption(id: "no", label: copy.clubRuleImportNotAllowed)
                    ],
                    selectedID: allowsReadingImport ? "yes" : "no",
                    onSelect: { allowsReadingImport = $0 == "yes" }
                )
            }
            .animation(reduceMotion ? nil : BookclubMotion.standard, value: readingMode)
        }
    }

    private func policyPicker(
        title: String,
        options: [PolicyOption],
        selectedID: String?,
        onSelect: @escaping (String) -> Void
    ) -> some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            Text(title)
                .bookclubText(.labelBold)
                .foregroundStyle(BookclubColor.onSurfaceVariant)

            ClubRuleChoiceGrid(
                options: options,
                selectedID: selectedID,
                copy: copy,
                onSelect: onSelect
            )
        }
    }

    private func save() async {
        guard canEditSettings else {
            errorMessage = club.state == .closed
                ? copy.clubClosedNotice
                : copy.clubUnknownStateNotice
            return
        }
        let trimmedName = name.trimmingCharacters(in: .whitespacesAndNewlines)
        guard club.isRestricted && !nameWasEdited || !trimmedName.isEmpty else {
            errorMessage = copy.enterName
            return
        }

        let submittedName: String? = nameWasEdited || !club.isRestricted ? trimmedName : nil
        let submittedDescription: String?? = if descriptionWasEdited || !club.isRestricted {
            .some(description.trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty)
        } else {
            nil
        }

        isSaving = true
        errorMessage = nil
        defer { isSaving = false }

        do {
            let imageUpdate: String?? = clubImageChanged ? .some(clubImageReference) : nil
            let updated = try await service.updateClub(
                id: club.id,
                name: submittedName,
                description: submittedDescription,
                image: imageUpdate,
                allowsReadingImport: allowsReadingImport,
                readingMode: readingMode,
                sharedReadingDurationDays: readingMode == .sharedReading ? sharedReadingDurationDays : nil,
                lateJoinPolicy: readingMode == .sharedReading ? lateJoinPolicy : nil
            )
            if clubImageChanged, let clubImage {
                ClubImageCache.shared.insert(clubImage, for: club.id, version: updated.updatedAt)
            } else if clubImageChanged {
                ClubImageCache.shared.remove(for: club.id)
            }
            onSaved(updated)
            dismiss()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubSettingsFailed)
        }
    }

    private func loadClubImage(_ item: PhotosPickerItem?) async {
        defer { pickedPhoto = nil }
        guard let item else { return }

        do {
            guard let data = try await item.loadTransferable(type: Data.self),
                  let image = UIImage(data: data) else {
                clubImageErrorMessage = copy.clubImageFailed
                return
            }
            clubImageReference = try settings.imageReference(data)
            clubImage = image
            clubImageChanged = true
            clubImageErrorMessage = nil
        } catch let error as ProfileImageError {
            switch error {
            case .tooLarge:
                clubImageErrorMessage = copy.clubImageTooLarge
            case .unreadable:
                clubImageErrorMessage = copy.clubImageFailed
            }
        } catch {
            clubImageErrorMessage = copy.clubImageFailed
        }
    }

    private typealias PolicyOption = ClubRuleChoiceOption
}

struct ClubDeleteSheet: View {
    let clubID: String
    let clubName: String
    let service: ClubService
    let copy: BookclubCopy
    let canDelete: Bool
    let onDeleted: () -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var isDeleting = false
    @State private var errorMessage: String?

    var body: some View {
        BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackMd) {
                Text(copy.clubDeleteTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(clubName)
                    .bookclubText(.bodyLg)
                    .foregroundStyle(BookclubColor.onSurface)

                Text(copy.clubDeleteBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)

                if let errorMessage {
                    BookclubNotice(text: errorMessage, isError: true)
                }

                Button {
                    Task { await deleteClub() }
                } label: {
                    Text(copy.clubDeleteAction)
                }
                .buttonStyle(BookclubButtonStyle(variant: .danger, size: .lg, isLoading: isDeleting))
                .disabled(isDeleting || !canDelete)

                Button(copy.cancelAction) { dismiss() }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .bookclubSheet([.medium])
    }

    private func deleteClub() async {
        guard canDelete else { return }
        isDeleting = true
        errorMessage = nil
        defer { isDeleting = false }

        do {
            try await service.deleteClub(id: clubID)
            dismiss()
            onDeleted()
        } catch is CancellationError {
            return
        } catch {
            errorMessage = localizedAPIErrorMessage(for: error, copy: copy, fallback: copy.clubDeleteFailed)
        }
    }
}
