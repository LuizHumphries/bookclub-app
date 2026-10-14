import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The native, content-sized explanation shown when a Clubs-tab create or enter action
/// reaches the Free-tier limit. Artwork is decorative; all copy and the Coming soon tag
/// remain native so they can follow language, Dynamic Type, and accessibility settings.
struct ClubCreationLimitSheet: View {
    let copy: BookclubCopy

    @Environment(\.dismiss) private var dismiss
    @State private var contentHeight: CGFloat = 0

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BookclubSpace.relatedSiblings) {
                ZStack(alignment: .topTrailing) {
                    Image("ClubLimitComingSoon")
                        .resizable()
                        .scaledToFit()
                        .frame(maxWidth: .infinity)
                        .accessibilityHidden(true)

                    HStack(spacing: BookclubSpace.micro) {
                        Image(systemName: "sparkles")
                            .bookclubIcon(BookclubIcon.xs)
                            .accessibilityHidden(true)
                        Text(copy.clubLimitSheetTag)
                            .bookclubText(.labelSm)
                    }
                    .foregroundStyle(BookclubColor.onPrimaryFixedVariant)
                    .padding(.horizontal, BookclubSpace.s1)
                    .padding(.vertical, BookclubSpace.tightGap)
                    .background(BookclubColor.primaryFixed, in: Capsule())
                    .padding(BookclubSpace.s1)
                    .accessibilityElement(children: .combine)
                }

                Text(copy.clubLimitSheetTitle)
                    .bookclubText(.headlineMd)
                    .foregroundStyle(BookclubColor.onSurface)
                    .fixedSize(horizontal: false, vertical: true)
                    .accessibilityAddTraits(.isHeader)

                Text(copy.clubLimitSheetBody)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Text(copy.clubLimitSheetTiming)
                    .bookclubText(.bodyMd)
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    .fixedSize(horizontal: false, vertical: true)

                Button {
                    dismiss()
                } label: {
                    Text(copy.clubLimitSheetCTA)
                }
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))
                .accessibilityLabel(copy.clubLimitSheetCTA)
            }
            .padding(.horizontal, BookclubSpace.pageHorizontalInset)
            .padding(.top, BookclubSpace.stackMd)
            .padding(.bottom, BookclubSpace.stackLg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background {
                GeometryReader { proxy in
                    Color.clear.preference(
                        key: ClubCreationLimitSheetContentHeightKey.self,
                        value: proxy.size.height
                    )
                }
            }
        }
        .scrollIndicators(.hidden)
        .background(BookclubColor.surface.ignoresSafeArea())
        .onPreferenceChange(ClubCreationLimitSheetContentHeightKey.self) { height in
            contentHeight = height
        }
        .bookclubContentSizedSheet(contentHeight: contentHeight)
    }
}

struct ClubCreationLimitSheetContentHeightKey: PreferenceKey {
    static let defaultValue: CGFloat = 0

    static func reduce(value: inout CGFloat, nextValue: () -> CGFloat) {
        value = max(value, nextValue())
    }
}
