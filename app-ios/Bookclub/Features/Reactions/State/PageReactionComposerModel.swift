import Foundation
import Observation
import PhotosUI
import SwiftUI

/// Draft state and actions of the PageReaction composer. The sheet owns it as `@State`, refreshes
/// its inputs on every pass through `bind`, and hands plain values and closures to the steps.
@MainActor
@Observable
final class PageReactionComposerModel {
    var step: PageReactionComposerStep
    var audience: PageReactionComposerAudience
    var selectedClubBookIDs: Set<String>
    var startPage: String
    var text: String
    var mediaData: Data?
    var mediaKind: PageReactionComposerMediaKind?
    var mediaMIME: String
    var altText: String
    var photoItem: PhotosPickerItem?
    var isImportingGIF = false
    var isLoadingMedia = false
    var mediaLoadGeneration = 0
    var mediaError: String?
    var didSubmit = false
    var isShowingPersonalizedClubPicker = false
    var personalizedClubPickerDetent: PresentationDetent = .large
    var personalizedClubDraft = Set<String>()

    // Inputs the sheet refreshes on every pass; they are not observed state.
    @ObservationIgnored private(set) var copy = BookclubCopy(language: .englishUS)
    @ObservationIgnored private(set) var audienceOptions: [ClubBookAudienceOption] = []
    @ObservationIgnored private(set) var audienceOptionsLoading = false
    @ObservationIgnored private(set) var audienceOptionsLoaded = false
    @ObservationIgnored private(set) var audienceOptionsError: String?
    @ObservationIgnored private(set) var isSaving = false
    @ObservationIgnored private(set) var pageCount = 0
    @ObservationIgnored private(set) var reduceMotion = false
    @ObservationIgnored private var onPublish: ((Int, PageReactionContent, PageReactionVisibility, [String]) -> Void)?

    init(seed: PageReactionComposerSeed, audienceOptionsLoaded: Bool, audienceOptions: [ClubBookAudienceOption]) {
        step = seed.step
        audience = seed.audience == .personalized && audienceOptionsLoaded && audienceOptions.isEmpty ? .onlyYou : seed.audience
        selectedClubBookIDs = seed.selectedClubBookIDs
        startPage = seed.startPage
        text = seed.text
        mediaData = seed.mediaData
        mediaKind = seed.mediaKind
        mediaMIME = seed.mediaMIME
        altText = seed.altText
    }

