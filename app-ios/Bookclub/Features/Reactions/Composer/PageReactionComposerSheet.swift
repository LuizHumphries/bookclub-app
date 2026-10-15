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

    @Environment(\.dismiss) private var dismiss
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var model: PageReactionComposerModel
    @FocusState private var focusedField: PageReactionComposerField?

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
        _model = State(initialValue: PageReactionComposerModel(
            seed: seed,
            audienceOptionsLoaded: audienceOptionsLoaded,
            audienceOptions: audienceOptions
        ))
    }

    var body: some View {
        let _ = model.bind(
            copy: copy,
            audienceOptions: audienceOptions,
            audienceOptionsLoading: audienceOptionsLoading,
            audienceOptionsLoaded: audienceOptionsLoaded,
            audienceOptionsError: audienceOptionsError,
            isSaving: isSaving,
            pageCount: pageCount,
            reduceMotion: reduceMotion,
            onPublish: onPublish
        )
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            showsTopScrim: false
        ) {
            PageReactionComposerHeader(
                title: copy.reactionsComposerTitle,
                progressLabel: model.progressLabel,
                showsBack: model.step != .audience,
                isAccessibilitySize: dynamicTypeSize.isAccessibilitySize,
                backLabel: copy.reactionsBack,
                dismissLabel: copy.bookCancel,
                onBack: model.goBack,
                onDismiss: { dismiss() }
            )

            if let errorMessage { BookclubNotice(text: errorMessage, isError: true) }
            if let mediaError = model.mediaError { BookclubNotice(text: mediaError, isError: true) }

            switch model.step {
            case .audience:
                PageReactionComposerAudienceStep(
                    copy: copy,
                    audience: model.audience,
                    hasAudienceOptions: !audienceOptions.isEmpty,
                    audienceOptionsLoading: audienceOptionsLoading,
                    audienceOptionsLoaded: audienceOptionsLoaded,
                    audienceOptionsError: audienceOptionsError,
                    selectedClubNames: model.selectedClubNames,
                    onSelect: model.selectAudience,
                    onRetryAudience: onRetryAudience
                )
            case .pages:
                PageReactionComposerPagesStep(
                    copy: copy,
                    pageCount: pageCount,
                    isInvalid: !model.startPage.isEmpty && !model.pageIsValid,
                    startPage: $model.startPage
                )
            case .compose:
                PageReactionComposerComposeStep(
                    copy: copy,
                    mediaData: model.mediaData,
                    isAnimatedMedia: model.isAnimatedMedia,
                    isLoadingMedia: model.isLoadingMedia,
                    text: $model.text,
                    altText: $model.altText,
                    photoItem: $model.photoItem,
                    focusedField: $focusedField,
                    onAddGIF: { model.isImportingGIF = true },
                    onRemoveMedia: model.removeMedia
                )
            case .review:
                PageReactionComposerReviewStep(
                    copy: copy,
                    audienceSummary: model.audienceSummary,
                    pageSummary: model.parsedStartPage.map(copy.reactionsPage) ?? copy.reactionsPagesStep,
                    content: model.content,
                    mediaData: model.mediaData,
                    isAnimatedMedia: model.isAnimatedMedia,
                    onEdit: { model.step = $0 }
                )
            }
        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            PageReactionComposerFooter(
                label: model.step == .review ? copy.reactionsReviewPublish : copy.reactionsContinue,
                identifier: model.step == .review ? "reactions.publish" : "reactions.continue",
                isLoading: isSaving,
                isEnabled: model.canContinue,
                onTap: model.advanceOrPublish
            )
        }
        .disabled(isSaving)
        .interactiveDismissDisabled(isSaving)
        .onChange(of: isSaving) { _, saving in if !saving { model.didSubmit = false } }
        .onChange(of: model.text) { _, value in
            model.text = PageReactionComposerMedia.limitedToUnicodeScalars(value, limit: 280)
        }
        .onChange(of: model.altText) { _, value in
            model.altText = PageReactionComposerMedia.limitedToUnicodeScalars(value, limit: 300)
        }
        .onChange(of: audienceOptionsLoaded) { _, loaded in model.audienceOptionsLoadedChanged(loaded) }
        .onChange(of: audienceOptions) { _, _ in model.audienceOptionsChanged() }
        .fileImporter(isPresented: $model.isImportingGIF, allowedContentTypes: [.gif], allowsMultipleSelection: false) { result in
            model.importGIF(result)
        }
        .onChange(of: model.photoItem) { _, item in model.loadPhoto(item) }
        .sheet(isPresented: $model.isShowingPersonalizedClubPicker) {
            PageReactionPersonalizedClubPicker(
                copy: copy,
                options: audienceOptions,
                initialSelection: model.personalizedClubDraft,
                isLoading: audienceOptionsLoading,
                loaded: audienceOptionsLoaded,
                errorMessage: audienceOptionsError,
                onRetry: onRetryAudience,
                onDone: model.applyPersonalizedSelection
            )
            .bookclubSheet([.medium, .large], selection: $model.personalizedClubPickerDetent)
        }
    }
}
