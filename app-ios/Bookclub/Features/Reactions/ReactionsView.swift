import SwiftUI

/// The reader's reactions to one book, personal and Club scoped.
struct ReactionsView: View {
    @Environment(AppSettings.self) private var settings
    @Environment(BookclubToastCenter.self) private var toasts
    @Environment(\.dismiss) private var dismiss

    @State private var model: ReactionsModel

    init(
        route: ReactionsRoute,
        store: LibraryStore,
        service: ClubService,
        viewerName: String? = nil,
        viewerImage: String? = nil,
        initialClubSnapshot: ClubSnapshot? = nil,
        initialClubAnnotations: [APIClubBookAnnotation] = [],
        initialClubPageReactions: [APIPageReaction] = [],
        initialExpandedSectionIDs: Set<String> = [],
        loadInitialClubData: Bool = true
    ) {
        _model = State(initialValue: ReactionsModel(
            route: route,
            store: store,
            service: service,
            viewerName: viewerName,
            viewerImage: viewerImage,
            initialClubSnapshot: initialClubSnapshot,
            initialClubAnnotations: initialClubAnnotations,
            initialClubPageReactions: initialClubPageReactions,
            initialExpandedSectionIDs: initialExpandedSectionIDs,
            loadInitialClubData: loadInitialClubData
        ))
    }

    var body: some View {
        let copy = BookclubCopy(language: settings.language)
        let _ = model.bind(copy: copy, toasts: toasts, dismiss: dismiss)
        BookclubPage(flow: .form, backdrop: .reactions, topPadding: BookclubSpace.stackSm) {
            ReactionsControlsItem(model: model, copy: copy, onBack: { dismiss() })
            ReactionsErrorItems(
                loadError: model.loadError,
                showsOwnerActionsError: model.scope == .club && model.ownerActionsLoadFailed,
                copy: copy,
                onRetry: { Task { await model.load() } }
            )
            ReactionsFeedItems(model: model, copy: copy)
        }
        .toolbar(.hidden, for: .navigationBar)
        .task { await model.load(loadInitialClubData: model.loadInitialClubData) }
        .refreshable { await model.load() }
        .onChange(of: model.hasClubScope, initial: true) { _, isAvailable in
            model.resetScopeIfClubUnavailable(isAvailable)
        }
        .modifier(ReactionsSheets(model: model, copy: copy))
        .modifier(ReactionsReportSheets(model: model))
        .modifier(ReactionsDeleteDialog(
            isPresented: $model.isConfirmingDelete,
            copy: copy,
            onConfirm: {
                guard let pending = model.pendingDelete else { return }
                model.pendingDelete = nil
                Task { await model.delete(pending) }
            },
            onCancel: { model.pendingDelete = nil }
        ))
        .modifier(PageReactionDeleteDialog(
            isPresented: $model.isConfirmingPageReactionDelete,
            copy: copy,
            onConfirm: {
                guard let pending = model.pendingPageReactionDelete else { return }
                model.pendingPageReactionDelete = nil
                model.confirmPageReactionDelete(pending)
            },
            onCancel: { model.pendingPageReactionDelete = nil }
        ))
    }
}
