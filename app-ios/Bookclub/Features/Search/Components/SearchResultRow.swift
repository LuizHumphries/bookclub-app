import SwiftUI

struct SearchResultRow<Destination: Hashable>: View {
    let item: BookSearchItem
    let copy: BookclubCopy
    let isAdded: Bool
    let isAdding: Bool
    let isAddDisabled: Bool
    let destination: Destination
    let onAdd: () -> Void

    var body: some View {
        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .top, spacing: BookclubSpace.gutter) {
                NavigationLink(value: destination) {
                    BookclubCover(title: item.title, url: item.coverURL, size: .sm)
                }
                .buttonStyle(.plain)

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
                        NavigationLink(value: destination) {
                            VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                                Text(item.title)
                                    .bookclubText(.headlineSm)
                                    .foregroundStyle(BookclubColor.onSurface)
                                    .fixedSize(horizontal: false, vertical: true)

                                Text(item.authorLine)
                                    .bookclubText(.labelSm)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    .lineLimit(2)

                                HStack(spacing: BookclubSpace.s1) {
                                    if let pageCount = item.pageCount, pageCount > 0 {
                                        Text(copy.searchPageCount(pageCount))
                                            .bookclubText(.labelSm)
                                            .foregroundStyle(BookclubColor.onSurfaceVariant)
                                    }

                                    if let rating = item.averageRating {
                                        BookclubStatusBadge(
                                            label: formattedRating(rating),
                                            tone: .rating
                                        )
                                    }
                                }
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)

                        NavigationLink(value: destination) {
                            Image(systemName: "info.circle")
                                .bookclubIcon(BookclubIcon.md)
                                .foregroundStyle(BookclubColor.primary)
                                .frame(
                                    width: BookclubSpace.tapTarget,
                                    height: BookclubSpace.tapTarget,
                                    alignment: .top
                                )
                                .contentShape(Rectangle())
                        }
                        .buttonStyle(BookclubPressStyle())
                        .accessibilityLabel(copy.searchDetailsAction)
                    }

                    HStack(alignment: .center, spacing: BookclubSpace.stackSm) {
                        if let community = item.communityRating {
                            BookclubCommunityRating(rating: community, language: copy.language)
                        }
                        Spacer(minLength: 0)
                        addControl
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
        }
    }

    @ViewBuilder
    private var addControl: some View {
        if isAdded {
            HStack(spacing: BookclubSpace.micro) {
                Image(systemName: "checkmark.circle.fill")
                    .bookclubIcon(BookclubIcon.xs)

                Text(copy.searchAdded)
                    .bookclubText(.labelBold)
            }
            .foregroundStyle(BookclubColor.primary)
        } else if isAdding {
            ProgressView().tint(BookclubColor.primary)
        } else if item.isAddable {
            Button(copy.searchAddAction, action: onAdd)
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .sm, fullWidth: false))
                .accessibilityIdentifier("search.add.\(item.id)")
                .disabled(isAddDisabled)
        } else {
            // Nothing to offer: the endpoint only takes Google ids, and this row has none.
            Text(copy.searchNotAddable)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
        }
    }
}
