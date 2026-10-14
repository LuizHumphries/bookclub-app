import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubImagePicker: View {
    let copy: BookclubCopy
    @Binding var selectedItem: PhotosPickerItem?
    let localImage: UIImage?
    let remoteImage: String?
    let errorMessage: String?
    let onRemove: () -> Void

    private var remoteUIImage: UIImage? { remoteImage?.bookclubImage }
    private var remoteURL: URL? { remoteImage?.bookclubImageURL }
    private var hasImage: Bool { localImage != nil || remoteImage != nil }

    var body: some View {
        let pickerTitle = hasImage ? copy.clubImageChange : copy.clubImageAdd

        BookclubCard(padding: BookclubSpace.cardPadding) {
            HStack(alignment: .center, spacing: BookclubSpace.gutter) {
                preview
                    .frame(width: BookclubSpace.controlHeight, height: BookclubSpace.controlHeight)
                    .clipShape(RoundedRectangle(cornerRadius: BookclubRadius.sm, style: .continuous))

                VStack(alignment: .leading, spacing: BookclubSpace.s1) {
                    Text(copy.clubImageLabel)
                        .bookclubText(.labelBold)
                        .foregroundStyle(BookclubColor.onSurfaceVariant)

                    HStack(spacing: BookclubSpace.stackSm) {
                        PhotosPicker(
                            selection: $selectedItem,
                            matching: .images,
                            preferredItemEncoding: .current,
                            photoLibrary: .shared()
                        ) {
                            ClubPhotoPickerLabel(
                                title: pickerTitle
                            )
                        }

                        if hasImage {
                            Button(copy.clubImageRemove, action: onRemove)
                                .bookclubText(.labelSm)
                                .foregroundStyle(BookclubColor.onSurfaceVariant)
                                .frame(minHeight: BookclubSpace.tapTarget)
                        }
                    }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }

            if let errorMessage {
                Text(errorMessage)
                    .bookclubText(.labelSm)
                    .foregroundStyle(BookclubColor.error)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .padding(.top, BookclubSpace.stackSm)
            }
        }
    }

    @ViewBuilder
    private var preview: some View {
        if let localImage {
            Image(uiImage: localImage)
                .resizable()
                .scaledToFill()
        } else if let remoteUIImage {
            Image(uiImage: remoteUIImage)
                .resizable()
                .scaledToFill()
        } else if let remoteURL {
            BookclubCachedRemoteImage(url: remoteURL) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                previewPlaceholder
            } failure: {
                previewPlaceholder
            }
        } else {
            previewPlaceholder
        }
    }

    private var previewPlaceholder: some View {
        Image(systemName: "photo.on.rectangle.angled")
            .bookclubIcon(BookclubIcon.md)
            .foregroundStyle(BookclubColor.primary)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(BookclubColor.primaryTint10)
    }
}
