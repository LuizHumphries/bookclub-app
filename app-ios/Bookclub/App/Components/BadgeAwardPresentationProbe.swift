import SwiftUI
import UIKit

/// A UIKit lifecycle probe gates the shell's award overlay until every native sheet
/// owned by a descendant has finished dismissing. It does not present or dismiss
/// anything itself; the shell keeps ownership of the award surface.
struct BadgeAwardPresentationProbe: UIViewControllerRepresentable {
    let isWaiting: Bool
    let onReady: () -> Void

    @MainActor
    func makeUIViewController(context: Context) -> BadgeAwardPresentationProbeController {
        let controller = BadgeAwardPresentationProbeController()
        controller.configure(isWaiting: isWaiting, onReady: onReady)
        return controller
    }

    @MainActor
    func updateUIViewController(
        _ controller: BadgeAwardPresentationProbeController,
        context: Context
    ) {
        controller.configure(isWaiting: isWaiting, onReady: onReady)
    }

    @MainActor
    static func dismantleUIViewController(
        _ controller: BadgeAwardPresentationProbeController,
        coordinator: ()
    ) {
        controller.stop()
    }
}

@MainActor
final class BadgeAwardPresentationProbeController: UIViewController {
    private var isWaiting = false
    private var onReady: (() -> Void)?
    private var hasSignalledReady = false
    private var checkTask: Task<Void, Never>?
    private var retryTask: Task<Void, Never>?

    override func loadView() {
        let view = UIView()
        view.backgroundColor = .clear
        view.isUserInteractionEnabled = false
        self.view = view
    }

    override func viewDidAppear(_ animated: Bool) {
        super.viewDidAppear(animated)
        checkPresentationAvailability()
    }

    func configure(isWaiting: Bool, onReady: @escaping () -> Void) {
        self.onReady = onReady
        if self.isWaiting != isWaiting {
            self.isWaiting = isWaiting
            hasSignalledReady = false
        }
        if isWaiting {
            scheduleCheck()
        } else {
            checkTask?.cancel()
            checkTask = nil
            stopRetry()
        }
    }

    func stop() {
        checkTask?.cancel()
        checkTask = nil
        stopRetry()
        onReady = nil
    }

    private func scheduleCheck() {
        guard checkTask == nil else { return }
        checkTask = Task { @MainActor [weak self] in
            await Task.yield()
            guard !Task.isCancelled else { return }
            self?.checkPresentationAvailability()
            self?.checkTask = nil
        }
    }

    private func checkPresentationAvailability() {
        guard isWaiting, !hasSignalledReady else { return }
        guard let window = viewIfLoaded?.window,
              let root = window.rootViewController,
              root.viewIfLoaded?.window != nil else {
            scheduleRetry()
            return
        }

        if root.presentedViewController == nil {
            hasSignalledReady = true
            onReady?()
        } else {
            scheduleRetry()
        }
    }

    private func scheduleRetry() {
        guard retryTask == nil, isWaiting else { return }
        retryTask = Task { @MainActor [weak self] in
            while let self, self.isWaiting, !self.hasSignalledReady {
                try? await Task.sleep(
                    for: .milliseconds(Int64(BookclubMotion.durationFast * 1_000))
                )
                guard !Task.isCancelled else { return }
                self.checkPresentationAvailability()
            }
            self?.retryTask = nil
        }
    }

    private func stopRetry() {
        retryTask?.cancel()
        retryTask = nil
    }
}
