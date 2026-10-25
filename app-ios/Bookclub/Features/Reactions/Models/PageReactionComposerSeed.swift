import Foundation

/// Seeded state is used by the deterministic native view renders and keeps those renders
/// on the production composer instead of maintaining a second mock screen.
struct PageReactionComposerSeed: Sendable {
    var step: PageReactionComposerStep = .audience
    var audience: PageReactionComposerAudience = .onlyYou
    var selectedClubBookIDs: Set<String> = []
    var startPage = ""
    var text = ""
    var emoji: String?

    init(
        step: PageReactionComposerStep = .audience,
        audience: PageReactionComposerAudience = .onlyYou,
        selectedClubBookIDs: Set<String> = [],
        startPage: String = "",
        text: String = "",
        emoji: String? = nil
    ) {
        self.step = step
        self.audience = audience
        self.selectedClubBookIDs = selectedClubBookIDs
        self.startPage = startPage
        self.text = text
        self.emoji = emoji
    }
}
