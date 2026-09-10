import SwiftUI

@main
struct BookclubApp: App {
    @UIApplicationDelegateAdaptor(BookclubAppDelegate.self) private var appDelegate
    private let configuration: AppConfiguration
    @State private var settings = AppSettings()
    @State private var authService: AuthService

    init() {
        do {
            configuration = try AppConfiguration(bundle: .main)
        } catch {
            fatalError("Invalid app configuration: \(error)")
        }

        _authService = State(initialValue: AuthService(configuration: configuration))
    }

    var body: some Scene {
        WindowGroup {
            #if DEBUG
            if ProcessInfo.processInfo.environment["BOOKCLUB_BADGE_AWARD"] == "1" {
                BadgeAwardDebugPreview()
                    .environment(settings)
            } else {
                ContentView(configuration: configuration, authService: authService)
                    .environment(settings)
                    .environment(authService)
            }
            #else
            ContentView(configuration: configuration, authService: authService)
                .environment(settings)
                .environment(authService)
            #endif
        }
    }
}

#if DEBUG
private struct BadgeAwardDebugService: BadgesFetching {
    let response: BadgesResponse

    func getBadges() async throws -> BadgesResponse {
        response
    }

    func markBadgeSeen(id: String, clientMutationID: String) async throws -> BadgeSeenReceipt {
        BadgeSeenReceipt(id: id, seenAt: "2026-09-09T12:00:00Z")
    }
}

private struct BadgeAwardDebugPreview: View {
    @State private var isPresented = true
    @State private var isCollectionPresented = false
    @State private var collectionStore: BadgesStore
    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    private static let debugAwards = [
        BadgeDefinition(
            id: "first_book_added",
            family: .firstEvents,
            title: "First book added",
            description: "Add your first book to your library.",
            threshold: nil,
            earnedAt: "2026-09-09T12:00:00Z"
        ),
        BadgeDefinition(
            id: "first_book_completed",
            family: .firstEvents,
            title: "First book completed",
            description: "Complete your first personal reading.",
            threshold: nil,
            earnedAt: "2026-09-09T12:01:00Z"
        ),
        BadgeDefinition(
            id: "library_books_2",
            family: .libraryMilestones,
            title: "Two books in your library",
            description: "Add two books to your library.",
            threshold: 2,
            earnedAt: "2026-09-09T12:02:00Z"
        )
    ]

    private var awards: [BadgeDefinition] { Self.debugAwards }

    init() {
        let response = BadgesResponse(items: Self.debugAwards, families: [])
        _collectionStore = State(initialValue: BadgesStore(service: BadgeAwardDebugService(response: response)))
    }

    var body: some View {
        NavigationStack {
            BookclubPage(flow: .page, backdrop: .none) {
                VStack(spacing: BookclubSpace.relatedSiblings) {
                    Button(copy.badgeAwardTitle) {
                        isPresented = true
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .solid, size: .md, fullWidth: true))

                    Button(copy.badgeAwardViewAll) {
                        isCollectionPresented = true
                    }
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md, fullWidth: true))
                }
            }
            .navigationDestination(isPresented: $isCollectionPresented) {
                BadgesView(store: collectionStore)
            }
        }
        .accessibilityHidden(isPresented)
        .overlay {
            if isPresented {
                BadgeAwardModal(
                    items: awards,
                    copy: copy,
                    onDone: { _ in
                        isPresented = false
                    },
                    onViewAll: { _ in
                        isPresented = false
                        isCollectionPresented = true
                    }
                )
                .zIndex(100)
            }
        }
    }
}
#endif
