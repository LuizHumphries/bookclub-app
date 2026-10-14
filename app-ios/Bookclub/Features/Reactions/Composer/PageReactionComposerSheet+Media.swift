import Foundation
import PhotosUI
import SwiftUI

/// Media import state transitions. The rules (size, MIME, normalization) live in
/// `PageReactionComposerMedia`; this extension only applies them to the draft state.
extension PageReactionComposerSheet {
    func importGIF(_ result: Result<[URL], Error>) {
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
        guard PageReactionComposerMedia.detectedImageMIME(data) == "image/gif" else {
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

    func loadPhoto(_ item: PhotosPickerItem?) {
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
            guard let normalized = PageReactionComposerMedia.normalizedPhoto(data),
                  normalized.data.count <= 1_000_000 else {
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

    func removeMedia() {
        mediaLoadGeneration += 1
        isLoadingMedia = false
        mediaData = nil
        mediaKind = nil
        mediaMIME = ""
        photoItem = nil
        mediaError = nil
    }
}
