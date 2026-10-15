import SwiftUI

/// One exact metadata grid for every tile. SwiftUI's `reservesSpace` still rounds a
/// one-line and a wrapped `Text` differently, so the token line heights own both rows.
struct LibraryMetadataSlot<Title: View, Author: View>: View {
    @ScaledMetric(relativeTo: .subheadline) private var titleHeight =
        BookclubTextStyle.labelBold.lineHeight * CGFloat(BookclubLibraryCardMetric.titleLineCount)
    @ScaledMetric(relativeTo: .caption) private var authorHeight =
        BookclubTextStyle.labelSm.lineHeight * CGFloat(BookclubLibraryCardMetric.authorLineCount)
    @ViewBuilder let title: () -> Title
    @ViewBuilder let author: () -> Author

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubLibraryCardMetric.metadataGap) {
            title()
                .frame(maxWidth: .infinity, alignment: .topLeading)
                .frame(height: titleHeight, alignment: .topLeading)
                .clipped()

            author()
                .frame(maxWidth: .infinity, alignment: .topLeading)
                .frame(height: authorHeight, alignment: .topLeading)
                .clipped()
        }
    }
}
