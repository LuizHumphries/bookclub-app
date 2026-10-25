import Foundation
import Observation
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
    var emoji: String?
    var isShowingEmojiPicker = false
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
        emoji = seed.emoji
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
        let trimmedText = text.trimmingCharacters(in: .whitespacesAndNewlines)
        let chosenEmoji = emoji
        let content: PageReactionContent
        if !trimmedText.isEmpty {
            content = .text(trimmedText, emoji: chosenEmoji)
        } else if let chosenEmoji {
            content = .emoji(chosenEmoji)
        } else {
            return nil
        }
        return characterCount <= PageReactionLimit.characters ? content : nil
    }
    /// Characters the draft occupies, text plus the chosen emoji.
    var characterCount: Int { PageReactionLimit.count(text: text, emoji: emoji) }
    var remainingCharacters: Int { PageReactionLimit.characters - characterCount }
    var canContinue: Bool {
        switch step {
        case .audience:
            audienceIsValid
        case .pages: pageIsValid
        case .compose: content != nil
        case .review: audienceIsValid && content != nil && pageIsValid && !isSaving && !didSubmit
        }
    }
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

    func selectEmoji(_ value: String) {
        emoji = value
        text = PageReactionLimit.limitedText(text, emoji: value)
        isShowingEmojiPicker = false
    }

    func clearEmoji() {
        emoji = nil
        isShowingEmojiPicker = false
    }
}
