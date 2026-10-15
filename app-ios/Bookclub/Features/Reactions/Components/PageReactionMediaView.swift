import Foundation
import ImageIO
import SwiftUI
import UIKit

/// The frame clock is kept separate from UIKit so tests can prove that an uneven GIF
/// advances according to its source delays rather than UIImageView's uniform timing.
struct PageReactionGIFFrameTimeline: Sendable, Equatable {
    let durations: [TimeInterval]

    init(durations: [TimeInterval]) {
        self.durations = durations.map { max(0.02, min($0, 10)) }
    }

    var totalDuration: TimeInterval { max(durations.reduce(0, +), 0.02) }

    func frameIndex(at elapsed: TimeInterval) -> Int {
        guard durations.count > 1 else { return 0 }
        let time = elapsed.truncatingRemainder(dividingBy: totalDuration)
        var elapsedFrame: TimeInterval = 0
        for (index, duration) in durations.enumerated() {
            elapsedFrame += duration
            if time < elapsedFrame { return index }
        }
        return durations.count - 1
    }
}

/// UIKit is used for managed GIFs because SwiftUI's `Image` does not advance an
/// `UIImage.animatedImage` frame sequence. A display-link adapter preserves each source
/// frame delay, bounds decoded thumbnails, and stops when SwiftUI removes the view.
struct PageReactionMediaView: UIViewRepresentable {
    let data: Data
    let animated: Bool

    func sizeThatFits(_ proposal: ProposedViewSize, uiView: UIImageView, context: Context) -> CGSize? {
        let image = uiView.image ?? context.coordinator.frames.first
        let aspectRatio = image.map { max($0.size.width, 1) / max($0.size.height, 1) } ?? 1
        let proposedWidth = proposal.width ?? 240
        let width = min(max(proposedWidth, 1), 320)
        let height = min(width / aspectRatio, 220)
        return CGSize(width: width, height: max(height, 80))
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> UIImageView {
        let imageView = UIImageView()
        imageView.contentMode = .scaleAspectFit
        imageView.clipsToBounds = true
        imageView.setContentHuggingPriority(.defaultLow, for: .horizontal)
        imageView.setContentCompressionResistancePriority(.defaultLow, for: .horizontal)
        context.coordinator.configure(imageView, data: data, animated: animated)
        return imageView
    }

    func updateUIView(_ imageView: UIImageView, context: Context) {
        context.coordinator.configure(imageView, data: data, animated: animated)
    }

    static func dismantleUIView(_ imageView: UIImageView, coordinator: Coordinator) {
        coordinator.stop()
    }

    @MainActor
    final class Coordinator: NSObject {
        private weak var imageView: UIImageView?
        fileprivate private(set) var frames: [UIImage] = []
        private var timeline = PageReactionGIFFrameTimeline(durations: [0.1])
        private var displayLink: CADisplayLink?
        private var startTime: CFTimeInterval = 0
        private var configuredData = Data()
        private var configuredAnimated = false

        func configure(_ imageView: UIImageView, data: Data, animated: Bool) {
            if configuredData == data, configuredAnimated == animated, self.imageView === imageView {
                return
            }
            stop()
            self.imageView = imageView
            configuredData = data
            configuredAnimated = animated
            imageView.image = nil
            frames = []
            guard animated,
                  let source = CGImageSourceCreateWithData(data as CFData, nil),
                  CGImageSourceGetCount(source) > 1 else {
                imageView.image = UIImage(data: data)
                return
            }

            let options: [CFString: Any] = [
                kCGImageSourceCreateThumbnailFromImageAlways: true,
                kCGImageSourceThumbnailMaxPixelSize: 640,
                kCGImageSourceCreateThumbnailWithTransform: true
            ]
            let frameCount = CGImageSourceGetCount(source)
            // Decode at most sixteen thumbnails (roughly 26 MB at 640² RGBA). For
            // longer GIFs, sample across the complete cycle and aggregate skipped
            // frame delays so playback never silently truncates at the first segment.
            let sampleCount = min(frameCount, 16)
            var delays: [TimeInterval] = []
            for sample in 0..<sampleCount {
                let start = sample * frameCount / sampleCount
                let end = max(start + 1, (sample + 1) * frameCount / sampleCount)
                guard let cgImage = CGImageSourceCreateThumbnailAtIndex(source, start, options as CFDictionary) else { continue }
                frames.append(UIImage(cgImage: cgImage))
                var delay: TimeInterval = 0
                for index in start..<min(end, frameCount) {
                    delay += gifFrameDelay(source, index: index)
                }
                delays.append(delay)
            }
            guard frames.count > 1, delays.count == frames.count else {
                imageView.image = frames.first ?? UIImage(data: data)
                frames = []
                return
            }
            timeline = PageReactionGIFFrameTimeline(durations: delays)
            imageView.image = frames[0]
            startTime = CACurrentMediaTime()
            let link = CADisplayLink(target: self, selector: #selector(tick(_:)))
            link.add(to: .main, forMode: .common)
            displayLink = link
        }

        private func gifFrameDelay(_ source: CGImageSource, index: Int) -> TimeInterval {
            let properties = CGImageSourceCopyPropertiesAtIndex(source, index, nil) as? [CFString: Any]
            let gif = properties?[kCGImagePropertyGIFDictionary] as? [CFString: Any]
            return (gif?[kCGImagePropertyGIFUnclampedDelayTime] as? NSNumber)?.doubleValue
                ?? (gif?[kCGImagePropertyGIFDelayTime] as? NSNumber)?.doubleValue
                ?? 0.1
        }

        func stop() {
            displayLink?.invalidate()
            displayLink = nil
        }

        @objc private func tick(_ link: CADisplayLink) {
            guard let imageView, !frames.isEmpty else { return }
            imageView.image = frames[timeline.frameIndex(at: CACurrentMediaTime() - startTime)]
        }

    }
}
