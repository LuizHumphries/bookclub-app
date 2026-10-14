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
            PageReactionComposerHeader(
                title: copy.reactionsComposerTitle,
                progressLabel: progressLabel,
                showsBack: step != .audience,
                isAccessibilitySize: dynamicTypeSize.isAccessibilitySize,
                backLabel: copy.reactionsBack,
                dismissLabel: copy.bookCancel,
                onBack: { step = Step(rawValue: step.rawValue - 1) ?? .audience },
                onDismiss: { dismiss() }
            )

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
            PageReactionComposerFooter(
                label: step == .review ? copy.reactionsReviewPublish : copy.reactionsContinue,
                identifier: step == .review ? "reactions.publish" : "reactions.continue",
                isLoading: isSaving,
                isEnabled: canContinue,
                onTap: advanceOrPublish
            )
        }
        .disabled(isSaving)
        .interactiveDismissDisabled(isSaving)
        .onChange(of: isSaving) { _, saving in if !saving { didSubmit = false } }
        .onChange(of: text) { _, value in
            text = PageReactionComposerMedia.limitedToUnicodeScalars(value, limit: 280)
        }
        .onChange(of: altText) { _, value in
            altText = PageReactionComposerMedia.limitedToUnicodeScalars(value, limit: 300)
        }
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
            importGIF(result)
        }
        .onChange(of: photoItem) { _, item in loadPhoto(item) }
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

    func advanceOrPublish() {
        if step == .review {
            guard canContinue, let page = parsedStartPage, let content else { return }
            didSubmit = true
            onPublish(page, content, selectedVisibility, selectedClubIDs)
        } else {
            step = Step(rawValue: step.rawValue + 1) ?? .review
        }
    }

    func selectAudience(_ choice: AudienceChoice) {
        if choice == .personalized {
            personalizedClubDraft = validSelectedClubBookIDs
            personalizedClubPickerDetent = .large
            isShowingPersonalizedClubPicker = true
        } else {
            audience = choice
            selectedClubBookIDs.removeAll()
        }
    }
}
