import Foundation
import PhotosUI
import SwiftUI

extension PageReactionComposerSheet {
    @ViewBuilder
    var audienceStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsAudienceStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            audienceOption(.onlyYou, title: copy.reactionsAudienceOnlyYou, body: copy.reactionsAudienceOnlyYouBody, icon: "lock.fill", accent: .clay)
            audienceOption(.everyone, title: copy.reactionsAudienceEveryone, body: copy.reactionsAudienceEveryoneBody, icon: "globe", accent: .moss)
            if !audienceOptionsLoaded || !audienceOptions.isEmpty {
                audienceOption(
                    .personalized,
                    title: copy.reactionsAudiencePersonalized,
                    body: copy.reactionsAudiencePersonalizedBody,
                    icon: "person.2.fill",
                    accent: .amber
                )
            }
            if audienceOptionsLoading {
                BookclubNotice(text: copy.bookNoteAudienceLoading, leading: .progress)
            } else if let audienceOptionsError {
                BookclubNotice(text: audienceOptionsError, isError: true)
                Button(copy.reactionsAudienceRetry, action: onRetryAudience)
                    .buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
            } else if audienceOptionsLoaded && audienceOptions.isEmpty {
                BookclubNotice(text: copy.reactionsAudienceNoEligibleClubs)
            }
            if audience == .personalized, !selectedClubNames.isEmpty {
                Text(selectedClubNames)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubAccent.amber.ink)
                    .lineLimit(2)
                    .accessibilityLabel(selectedClubNames)
            }
        }
    }

    private func audienceOption(
        _ choice: AudienceChoice,
        title: String,
        body: String,
        icon: String,
        accent: BookclubAccent
    ) -> some View {
        Button {
            if choice == .personalized {
                personalizedClubDraft = validSelectedClubBookIDs
                personalizedClubPickerDetent = .large
                isShowingPersonalizedClubPicker = true
            } else {
                audience = choice
                selectedClubBookIDs.removeAll()
            }
        } label: {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                Image(systemName: icon)
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                VStack(alignment: .leading, spacing: BookclubSpace.micro) {
                    Text(title).bookclubText(.bodyMd).fontWeight(.medium)
                    Text(body).bookclubText(.labelSm).foregroundStyle(BookclubColor.onSurfaceVariant)
                }
                Spacer()
                Image(systemName: audience == choice ? "checkmark.circle.fill" : "circle")
                    .bookclubIcon(BookclubIcon.md)
                    .frame(width: BookclubIcon.md, height: BookclubIcon.md)
                    .foregroundStyle(audience == choice ? accent.ink : BookclubColor.outline)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .padding(BookclubSpace.s2)
            .background(audience == choice ? accent.fill : BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(audience == choice ? accent.ink : BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier(
            "reactions.audience." + (choice == .onlyYou ? "only-you" : choice == .everyone ? "everyone" : "personalized")
        )
        .accessibilityAddTraits(audience == choice ? .isSelected : [])
    }

    @ViewBuilder
    var pagesStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsPagesStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            Text(copy.reactionsPageBounds(pageCount))
                .bookclubText(.bodyMd)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
            pageField(label: copy.reactionsPagePlaceholder, text: $startPage, accent: .amber, prominent: true)
            if !startPage.isEmpty && !pageIsValid {
                Text(copy.reactionsPageInvalid).bookclubText(.labelSm).foregroundStyle(BookclubColor.error)
            }
        }
    }

    private func pageField(
        label: String,
        text: Binding<String>,
        accent: BookclubAccent,
        prominent: Bool = false
    ) -> some View {
        ReactionPageNumberField(label: label, accent: accent, prominent: prominent, text: text)
            .frame(maxWidth: .infinity)
    }

    @ViewBuilder
    var composeStep: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
            Text(copy.reactionsComposeStep).bookclubText(.headlineSm).foregroundStyle(BookclubColor.onSurface)
            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                TextField(
                    mediaData == nil ? copy.reactionsComposePlaceholder : copy.reactionsMediaCaption,
                    text: $text,
                    axis: .vertical
                )
                .lineLimit(3...8)
                .textFieldStyle(.plain)
                .bookclubText(.bodyLg)
                .accessibilityIdentifier("reactions.compose.text")
                .focused($focusedField, equals: .text)
                Divider()
                HStack(spacing: BookclubSpace.s1) {
                    composerToolButtons
                    Spacer(minLength: BookclubSpace.zero)
                }
            }
            .padding(BookclubSpace.s2)
            .background(BookclubColor.surfaceContainerLowest)
            .overlay {
                RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous)
                    .stroke(BookclubColor.outlineVariant, lineWidth: BookclubRadius.hairline)
            }
            .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
            if mediaData != nil {
                mediaPreview
                Text(copy.reactionsMediaAltText)
                    .bookclubText(.labelBold)
                    .foregroundStyle(BookclubColor.onSurface)
                TextField(copy.reactionsMediaAltText, text: $altText)
                    .textFieldStyle(.roundedBorder)
                    .focused($focusedField, equals: .altText)
            }
            if isLoadingMedia {
                BookclubNotice(text: copy.reactionsMediaLoading, leading: .progress)
            }
        }
    }

    @ViewBuilder
    private var mediaPreview: some View {
        if let mediaData {
            HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                PageReactionMediaView(data: mediaData, animated: mediaKind == .gif && !reduceMotion)
                    .frame(maxWidth: .infinity, minHeight: 80, maxHeight: BookclubSpace.s6 * 5, alignment: .leading)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))
                    .accessibilityLabel(altText.isEmpty ? copy.reactionsMediaAltText : altText)
                Button {
                    mediaLoadGeneration += 1
                    isLoadingMedia = false
                    self.mediaData = nil
                    mediaKind = nil
                    mediaMIME = ""
                    photoItem = nil
                    mediaError = nil
                } label: {
                    Image(systemName: "xmark.circle.fill").bookclubIcon(BookclubIcon.md)
                }
                .buttonStyle(BookclubPressStyle())
                .accessibilityLabel(copy.reactionsRemoveMedia)
            }
        }
    }

    @ViewBuilder
    private var composerToolButtons: some View {
        ViewThatFits(in: .horizontal) {
            HStack(spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                imageTool
                gifTool
            }
        }
    }

    private var imageTool: some View {
        PhotosPicker(selection: $photoItem, matching: .images) {
            Label {
                Text(copy.reactionsAddImage).lineLimit(1)
            } icon: {
                Image(systemName: "photo")
                    .font(.system(size: BookclubIcon.md, weight: .medium))
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .padding(.horizontal, BookclubSpace.s2)
            .foregroundStyle(BookclubAccent.lagoon.ink)
            .background(BookclubAccent.lagoon.fill, in: Capsule())
            .contentShape(Capsule())
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddImage)
    }

    private var gifTool: some View {
        Button { isImportingGIF = true } label: {
            Label {
                Text(copy.reactionsAddGIF).lineLimit(1)
            } icon: {
                Image(systemName: "play.rectangle")
                    .font(.system(size: BookclubIcon.md, weight: .medium))
            }
            .frame(minHeight: BookclubSpace.tapTarget)
            .padding(.horizontal, BookclubSpace.s2)
            .foregroundStyle(BookclubAccent.sunset.ink)
            .background(BookclubAccent.sunset.fill, in: Capsule())
            .contentShape(Capsule())
        }
        .bookclubText(.labelSm)
        .buttonStyle(BookclubPressStyle())
        .accessibilityLabel(copy.reactionsAddGIF)
    }
}
