import Foundation
import SwiftUI

/// Maps host state to the stateless step components.
extension PageReactionComposerSheet {
    var audienceStep: some View {
        PageReactionComposerAudienceStep(
            copy: copy,
            audience: audience,
            hasAudienceOptions: !audienceOptions.isEmpty,
            audienceOptionsLoading: audienceOptionsLoading,
            audienceOptionsLoaded: audienceOptionsLoaded,
            audienceOptionsError: audienceOptionsError,
            selectedClubNames: selectedClubNames,
            onSelect: { selectAudience($0) },
            onRetryAudience: onRetryAudience
        )
    }

    var pagesStep: some View {
        PageReactionComposerPagesStep(
            copy: copy,
            pageCount: pageCount,
            isInvalid: !startPage.isEmpty && !pageIsValid,
            startPage: $startPage
        )
    }

    var composeStep: some View {
        PageReactionComposerComposeStep(
            copy: copy,
            mediaData: mediaData,
            isAnimatedMedia: isAnimatedMedia,
            isLoadingMedia: isLoadingMedia,
            text: $text,
            altText: $altText,
            photoItem: $photoItem,
            focusedField: $focusedField,
            onAddGIF: { isImportingGIF = true },
            onRemoveMedia: removeMedia
        )
    }
}
