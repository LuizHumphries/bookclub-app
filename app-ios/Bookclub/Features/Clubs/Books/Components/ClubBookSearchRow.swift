import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookSearchRow: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAlreadyAdded: Bool
    let isAdding: Bool
    let isAddInFlight: Bool
    let addActionLabel: String?
    let onAdd: () -> Void
    let onDetails: () -> Void

    @ViewBuilder private var statusControl: some View {
        if isAlreadyAdded {
            HStack(spacing: BookclubSpace.s1) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.sm)
                Text(copy.clubBookAlreadyAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView()
                .tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(action: onAdd) {
                Text(addActionLabel ?? copy.clubAddBookAction)
                    .lineLimit(1)
                    .minimumScaleFactor(0.7)
                    .allowsTightening(true)
            }
            .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
            .disabled(isAddInFlight)
        } else {
            Text(copy.clubBookNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }

    private var detailsButton: some View {
        Button(action: onDetails) {
            HStack(spacing: BookclubSpace.micro) {
                Text(copy.clubBookDetailsAction)
                    .bookclubText(.labelBold)
                Image(systemName: "chevron.right")
                    .bookclubIcon(BookclubIcon.sm)
            }
            .foregroundStyle(BookclubColor.onSurface)
            .frame(minWidth: BookclubSpace.tapTarget, minHeight: BookclubSpace.tapTarget)
            .contentShape(Rectangle())
        }
        .buttonStyle(BookclubPressStyle())
        .accessibilityIdentifier("club.book-picker.details.\(item.id)")
    }

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                BookclubCover(title: item.title, url: item.coverURL, size: .md)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(item.title)
                        .bookclubText(.headlineSm)
                        .foregroundStyle(BookclubColor.onSurface)
                        .fixedSize(horizontal: false, vertical: true)

                    Text(item.authorLine)
                        .bookclubText(.labelSm)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)
                        .lineLimit(2)

                    if let community = item.communityRating {
                        BookclubCommunityRating(rating: community, language: copy.language, style: .inline)
                    }

                    // Quiet Details link on the left, status or Add on the right where the eye and thumb
                    // land; at large type sizes Add wraps under Details, still trailing.
                    ViewThatFits(in: .horizontal) {
                        HStack(spacing: BookclubSpace.gutter) {
                            detailsButton
                            Spacer(minLength: 0)
                            statusControl
                        }
                        VStack(alignment: .trailing, spacing: BookclubSpace.s1) {
                            detailsButton
                            statusControl
                        }
                        .frame(maxWidth: .infinity, alignment: .trailing)
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
    }
}
