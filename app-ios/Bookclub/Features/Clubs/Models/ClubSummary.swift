import Foundation

struct ClubSummary: Identifiable, Hashable, Sendable {
    let id: String
    let name: String
    let description: String?
    let memberCount: Int
    let bookCount: Int
    let isOwner: Bool
    /// Home may offer the lifecycle action only when the current server projection
    /// identifies an active owner and explicitly advertises `reopen_club`.
    let canReopen: Bool
    /// Nil while a club exists but has not started a book.
    let reading: ClubReading?
    /// Every ClubBook identity plus whether the viewer has participated in its Club
    /// reading. This is intentionally broader than `reading`, which remains the single
    /// focus reading used by Home.
    let bookConnections: [ClubBookConnection]
    let state: ClubState
    /// A restricted Club remains in navigation, but its server-provided identity
    /// must be rendered through localized neutral copy at every summary surface.
    let isRestricted: Bool
    /// Preset avatar key (`book-01`…`book-24`); nil renders initials.
    let avatarPreset: String?

    init(
        id: String,
        name: String,
        memberCount: Int,
        isOwner: Bool,
        reading: ClubReading?,
        description: String? = nil,
        bookCount: Int = 0,
        bookConnections: [ClubBookConnection] = [],
        state: ClubState = .open,
        canReopen: Bool = false,
        isRestricted: Bool = false,
        avatarPreset: String? = nil
    ) {
        self.id = id
        self.name = name
        self.description = description
        self.memberCount = memberCount
        self.bookCount = bookCount
        self.isOwner = isOwner
        self.canReopen = state == .closed && isOwner && canReopen
        self.reading = reading
        self.bookConnections = bookConnections
        self.state = state
        self.isRestricted = isRestricted
        self.avatarPreset = isRestricted ? nil : avatarPreset
    }

    func withMemberCount(_ count: Int) -> ClubSummary {
        ClubSummary(
            id: id,
            name: name,
            memberCount: count,
            isOwner: isOwner,
            reading: reading,
            description: description,
            bookCount: bookCount,
            bookConnections: bookConnections,
            state: state,
            canReopen: canReopen,
            isRestricted: isRestricted,
            avatarPreset: avatarPreset
        )
    }

    init(apiClub: APIClub) {
        self.init(apiClub: apiClub, memberCount: 0, reading: nil)
    }

    init(
        apiClub: APIClub,
        memberCount: Int,
        reading: ClubReading?,
        bookCount: Int = 0,
        bookConnections: [ClubBookConnection] = []
    ) {
        self.init(
            id: apiClub.id,
            name: apiClub.name,
            memberCount: memberCount,
            isOwner: apiClub.viewerMembership?.role == "owner",
            reading: reading,
            description: apiClub.description,
            bookCount: bookCount,
            bookConnections: bookConnections,
            state: apiClub.state,
            canReopen: apiClub.viewerMembership?.state == "active"
                && apiClub.canLifecycle(.reopen),
            isRestricted: apiClub.isRestricted,
            avatarPreset: apiClub.avatarPreset
        )
    }

    var avatarID: String { isRestricted ? "" : id }

    /// Localized read-only identity; never use this value in mutation payloads.
    func visibleName(restrictedFallback: String) -> String {
        isRestricted ? restrictedFallback : name
    }
}
