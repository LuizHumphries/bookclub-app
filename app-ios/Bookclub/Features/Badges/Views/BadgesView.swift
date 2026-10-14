import SwiftUI

/// The shared pushed Badges destination. Every entry point opens the collection in the
/// same unselected state so the route never steals focus from the reader's chosen source.
struct BadgesView: View {
    let store: BadgesStore

    @Environment(AppSettings.self) private var settings
    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    private var copy: BookclubCopy { BookclubCopy(language: settings.language) }

    init(store: BadgesStore) {
        self.store = store
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .achievements) {
            header

            Group {
                if store.isInitialLoading {
                    BadgesLoadingState(label: copy.badgesLoading)
                } else if case .failed = store.state, store.items.isEmpty {
                    BadgesFailureState(copy: copy) { Task { await store.refresh() } }
                } else if store.state == .sessionLost {
                    BadgesSessionLostState(copy: copy)
                } else if store.isSuccessfulEmpty {
                    BadgesEmptyState(copy: copy)
                } else {
                    BadgeCollection(
                        store: store,
                        copy: copy,
                        dynamicTypeSize: dynamicTypeSize
                    )
                }
            }
        }
        .toolbar(.hidden, for: .navigationBar)
        .task {
            await store.loadIfNeeded()
        }
        .onDisappear { store.clearSelection() }
        .refreshable { await store.refresh() }
        .sheet(
            item: Binding(
                get: { store.selectedItem },
                set: { value in
                    if value == nil { store.clearSelection() }
                }
            ),
            onDismiss: { store.clearSelection() }
        ) { item in
            BadgeDetailSheet(
                item: item,
                familyProgress: store.families.first(where: { $0.family == item.family }),
                copy: copy
            )
        }
    }

    private var header: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Button { dismiss() } label: {
                Image(systemName: "arrow.left")
                    .bookclubIcon(BookclubIcon.sm)
                    .foregroundStyle(BookclubColor.onSurface)
                    .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
                    .background(BookclubColor.primaryFixed, in: Circle())
            }
            .accessibilityLabel(copy.backAction)

            VStack(alignment: .leading, spacing: BookclubSpace.inlineIconLabel) {
                Text(copy.badgesTitle)
                    .bookclubText(.headlineLg)
                    .foregroundStyle(BookclubColor.primary)
                Text(copy.badgesSubtitle)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)
            }
        }
    }

}
