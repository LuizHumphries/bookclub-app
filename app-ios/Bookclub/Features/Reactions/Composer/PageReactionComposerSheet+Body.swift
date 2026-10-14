import Foundation
import SwiftUI

extension PageReactionComposerSheet {
    var body: some View {
        BookclubPage(
            flow: .form,
            backdrop: .none,
            topPadding: BookclubSpace.stackMd,
            showsTopScrim: false
        ) {
            composerHeader

            if let errorMessage { BookclubNotice(text: errorMessage, isError: true) }
            if let mediaError { BookclubNotice(text: mediaError, isError: true) }

            switch step {
            case .audience: audienceStep
            case .pages: pagesStep
            case .compose: composeStep
            case .review: reviewStep
            }

        }
        .safeAreaInset(edge: .bottom, spacing: 0) {
            actionBar
                .padding(.horizontal, BookclubSpace.pageHorizontalInset)
                .padding(.top, BookclubSpace.s1)
                .padding(.bottom, BookclubSpace.s2)
                .background(BookclubColor.surface)
                .overlay(alignment: .top) {
                    Rectangle().fill(BookclubColor.outlineVariant).frame(height: BookclubRadius.hairline)
                }
        }
        .disabled(isSaving)
        .interactiveDismissDisabled(isSaving)
        .onChange(of: isSaving) { _, saving in if !saving { didSubmit = false } }
        .onChange(of: text) { _, value in text = limitedToUnicodeScalars(value, limit: 280) }
        .onChange(of: altText) { _, value in altText = limitedToUnicodeScalars(value, limit: 300) }
        .onChange(of: audienceOptionsLoaded) { _, loaded in
            if loaded && audienceOptions.isEmpty && audience == .personalized {
                audience = .onlyYou
                selectedClubBookIDs.removeAll()
            }
            if loaded {
                selectedClubBookIDs = validSelectedClubBookIDs
                personalizedClubDraft = validSelectedClubBookIDs
            }
        }
        .onChange(of: audienceOptions) { _, _ in
            selectedClubBookIDs = validSelectedClubBookIDs
            personalizedClubDraft = validSelectedClubBookIDs
        }
        .fileImporter(isPresented: $isImportingGIF, allowedContentTypes: [.gif], allowsMultipleSelection: false) { result in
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
            guard detectedImageMIME(data) == "image/gif" else {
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
        .onChange(of: photoItem) { _, item in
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
                guard let normalized = normalizedPhoto(data), normalized.data.count <= 1_000_000 else {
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
        .sheet(isPresented: $isShowingPersonalizedClubPicker) {
            PageReactionPersonalizedClubPicker(
                copy: copy,
                options: audienceOptions,
                initialSelection: personalizedClubDraft,
                isLoading: audienceOptionsLoading,
                loaded: audienceOptionsLoaded,
                errorMessage: audienceOptionsError,
                onRetry: onRetryAudience
            ) { selection in
                selectedClubBookIDs = selection.intersection(eligibleClubBookIDs)
                audience = .personalized
            }
            .bookclubSheet([.medium, .large], selection: $personalizedClubPickerDetent)
        }
    }

    @ViewBuilder
    private var actionBar: some View {
        Button {
            if step == .review {
                guard canContinue, let page = parsedStartPage, let content else { return }
                didSubmit = true
                onPublish(page, content, selectedVisibility, selectedClubIDs)
            } else {
                step = Step(rawValue: step.rawValue + 1) ?? .review
            }
        } label: {
            Text(step == .review ? copy.reactionsReviewPublish : copy.reactionsContinue)
        }
        .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg, isLoading: isSaving))
        .accessibilityIdentifier(step == .review ? "reactions.publish" : "reactions.continue")
        .disabled(!canContinue)
    }

    @ViewBuilder
    private var composerHeader: some View {
        if dynamicTypeSize.isAccessibilitySize {
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                    if step != .audience { backButton }
                    Spacer(minLength: BookclubSpace.zero)
                    Text(progressLabel)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                    dismissButton
                }
                Text(copy.reactionsComposerTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
            }
        } else {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                if step != .audience { backButton }
                Text(copy.reactionsComposerTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                Spacer()
                Text(progressLabel)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                dismissButton
            }
        }
    }

    private var backButton: some View {
        Button {
            step = Step(rawValue: step.rawValue - 1) ?? .audience
        } label: {
            Image(systemName: "chevron.left")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsBack)
    }

    private var dismissButton: some View {
        Button { dismiss() } label: {
            Image(systemName: "xmark")
                .bookclubIcon(BookclubIcon.md)
                .frame(width: BookclubSpace.tapTarget, height: BookclubSpace.tapTarget)
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.bookCancel)
    }
}
