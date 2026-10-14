import Foundation
import PhotosUI
import SwiftUI

/// Native, content-driven PageReaction composer. The order is intentionally fixed: audience,
/// page, content, then review/publish. Historical ranges remain readable in the feed, while new
/// creation always submits one page and omits `bookPageEnd`.
struct PageReactionComposerSheet: View {
  let copy: BookclubCopy
  let audienceOptions: [ClubBookAudienceOption]
    let audienceOptionsLoading: Bool
    let audienceOptionsLoaded: Bool
    let audienceOptionsError: String?
    let onRetryAudience: () -> Void
    let isSaving: Bool
    let errorMessage: String?
    let pageCount: Int
    let onPublish: (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void

    @Environment(\.dismiss) var dismiss
    @Environment(\.dynamicTypeSize) var dynamicTypeSize
    @State var step: PageReactionComposerStep
    @State var audience: PageReactionComposerAudience
    @State var selectedClubBookIDs = Set<String>()
    @State var startPage = ""
    @State var text = ""
    @State var mediaData: Data?
    @State var mediaKind: PageReactionComposerMediaKind?
    @State var mediaMIME = ""
    @State var altText = ""
    @State var photoItem: PhotosPickerItem?
    @State var isImportingGIF = false
    @State var isLoadingMedia = false
    @State var mediaLoadGeneration = 0
    @State var mediaError: String?
    @State var didSubmit = false
    @State var isShowingPersonalizedClubPicker = false
    @State var personalizedClubPickerDetent: PresentationDetent = .large
    @State var personalizedClubDraft = Set<String>()
    @FocusState var focusedField: Field?

    typealias Field = PageReactionComposerField
    typealias Step = PageReactionComposerStep
    typealias AudienceChoice = PageReactionComposerAudience
    typealias MediaKind = PageReactionComposerMediaKind
    @Environment(\.accessibilityReduceMotion) var reduceMotion

    init(
        copy: BookclubCopy,
        audienceOptions: [ClubBookAudienceOption],
        audienceOptionsLoading: Bool,
        audienceOptionsLoaded: Bool,
        audienceOptionsError: String?,
        onRetryAudience: @escaping () -> Void,
        isSaving: Bool,
        errorMessage: String?,
        pageCount: Int,
        seed: PageReactionComposerSeed = PageReactionComposerSeed(),
        onPublish: @escaping (Int, PageReactionContent, PageReactionVisibility, [String]) -> Void
    ) {
        self.copy = copy
        self.audienceOptions = audienceOptions
        self.audienceOptionsLoading = audienceOptionsLoading
        self.audienceOptionsLoaded = audienceOptionsLoaded
        self.audienceOptionsError = audienceOptionsError
        self.onRetryAudience = onRetryAudience
        self.isSaving = isSaving
        self.errorMessage = errorMessage
        self.pageCount = pageCount
        self.onPublish = onPublish
        _step = State(initialValue: seed.step)
        _audience = State(initialValue: seed.audience == .personalized && audienceOptionsLoaded && audienceOptions.isEmpty ? .onlyYou : seed.audience)
        _selectedClubBookIDs = State(initialValue: seed.selectedClubBookIDs)
        _startPage = State(initialValue: seed.startPage)
        _text = State(initialValue: seed.text)
        _mediaData = State(initialValue: seed.mediaData)
        _mediaKind = State(initialValue: seed.mediaKind)
        _mediaMIME = State(initialValue: seed.mediaMIME)
        _altText = State(initialValue: seed.altText)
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
    var progressLabel: String { "\(step.rawValue + 1) / \(Step.allCases.count)" }
}