    func bind(
        copy: BookclubCopy,
        audienceOptions: [ClubBookAudienceOption],
        audienceOptionsLoading: Bool,
        audienceOptionsLoaded: Bool,
        audienceOptionsError: String?,
        isSaving: Bool,
        pageCount: Int,
        reduceMotion: Bool,
        onPublish: @escaping (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void
    ) {
        self.copy = copy
        self.audienceOptions = audienceOptions
        self.audienceOptionsLoading = audienceOptionsLoading
        self.audienceOptionsLoaded = audienceOptionsLoaded
        self.audienceOptionsError = audienceOptionsError
        self.isSaving = isSaving
        self.pageCount = pageCount
        self.reduceMotion = reduceMotion
        self.onPublish = onPublish
    }

    var parsedStartPage: Int? { Int(startPage.trimmingCharacters(in: .whitespacesAndNewlines)) }

    var selectedVisibility: PageReactionVisibility {
        switch audience {
        case .onlyYou: .private
        case .everyone: .allClubs
        case .personalized: .club
        }
    }
    var eligibleClubBookIDs: Set<String> { Set(audienceOptions.map(\.clubBookID)) }
    var validSelectedClubBookIDs: Set<String> {
        selectedClubBookIDs.intersection(eligibleClubBookIDs)
    }
    var selectedClubNames: String {
        audienceOptions
            .filter { validSelectedClubBookIDs.contains($0.clubBookID) }
            .map(\.clubName)
            .joined(separator: ", ")
    }
    var selectedClubIDs: [String] {
        audience == .personalized ? validSelectedClubBookIDs.sorted() : []
    }
    private var audienceIsValid: Bool {
        switch audience {
        case .onlyYou, .everyone:
            return true
        case .personalized:
            return audienceOptionsLoaded &&
                !audienceOptionsLoading &&
                audienceOptionsError == nil &&
                !validSelectedClubBookIDs.isEmpty
        }
    }
    var pageIsValid: Bool {
        guard let start = parsedStartPage, start > 0, start <= pageCount else { return false }
        return true
    }
    var content: PageReactionContent? {
        if let mediaData, let mediaKind {
            let trimmedAlt = altText.trimmingCharacters(in: .whitespacesAndNewlines)
            guard !trimmedAlt.isEmpty, mediaData.count <= 1_000_000 else { return nil }
            let dataURL = "data:\(mediaMIME.isEmpty ? (mediaKind == .gif ? "image/gif" : "image/jpeg") : mediaMIME);base64,\(mediaData.base64EncodedString())"
            let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
            let sharedCaption: String? = trimmedText.isEmpty ? nil : trimmedText
            switch mediaKind {
            case .image: return .image(dataURL: dataURL, altText: trimmedAlt, caption: sharedCaption)
            case .gif: return .gif(dataURL: dataURL, altText: trimmedAlt, caption: sharedCaption)
            }
        }
        let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmedText.isEmpty else { return nil }
        return PageReactionComposerMedia.isSingleRGIEmoji(trimmedText) ? .emoji(trimmedText) : .text(trimmedText)
    }
    var canContinue: Bool {
        switch step {
        case .audience:
            audienceIsValid
        case .pages: pageIsValid
        case .compose: content != nil && !isLoadingMedia
        case .review: audienceIsValid && content != nil && pageIsValid && !isSaving && !didSubmit && !isLoadingMedia
        }
    }
    var isAnimatedMedia: Bool { mediaKind == .gif && !reduceMotion }
    var progressLabel: String { "\(step.rawValue + 1) / \(PageReactionComposerStep.allCases.count)" }

    var audienceSummary: String {
        switch audience {
        case .onlyYou: copy.reactionsAudienceOnlyYou
        case .everyone: copy.reactionsAudienceEveryone
        case .personalized:
            selectedClubNames.isEmpty
                ? copy.reactionsAudiencePersonalized
                : "\(copy.reactionsAudiencePersonalized): \(selectedClubNames)"
        }
    }

    func goBack() {
        step = PageReactionComposerStep(rawValue: step.rawValue - 1) ?? .audience
    }

    func advanceOrPublish() {
        if step == .review {
            guard canContinue, let page = parsedStartPage, let content else { return }
            didSubmit = true
            onPublish?(page, content, selectedVisibility, selectedClubIDs)
        } else {
            step = PageReactionComposerStep(rawValue: step.rawValue + 1) ?? .review
        }
    }

    func selectAudience(_ choice: PageReactionComposerAudience) {
        if choice == .personalized {
            personalizedClubDraft = validSelectedClubBookIDs
            personalizedClubPickerDetent = .large
            isShowingPersonalizedClubPicker = true
        } else {
            audience = choice
            selectedClubBookIDs.removeAll()
        }
    }

    func applyPersonalizedSelection(_ selection: Set<String>) {
        selectedClubBookIDs = selection.intersection(eligibleClubBookIDs)
        audience = .personalized
    }

    func audienceOptionsLoadedChanged(_ loaded: Bool) {
        if loaded && audienceOptions.isEmpty && audience == .personalized {
            audience = .onlyYou
            selectedClubBookIDs.removeAll()
        }
        if loaded {
            selectedClubBookIDs = validSelectedClubBookIDs
            personalizedClubDraft = validSelectedClubBookIDs
        }
    }

    func audienceOptionsChanged() {
        selectedClubBookIDs = validSelectedClubBookIDs
        personalizedClubDraft = validSelectedClubBookIDs
    }

    func importGIF(_ result: Result<[URL], Error>) {
        guard case let .success(urls) = result, let url = urls.first else {
            // Cancelling the picker leaves the current draft and media intact.
            return
        }
        let accessed = url.startAccessingSecurityScopedResource()
        defer { if accessed { url.stopAccessingSecurityScopedResource() } }
        guard let data = try? Data(contentsOf: url, options: .mappedIfSafe) else {
            mediaError = copy.reactionsMediaLoadFailed
            return
        }
        guard data.count <= 1_000_000 else {
            mediaError = copy.reactionsMediaTooLarge
            return
        }
        guard PageReactionComposerMedia.detectedImageMIME(data) == "image/gif" else {
            mediaError = copy.reactionsMediaLoadFailed
            return
        }
        mediaLoadGeneration += 1
        isLoadingMedia = false
        mediaData = nil
        mediaKind = nil
        mediaMIME = ""
        mediaData = data
        mediaKind = .gif
        mediaMIME = "image/gif"
        mediaError = nil
    }

    func loadPhoto(_ item: PhotosPickerItem?) {
        mediaLoadGeneration += 1
        let generation = mediaLoadGeneration
        mediaData = nil
        mediaKind = nil
        mediaMIME = ""
        mediaError = nil
        guard let item else {
            isLoadingMedia = false
            return
        }
        isLoadingMedia = true
        Task { @MainActor in
            defer {
                if generation == mediaLoadGeneration { isLoadingMedia = false }
            }
            guard let data = try? await item.loadTransferable(type: Data.self) else {
                guard generation == mediaLoadGeneration else { return }
                mediaError = copy.reactionsMediaLoadFailed
                return
            }
            guard let normalized = PageReactionComposerMedia.normalizedPhoto(data),
                  normalized.data.count <= 1_000_000 else {
                guard generation == mediaLoadGeneration else { return }
                mediaError = data.count > 1_000_000 ? copy.reactionsMediaTooLarge : copy.reactionsMediaLoadFailed
                return
            }
            guard generation == mediaLoadGeneration else { return }
            mediaData = normalized.data
            mediaKind = normalized.kind
            mediaMIME = normalized.mime
            mediaError = nil
        }
    }

    func removeMedia() {
        mediaLoadGeneration += 1
        isLoadingMedia = false
        mediaData = nil
        mediaKind = nil
        mediaMIME = ""
        photoItem = nil
        mediaError = nil
    }
}
