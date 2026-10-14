import SwiftUI

/// Always-visible audience of one note. Tapping opens the audience editor; legacy notes
/// without a stable annotation id are read-only because the PATCH endpoints need it.
/// A quiet text control under the note: no fill or outline, so the note stays the focus.
struct PersonalBookAudienceChip: View {
    let annotation: APIUserBookAnnotation?
    let audience: UserBookAnnotationAudience
    let accent: BookclubAccent
    let entry: LibraryBook
    let copy: BookclubCopy
    @Bindable var model: UserBookModel

    var body: some View {
        let shared = annotation?.sharedWithCommunity ?? false
        let label = copy.noteAudienceChipLabel(audience: audience, shared: shared)
        Button {
            model.openAudiencePicker(
                selection: audience,
                shared: shared,
                annotationID: annotation?.annotationId,
                for: entry
            )
        } label: {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: audience.privacySymbol)
                    .bookclubIcon(BookclubIcon.sm)
                Text(label)
                    .bookclubText(.labelSm)
                    .fixedSize(horizontal: false, vertical: true)
                Image(systemName: "chevron.down")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(accent.ink)
            .frame(minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .disabled(model.isWorking || annotation == nil)
        .accessibilityLabel(copy.bookNoteAudienceChange)
        .accessibilityValue(copy.bookNoteAudienceAccessibility(label))
        .accessibilityIdentifier("note.audience.\(annotation?.annotationId ?? "legacy")")
    }
}
