import Foundation
import SwiftUI

enum PageReactionComposerStep: Int, CaseIterable, Hashable, Sendable {
    case audience, pages, compose, review
}

enum PageReactionComposerAudience: Hashable, Sendable {
    case onlyYou, everyone, personalized
}

enum PageReactionComposerMediaKind: Hashable, Sendable {
    case image, gif
}

/// Seeded state is used by the deterministic native view renders and keeps those renders
/// on the production composer instead of maintaining a second mock screen.
struct PageReactionComposerSeed: Sendable {
    var step: PageReactionComposerStep = .audience
    var audience: PageReactionComposerAudience = .onlyYou
    var selectedClubBookIDs: Set<String> = []
    var startPage = ""
    var text = ""
    var mediaData: Data?
    var mediaKind: PageReactionComposerMediaKind?
    var mediaMIME = ""
    var altText = ""

    init(
        step: PageReactionComposerStep = .audience,
        audience: PageReactionComposerAudience = .onlyYou,
        selectedClubBookIDs: Set<String> = [],
        startPage: String = "",
        text: String = "",
        mediaData: Data? = nil,
        mediaKind: PageReactionComposerMediaKind? = nil,
        mediaMIME: String = "",
        altText: String = ""
    ) {
        self.step = step
        self.audience = audience
        self.selectedClubBookIDs = selectedClubBookIDs
        self.startPage = startPage
        self.text = text
        self.mediaData = mediaData
        self.mediaKind = mediaKind
        self.mediaMIME = mediaMIME
        self.altText = altText
    }
}
