import CoreGraphics
import SwiftUI
import UIKit
import XCTest
@testable import Bookclub

@MainActor
private final class SilentAccessibilityAnnouncer: AccessibilityAnnouncing {
    func announce(_ message: String) {}
}

private struct BadgeFixtureDocument: Decodable {
    let responses: [String: BadgesResponse]
}

@MainActor
private struct FixtureBadgesService: BadgesFetching {
    let response: BadgesResponse

    func getBadges() async throws -> BadgesResponse {
        response
    }
}

@MainActor
private final class MutableBadgePresentationService: BadgesFetching {
    var response: BadgesResponse

    init(response: BadgesResponse) {
        self.response = response
    }

    func getBadges() async throws -> BadgesResponse {
        response
    }
}

@MainActor
private final class BadgeAwardPresentationObservation {
    var visibleBatches: [[String]] = []
    var appearedIDs: [String] = []
    var dismissalBatches: [[String]] = []
    var requestDone: (() -> Void)?
}

@MainActor
private struct BadgeAwardPresentationRegressionHarness: View {
    let store: BadgesStore
    let copy: BookclubCopy
    let observation: BadgeAwardPresentationObservation

    @State private var awardPresentationReady = false
    @State private var isExistingSheetPresented = true

    var body: some View {
        Color.clear
            .background {
                BadgeAwardPresentationProbe(
                    isWaiting: store.isAwardPresented && !awardPresentationReady,
                    onReady: { awardPresentationReady = true }
                )
                .frame(width: 0, height: 0)
            }
            .sheet(isPresented: $isExistingSheetPresented) {
                Text("Existing native sheet")
            }
            .accessibilityHidden(store.isAwardPresented && awardPresentationReady)
            .overlay { awardOverlay }
    }

    @ViewBuilder
    private var awardOverlay: some View {
        if store.isAwardPresented, awardPresentationReady, !store.awardQueue.isEmpty {
            BadgeAwardModal(
                items: store.awardQueue,
                copy: copy,
                onPageAppeared: { id in
                    observation.appearedIDs.append(id)
                    store.awardDidAppear(id)
                },
                onDone: dismissAwards
            )
            .onAppear {
                observation.visibleBatches.append(store.awardQueue.map(\.id))
                observation.requestDone = { dismissAwards(ids: store.awardQueue.map(\.id)) }
            }
        }
    }

    private func dismissAwards(ids: [String]) {
        observation.dismissalBatches.append(ids)
        awardPresentationReady = false
        store.dismissAwardPresentation(ids: ids)
        store.advanceAwardQueue()
    }
}

@MainActor
private final class ReactionComposerPresentationModel: ObservableObject {
    @Published var isPresented = false
    @Published var detent: PresentationDetent = .large
}

@MainActor
private struct ReactionComposerPresentationHarness: View {
    @ObservedObject var model: ReactionComposerPresentationModel
    let option: ClubBookAudienceOption

    var body: some View {
        Color.clear
            .sheet(isPresented: $model.isPresented) {
                PageReactionComposerSheet(
                    copy: BookclubCopy(language: .englishUS),
                    audienceOptions: [option],
                    audienceOptionsLoading: false,
                    audienceOptionsLoaded: true,
                    audienceOptionsError: nil,
                    onRetryAudience: {},
                    isSaving: false,
                    errorMessage: nil,
                    pageCount: 448,
                    onPublish: { _, _, _, _ in }
                )
                .bookclubSheet([.medium, .large], selection: $model.detent)
            }
    }
}

@MainActor
final class ParityViewTests: XCTestCase {
    private let canvas = CGSize(width: 393, height: 852)

    func testLibraryGridCoverSlotIgnoresRemoteImageAspectRatio() async throws {
        let coverURL = try XCTUnwrap(URL(string: "https://bookclub.invalid/wide-cover.png"))
        let wideImage = UIGraphicsImageRenderer(size: CGSize(width: 300, height: 400)).image { context in
            UIColor.systemPink.setFill()
            context.fill(CGRect(x: 0, y: 0, width: 300, height: 400))
        }
        BookclubImageCache.shared.insert(wideImage, for: coverURL)

        let observation = LibraryGeometryObservation()
        let host = UIHostingController(
            rootView: LibraryCoverGeometryProbe(coverURL: coverURL) { observation.sizes = $0 }
                .frame(width: 353)
        )
        host.view.frame = CGRect(x: 0, y: 0, width: 353, height: 320)
        let window = UIWindow(frame: host.view.frame)
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer { window.isHidden = true }

        host.view.layoutIfNeeded()
        await Task.yield()
        await Task.yield()
        host.view.layoutIfNeeded()

        let remote = try XCTUnwrap(observation.sizes["remote"])
        let placeholder = try XCTUnwrap(observation.sizes["placeholder"])
        XCTAssertEqual(remote.width, placeholder.width, accuracy: 0.5)
        XCTAssertEqual(remote.height, placeholder.height, accuracy: 0.5)
        XCTAssertEqual(remote.width / remote.height, 2.0 / 3.0, accuracy: 0.01)
    }

    func testCachedRemoteImageUsesCachedArtworkOnFirstRenderAndWhenRecreated() throws {
        let url = try XCTUnwrap(URL(string: "https://bookclub.invalid/runtime-cache-first-render.png"))
        let cached = solidImage(
            color: UIColor(red: 0.08, green: 0.78, blue: 0.28, alpha: 1),
            size: remoteImageSize
        )
        BookclubImageCache.shared.insert(cached, for: url)

        var selectedImages: [UIImage] = []
        var placeholderCount = 0
        let recordSelection = { selectedImages.append($0) }
        let recordPlaceholder = { placeholderCount += 1 }

        let first = makeRemoteImageWindow(
            url: url,
            onCachedImage: recordSelection,
            onPlaceholder: recordPlaceholder
        )
        XCTAssertEqual(placeholderCount, 0, "A cached first render must not invoke the placeholder")
        XCTAssertTrue(selectedImages.first === cached, "The first body pass should select the cached artwork")
        let firstRender = renderRemoteImage(host: first.host)
        assertDominantChannel(
            in: firstRender,
            expected: .green,
            message: "A cached image should replace the placeholder in the first body pass"
        )

        let recreated = makeRemoteImageWindow(
            url: url,
            onCachedImage: recordSelection,
            onPlaceholder: recordPlaceholder
        )
        defer {
            first.window.isHidden = true
            recreated.window.isHidden = true
        }
        XCTAssertEqual(placeholderCount, 0, "A recreated cached view must not invoke the placeholder")
        XCTAssertTrue(selectedImages.last === cached, "A recreated view should select the cached artwork immediately")
        let recreatedRender = renderRemoteImage(host: recreated.host)
        assertDominantChannel(
            in: recreatedRender,
            expected: .green,
            message: "Recreated views should render the same cached image immediately"
        )
    }

    func testCachedRemoteImageUsesReplacementCacheEntryWhenURLChanges() throws {
        let firstURL = try XCTUnwrap(URL(string: "https://bookclub.invalid/runtime-cache-first-url.png"))
        let secondURL = try XCTUnwrap(URL(string: "https://bookclub.invalid/runtime-cache-second-url.png"))
        let firstImage = solidImage(
            color: UIColor(red: 0.08, green: 0.78, blue: 0.28, alpha: 1),
            size: remoteImageSize
        )
        let secondImage = solidImage(
            color: UIColor(red: 0.10, green: 0.28, blue: 0.88, alpha: 1),
            size: remoteImageSize
        )
        BookclubImageCache.shared.insert(firstImage, for: firstURL)
        BookclubImageCache.shared.insert(secondImage, for: secondURL)

        var selectedImages: [UIImage] = []
        let recordSelection = { selectedImages.append($0) }

        let hosted = makeRemoteImageWindow(url: firstURL, onCachedImage: recordSelection)
        defer { hosted.window.isHidden = true }
        XCTAssertTrue(selectedImages.first === firstImage, "The initial URL should select its cached artwork")
        assertDominantChannel(
            in: renderRemoteImage(host: hosted.host),
            expected: .green,
            message: "The initial URL should render its cached artwork"
        )

        let selectionsBeforeURLChange = selectedImages.count
        hosted.host.rootView = remoteImageRoot(url: secondURL, onCachedImage: recordSelection)
        hosted.host.view.setNeedsLayout()
        hosted.host.view.layoutIfNeeded()

        XCTAssertGreaterThan(selectedImages.count, selectionsBeforeURLChange)
        XCTAssertTrue(
            selectedImages.dropFirst(selectionsBeforeURLChange).first === secondImage,
            "A URL change should select the replacement cache entry in its first body pass"
        )

        assertDominantChannel(
            in: renderRemoteImage(host: hosted.host),
            expected: .blue,
            message: "Changing URL identity should render the replacement cache entry"
        )
    }

    private enum DominantChannel {
        case green
        case blue
    }

    private let remoteImageSize = CGSize(width: 24, height: 24)
    private let remoteImageCanvasSize = CGSize(width: 120, height: 120)

    private func makeRemoteImageWindow(
        url: URL,
        onCachedImage: @escaping (UIImage) -> Void = { _ in },
        onPlaceholder: @escaping () -> Void = {}
    ) -> (host: UIHostingController<RemoteImageProbeRoot>, window: UIWindow) {
        let host = UIHostingController(
            rootView: remoteImageRoot(
                url: url,
                onCachedImage: onCachedImage,
                onPlaceholder: onPlaceholder
            )
        )
        host.view.frame = CGRect(origin: .zero, size: remoteImageCanvasSize)
        host.view.backgroundColor = .black

        let window = UIWindow(frame: host.view.frame)
        window.rootViewController = host
        window.makeKeyAndVisible()
        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        return (host, window)
    }

    private func remoteImageRoot(
        url: URL,
        onCachedImage: @escaping (UIImage) -> Void = { _ in },
        onPlaceholder: @escaping () -> Void = {}
    ) -> RemoteImageProbeRoot {
        RemoteImageProbeRoot(
            url: url,
            onCachedImage: onCachedImage,
            onPlaceholder: onPlaceholder
        )
    }

    private func renderRemoteImage(host: UIHostingController<RemoteImageProbeRoot>) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        let image = UIGraphicsImageRenderer(size: remoteImageCanvasSize, format: format).image { _ in
            guard host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: false) else {
                host.view.layer.render(in: UIGraphicsGetCurrentContext()!)
                return
            }
        }
        return image
    }

    private func assertDominantChannel(
        in image: UIImage,
        expected: DominantChannel,
        message: String
    ) {
        let attachment = XCTAttachment(image: image)
        attachment.name = "remote-image-probe"
        attachment.lifetime = .keepAlways
        add(attachment)

        guard let cgImage = image.cgImage,
              let bytes = try? rgbaBytes(cgImage) else {
            XCTFail("Could not inspect rendered remote image: \(message)")
            return
        }

        var strongestExpected = 0
        for offset in stride(from: 0, to: bytes.count, by: 4) {
            let red = Int(bytes[offset])
            let green = Int(bytes[offset + 1])
            let blue = Int(bytes[offset + 2])
            switch expected {
            case .green where green > red + 40 && green > blue + 40:
                strongestExpected = max(strongestExpected, green)
            case .blue where blue > red + 40 && blue > green + 40:
                strongestExpected = max(strongestExpected, blue)
            default:
                break
            }
        }
        switch expected {
        case .green:
            XCTAssertGreaterThan(strongestExpected, 180, message)
        case .blue:
            XCTAssertGreaterThan(strongestExpected, 180, message)
        }
    }

    private func solidImage(color: UIColor, size: CGSize) -> UIImage {
        UIGraphicsImageRenderer(size: size).image { _ in
            color.setFill()
            UIRectFill(CGRect(origin: .zero, size: size))
        }
    }

    func testLibraryGridCardsAlignAcrossOneAndTwoLineTitles() async throws {
        let entries = makeLibraryAlignmentStore().books
        let singleLine = try XCTUnwrap(entries.first)
        let twoLines = try XCTUnwrap(entries.dropFirst().first)

        let observation = LibraryGeometryObservation()
        let host = UIHostingController(
            rootView: LibraryTileGeometryProbe(
                first: singleLine,
                second: twoLines,
                onChange: { observation.sizes = $0 }
            )
            .frame(width: 353)
        )
        host.view.frame = CGRect(x: 0, y: 0, width: 353, height: 500)
        let window = UIWindow(frame: host.view.frame)
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer { window.isHidden = true }

        host.view.layoutIfNeeded()
        await Task.yield()
        await Task.yield()
        host.view.layoutIfNeeded()

        let first = try XCTUnwrap(observation.sizes["single-line"])
        let second = try XCTUnwrap(observation.sizes["two-lines"])
        XCTAssertEqual(first.height, second.height, accuracy: 0.1)
    }

    func testIOSPageClaimsFullViewportForSparseDestination() throws {
        let content = AnyView(
            ZStack {
                // Deliberately loud host paint: any horizontal strip means the
                // page shrink-wrapped its content instead of owning the route.
                Color(red: 1, green: 0, blue: 1)
                BookclubPage(
                    flow: .page,
                    backdrop: .none,
                    topPadding: BookclubSpace.zero,
                    bottomPadding: BookclubSpace.s1
                ) {
                    Text("Leitura compartilhada")
                        .bookclubText(.headlineMd)
                }
            }
        )

        let image = try XCTUnwrap(try render(language: .portugueseBR, theme: .dark, content: content).cgImage)
        let bytes = try rgbaBytes(image)
        let sampleY = image.height / 2
        for sampleX in [2, image.width - 3] {
            let offset = (sampleY * image.width + sampleX) * 4
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset]) - 0x12), 2)
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset + 1]) - 0x14), 2)
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset + 2]) - 0x16), 2)
        }
    }

    func testIOSReactionComposerSheetPresentsLargeAndCanReopen() async throws {
        let model = ReactionComposerPresentationModel()
        let option = ClubBookAudienceOption(
            clubID: "composer-presentation-club",
            clubName: "After Hours",
            clubBookID: "composer-presentation-club-book",
            bookID: "composer-presentation-book"
        )
        let host = UIHostingController(
            rootView: ReactionComposerPresentationHarness(model: model, option: option)
                .frame(width: canvas.width, height: canvas.height)
        )
        host.view.frame = CGRect(origin: .zero, size: canvas)
        host.view.backgroundColor = UIColor(BookclubColor.surface)
        let window = UIWindow(frame: CGRect(origin: .zero, size: canvas))
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer {
            host.dismiss(animated: false)
            window.isHidden = true
        }

        model.isPresented = true
        let firstSheet = try await waitForPresentedViewController(from: host)
        let firstPresentation = try XCTUnwrap(firstSheet.sheetPresentationController)
        XCTAssertTrue(firstPresentation.detents.map(\.identifier).contains(.large))
        XCTAssertEqual(firstPresentation.selectedDetentIdentifier, .large)
        XCTAssertGreaterThan(firstSheet.view.frame.height, canvas.height * 0.7)

        model.isPresented = false
        firstSheet.dismiss(animated: false)
        try await Task.sleep(for: .milliseconds(80))
        XCTAssertNil(presentedViewController(from: host))

        model.detent = .large
        model.isPresented = true
        let reopenedSheet = try await waitForPresentedViewController(from: host)
        let reopenedPresentation = try XCTUnwrap(reopenedSheet.sheetPresentationController)
        XCTAssertEqual(reopenedPresentation.selectedDetentIdentifier, .large)
    }

    func testIOSBadgeSheetPresentsExpandedAndCanReopen() async throws {
        let store = try await makeBadgeStore(responseName: "partialEarned")
        let defaults = try XCTUnwrap(UserDefaults(suiteName: "ParityViewTests.badges-sheet-presentation"))
        defaults.removePersistentDomain(forName: "ParityViewTests.badges-sheet-presentation")
        let settings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent("bookclub-parity-badges-sheet", isDirectory: true)
            )
        )
        settings.setLanguage(.englishUS)
        settings.theme = .light
        let toastCenter = BookclubToastCenter(announcer: SilentAccessibilityAnnouncer())
        let content = BadgesView(store: store)
        .environment(settings)
        .environment(toastCenter)
        .environment(\.locale, AppLanguage.englishUS.locale)
        .preferredColorScheme(.light)
        .frame(width: canvas.width, height: canvas.height, alignment: .top)
        .background(BookclubColor.surface)
        let host = UIHostingController(rootView: content)
        host.view.frame = CGRect(origin: .zero, size: canvas)
        host.view.backgroundColor = UIColor(BookclubColor.surface)
        let window = UIWindow(frame: CGRect(origin: .zero, size: canvas))
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer {
            host.dismiss(animated: false)
            window.isHidden = true
        }

        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        XCTAssertNil(
            presentedViewController(from: host),
            "The collection route must begin unselected and compact"
        )

        store.select("library_books_5")
        let firstSheet = try await waitForPresentedViewController(from: host)
        let sheetPresentation = try XCTUnwrap(firstSheet.sheetPresentationController)
        XCTAssertFalse(
            sheetPresentation.detents.map(\.identifier).contains(.large),
            "Badge detail should use a fitted height rather than the large detent"
        )
        let minimumDetailHeight = BookclubMotion.badgeExpandedArt
            + BookclubSpace.controlHeight
            + BookclubSpace.stackLg
            + BookclubSpace.pageSection
        XCTAssertGreaterThanOrEqual(
            firstSheet.view.frame.height,
            minimumDetailHeight - 1,
            "The fitted detail sheet must contain the artwork and close affordance"
        )
        XCTAssertLessThan(
            firstSheet.view.frame.height,
            canvas.height * 0.8,
            "Normal text badge detail should remain visibly shorter than a large sheet"
        )

        firstSheet.dismiss(animated: false)
        try await Task.sleep(for: .milliseconds(80))
        XCTAssertNil(store.selectedItem)
        XCTAssertNil(presentedViewController(from: host))

        store.select("library_books_5")
        let reopenedSheet = try await waitForPresentedViewController(from: host)
        XCTAssertLessThan(reopenedSheet.view.frame.height, canvas.height * 0.8)
    }

    func testIOSBadgeAwardWaitsForExistingNativeSheetAndAdvancesQueue() async throws {
        let first = BadgeDefinition(
            id: "first_book_added",
            family: .firstEvents,
            title: "First book added",
            description: "Add your first book to your library.",
            threshold: nil,
            earnedAt: nil
        )
        let second = BadgeDefinition(
            id: "first_book_completed",
            family: .firstEvents,
            title: "First book completed",
            description: "Complete your first personal reading.",
            threshold: nil,
            earnedAt: nil
        )
        let service = MutableBadgePresentationService(response: BadgesResponse(
            items: [first, second],
            families: []
        ))
        let store = BadgesStore(service: service)
        await store.refresh()
        let observation = BadgeAwardPresentationObservation()

        let host = UIHostingController(
            rootView: BadgeAwardPresentationRegressionHarness(
                store: store,
                copy: BookclubCopy(language: .englishUS),
                observation: observation
            )
            .environment(\.scenePhase, .active)
        )
        host.view.frame = CGRect(origin: .zero, size: canvas)
        let window = UIWindow(frame: CGRect(origin: .zero, size: canvas))
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer {
            host.dismiss(animated: false)
            window.isHidden = true
        }

        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        let existingSheet = try await waitForPresentedViewController(from: host)

        let earnedFirst = BadgeDefinition(
            id: first.id,
            family: first.family,
            title: first.title,
            description: first.description,
            threshold: first.threshold,
            earnedAt: "2026-09-09T12:00:00Z"
        )
        let earnedSecond = BadgeDefinition(
            id: second.id,
            family: second.family,
            title: second.title,
            description: second.description,
            threshold: second.threshold,
            earnedAt: "2026-09-09T12:01:00Z"
        )
        service.response = BadgesResponse(items: [earnedFirst, earnedSecond], families: [])
        await store.refresh()

        XCTAssertTrue(store.isAwardPresented)
        XCTAssertEqual(store.currentAward?.id, first.id)
        XCTAssertIdentical(presentedViewController(from: host), existingSheet)

        existingSheet.dismiss(animated: false)
        try await waitForAwardOverlay(
            store: store,
            from: host,
            observation: observation
        )
        XCTAssertEqual(store.currentAward?.id, first.id)
        XCTAssertNil(
            presentedViewController(from: host),
            "The award celebration is a shell overlay, not a second native presentation"
        )
        XCTAssertEqual(observation.visibleBatches, [[first.id, second.id]])
        XCTAssertEqual(observation.appearedIDs, [first.id])

        observation.requestDone?()
        try await waitForAwardDismissal(store: store, observation: observation)
        XCTAssertEqual(observation.dismissalBatches, [[first.id, second.id]])
        XCTAssertTrue(store.awardQueue.isEmpty)
        XCTAssertFalse(store.isAwardPresented)

        let third = BadgeDefinition(
            id: "library_books_2",
            family: .libraryMilestones,
            title: "Two books in your library",
            description: "Add two books to your library.",
            threshold: 2,
            earnedAt: "2026-09-09T12:02:00Z"
        )
        service.response = BadgesResponse(items: [earnedFirst, earnedSecond, third], families: [])
        await store.refresh()
        try await waitForAwardOverlay(
            store: store,
            from: host,
            observation: observation,
            visibleBatchCount: 2
        )
        XCTAssertEqual(observation.visibleBatches.last, [third.id])
        XCTAssertTrue(store.isAwardPresented)
    }

    func testIOSNoEarnedHomeBadgePreviewCyclesDecorativeArtwork() async throws {
        let store = try await makeBadgeStore(responseName: "zeroEarned")
        XCTAssertTrue(store.items.allSatisfy { $0.earnedAt == nil })
        XCTAssertNil(store.featuredItem)

        let defaults = try XCTUnwrap(UserDefaults(suiteName: "ParityViewTests.badges-home-cycle"))
        defaults.removePersistentDomain(forName: "ParityViewTests.badges-home-cycle")
        let settings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory
                    .appendingPathComponent("bookclub-parity-badges-home-cycle", isDirectory: true)
            )
        )
        settings.setLanguage(.portugueseBR)
        settings.theme = .light
        let toastCenter = BookclubToastCenter(announcer: SilentAccessibilityAnnouncer())
        let content = BookclubPage(flow: .page, backdrop: .home, topPadding: BookclubSpace.s2) {
            BadgesHomePreview(
                store: store,
                copy: BookclubCopy(language: .portugueseBR),
                onOpen: {}
            )
        }
        .environment(settings)
        .environment(toastCenter)
        .environment(\.locale, AppLanguage.portugueseBR.locale)
        .environment(\.scenePhase, .active)
        .preferredColorScheme(.light)
        .frame(width: canvas.width, height: canvas.height, alignment: .top)
        .background(BookclubColor.surface)
        let host = UIHostingController(rootView: content)
        host.view.frame = CGRect(origin: .zero, size: canvas)
        host.view.backgroundColor = UIColor(BookclubColor.surface)
        host.view.overrideUserInterfaceStyle = UIUserInterfaceStyle.light
        let window = UIWindow(frame: CGRect(origin: .zero, size: canvas))
        window.rootViewController = host
        window.makeKeyAndVisible()
        defer { window.isHidden = true }

        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        let initial = renderLive(host: host)
        try await Task.sleep(for: .seconds(
            BookclubMotion.badgePreviewPauseDuration + BookclubMotion.badgeTurnDuration + 0.2
        ))
        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()
        let cycled = renderLive(host: host)
        let difference = try pixelDifference(initial, cycled)
        XCTAssertGreaterThan(
            difference.changedPixelRatio,
            0.005,
            "The no-earned Home preview should change decorative artwork after one cycle"
        )
    }

    private func waitForPresentedViewController(
        from host: UIViewController
    ) async throws -> UIViewController {
        for _ in 0..<40 {
            if let presented = presentedViewController(from: host) {
                presented.viewIfLoaded?.setNeedsLayout()
                presented.viewIfLoaded?.layoutIfNeeded()
                if presented.viewIfLoaded?.frame.height ?? 0 > 0 {
                    return presented
                }
            }
            try await Task.sleep(for: .milliseconds(50))
        }
        XCTFail("The simulator did not present the badge sheet within the test window.")
        throw NSError(domain: "ParityViewTests", code: 1)
    }

    private func presentedViewController(from root: UIViewController) -> UIViewController? {
        var current = root
        while let presented = current.presentedViewController {
            current = presented
        }
        return current === root ? nil : current
    }

    private func waitForAwardOverlay(
        store: BadgesStore,
        from host: UIViewController,
        observation: BadgeAwardPresentationObservation,
        visibleBatchCount: Int = 1
    ) async throws {
        for _ in 0..<40 {
            if store.isAwardPresented,
               !observation.visibleBatches.isEmpty,
               observation.visibleBatches.count >= visibleBatchCount,
               presentedViewController(from: host) == nil {
                return
            }
            try await Task.sleep(for: .milliseconds(50))
        }
        XCTFail("The production badge award overlay did not appear in the test window.")
        throw NSError(domain: "ParityViewTests", code: 2)
    }

    private func waitForAwardDismissal(
        store: BadgesStore,
        observation: BadgeAwardPresentationObservation
    ) async throws {
        for _ in 0..<40 {
            if !store.isAwardPresented, !observation.dismissalBatches.isEmpty {
                return
            }
            try await Task.sleep(for: .milliseconds(50))
        }
        XCTFail("The production badge award overlay did not dismiss its batch.")
        throw NSError(domain: "ParityViewTests", code: 3)
    }

    private func makeBadgeStore(responseName: String) async throws -> BadgesStore {
        let fixtureURL = URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent() // BookclubTests
            .deletingLastPathComponent() // app-ios
            .deletingLastPathComponent() // repository
            .appendingPathComponent("fixtures/product/badges-response.json")
        let document = try JSONDecoder().decode(
            BadgeFixtureDocument.self,
            from: Data(contentsOf: fixtureURL)
        )
        let response = try XCTUnwrap(document.responses[responseName])
        let store = BadgesStore(service: FixtureBadgesService(response: response))
        await store.refresh()
        return store
    }

    private func render(
        language: AppLanguage,
        theme: AppTheme,
        dynamicType: DynamicTypeSize = .large,
        content body: AnyView
    ) throws -> UIImage {
        let name = "page-sparse-viewport-probe"
        let suite = "ParityViewTests.\(name)"
        guard let defaults = UserDefaults(suiteName: suite) else {
            throw SnapshotError.couldNotCreateSettings
        }
        defaults.removePersistentDomain(forName: suite)
        let profileDirectory = FileManager.default.temporaryDirectory
            .appendingPathComponent("bookclub-parity-\(name)", isDirectory: true)
        let settings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(directory: profileDirectory)
        )
        settings.setLanguage(language)
        settings.theme = theme

        let toastCenter = BookclubToastCenter(announcer: SilentAccessibilityAnnouncer())
        let content = NavigationStack {
            body
        }
        .environment(settings)
        .environment(toastCenter)
        .environment(\.locale, language.locale)
        .dynamicTypeSize(dynamicType)
        .preferredColorScheme(theme.colorScheme)
        .frame(width: canvas.width, height: canvas.height, alignment: .top)
        .background(BookclubColor.surface)

        // ImageRenderer does not lay out ScrollView/NavigationStack-backed product pages
        // reliably off-window. A real hosting controller exercises the same UIKit/SwiftUI
        // bridge as the app and gives scroll content a concrete viewport.
        let host = UIHostingController(rootView: content)
        host.view.frame = CGRect(origin: .zero, size: canvas)
        host.view.backgroundColor = UIColor(BookclubColor.surface)
        host.view.overrideUserInterfaceStyle = theme == .dark ? .dark : .light

        let window = UIWindow(frame: CGRect(origin: .zero, size: canvas))
        window.rootViewController = host
        window.makeKeyAndVisible()
        host.view.setNeedsLayout()
        host.view.layoutIfNeeded()

        let animationsWereEnabled = UIView.areAnimationsEnabled
        UIView.setAnimationsEnabled(false)
        defer {
            UIView.setAnimationsEnabled(animationsWereEnabled)
            window.isHidden = true
        }

        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: canvas, format: format).image { _ in
            guard host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true) else {
                host.view.layer.render(in: UIGraphicsGetCurrentContext()!)
                return
            }
        }
    }

    private func renderLive(host: UIViewController) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        format.opaque = true
        return UIGraphicsImageRenderer(size: canvas, format: format).image { _ in
            guard host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true) else {
                host.view.layer.render(in: UIGraphicsGetCurrentContext()!)
                return
            }
        }
    }

    private struct Difference {
        let meanChannelDelta: Double
        let changedPixelRatio: Double
    }

    private func pixelDifference(_ expected: UIImage, _ actual: UIImage) throws -> Difference {
        guard let expectedImage = expected.cgImage, let actualImage = actual.cgImage,
              expectedImage.width == actualImage.width,
              expectedImage.height == actualImage.height else {
            throw SnapshotError.dimensionMismatch
        }

        let expectedBytes = try rgbaBytes(expectedImage)
        let actualBytes = try rgbaBytes(actualImage)
        var totalDelta: UInt64 = 0
        var changedPixels = 0
        let pixelCount = expectedImage.width * expectedImage.height

        for pixel in 0..<pixelCount {
            let offset = pixel * 4
            var pixelChanged = false
            for channel in 0..<4 {
                let delta = abs(Int(expectedBytes[offset + channel]) - Int(actualBytes[offset + channel]))
                totalDelta += UInt64(delta)
                pixelChanged = pixelChanged || delta > 2
            }
            if pixelChanged { changedPixels += 1 }
        }

        return Difference(
            meanChannelDelta: Double(totalDelta) / Double(pixelCount * 4 * 255),
            changedPixelRatio: Double(changedPixels) / Double(pixelCount)
        )
    }

    private func rgbaBytes(_ image: CGImage) throws -> [UInt8] {
        let width = image.width
        let height = image.height
        var bytes = [UInt8](repeating: 0, count: width * height * 4)
        guard let colorSpace = CGColorSpace(name: CGColorSpace.sRGB),
              let context = CGContext(
                data: &bytes,
                width: width,
                height: height,
                bitsPerComponent: 8,
                bytesPerRow: width * 4,
                space: colorSpace,
                bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
              ) else {
            throw SnapshotError.pixelDecodeFailed
        }
        context.draw(image, in: CGRect(x: 0, y: 0, width: width, height: height))
        return bytes
    }

    private enum SnapshotError: Error {
        case couldNotCreateSettings
        case dimensionMismatch
        case pixelDecodeFailed
    }

    private func makeLibraryAlignmentStore() -> LibraryStore {
        let cleanCode = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000101",
            book: makeBook(
                id: "00000000-0000-4000-8000-000000000001",
                externalID: "alignment-clean-code",
                title: "Clean Code",
                author: "Robert C. Martin",
                pages: 464
            ),
            status: .reading,
            page: 143,
            rating: 4.5,
            notes: []
        )
        let pragmaticProgrammer = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000102",
            book: makeBook(
                id: "00000000-0000-4000-8000-000000000002",
                externalID: "alignment-pragmatic-programmer",
                title: "The Pragmatic Programmer",
                author: "David Thomas, Andrew Hunt",
                pages: 352
            ),
            status: .paused,
            page: 92,
            rating: 4,
            notes: []
        )

        return LibraryStore(
            books: [cleanCode, pragmaticProgrammer],
            clubs: []
        )
    }

    private func makeBook(
        id: String,
        externalID: String,
        title: String,
        author: String,
        pages: Int
    ) -> APIBook {
        APIBook(
            id: id,
            source: "google_books",
            externalId: externalID,
            title: title,
            subtitle: nil,
            description: nil,
            authors: [author],
            pageCount: pages,
            publisher: "Fixture Press",
            publishedDate: "2024",
            mainCategory: "Fiction",
            categories: ["Fiction"],
            coverImageUrl: nil,
            language: "en",
            averageRating: nil,
            ratingsCount: nil
        )
    }

    private func makeLibraryBook(
        userBookID: String,
        book: APIBook,
        status: ReadingStatus?,
        page: Int,
        rating: Double?,
        notes: [String]
    ) -> LibraryBook {
        let userBook = APIUserBook(
            id: userBookID,
            origin: "personal",
            rating: rating,
            notes: notes,
            createdAt: "2026-07-01T12:00:00Z",
            updatedAt: "2026-08-20T12:00:00Z",
            book: book
        )
        guard let status else { return LibraryBook(userBook: userBook, record: nil) }
        let record = APIReadingRecord(
            id: userBookID.replacingOccurrences(of: "000101", with: "000301"),
            userBookId: userBookID,
            status: status,
            currentPage: page,
            totalPagesSnapshot: book.pageCount,
            startedAt: "2026-08-01T12:00:00Z",
            completedAt: status == .completed ? "2026-08-18T12:00:00Z" : nil,
            updatedAt: "2026-08-20T12:00:00Z",
            book: book
        )
        return LibraryBook(userBook: userBook, record: record, history: [record])
    }
}

@MainActor
private final class LibraryGeometryObservation {
    var sizes: [String: CGSize] = [:]
}

private struct LibraryGeometrySizePreferenceKey: PreferenceKey {
    static let defaultValue: [String: CGSize] = [:]

    static func reduce(value: inout [String: CGSize], nextValue: () -> [String: CGSize]) {
        value.merge(nextValue(), uniquingKeysWith: { _, latest in latest })
    }
}

private struct LibraryCoverGeometryProbe: View {
    let coverURL: URL
    let onChange: ([String: CGSize]) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: BookclubSpace.stackSm) {
            column(id: "remote", url: coverURL)
            column(id: "placeholder", url: nil)
        }
        .onPreferenceChange(LibraryGeometrySizePreferenceKey.self, perform: onChange)
    }

    private func column(id: String, url: URL?) -> some View {
        VStack {
            BookclubCover(title: "Fixture", url: url, size: .md, fillsWidth: true)
                .background {
                    GeometryReader { proxy in
                        Color.clear.preference(
                            key: LibraryGeometrySizePreferenceKey.self,
                            value: [id: proxy.size]
                        )
                    }
                }
                .padding(.horizontal, BookclubSpace.stackSm)
        }
        .frame(maxWidth: .infinity)
    }
}

private struct RemoteImageProbeRoot: View {
    let url: URL
    let onCachedImage: (UIImage) -> Void
    let onPlaceholder: () -> Void

    var body: some View {
        ZStack(alignment: .topLeading) {
            BookclubCachedRemoteImage(url: url) { image in
                let _ = onCachedImage(image)
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                let _ = onPlaceholder()
                Color(red: 0.92, green: 0.10, blue: 0.10)
            } failure: {
                Color(red: 0.92, green: 0.58, blue: 0.08)
            }
            .frame(width: 24, height: 24)
        }
        .frame(width: 120, height: 120, alignment: .topLeading)
        .background(Color.black)
    }
}

private struct LibraryTileGeometryProbe: View {
    let first: LibraryBook
    let second: LibraryBook
    let onChange: ([String: CGSize]) -> Void

    var body: some View {
        HStack(alignment: .top, spacing: BookclubLibraryCardMetric.gridGap) {
            measuredTile(id: "single-line", entry: first)
            measuredTile(id: "two-lines", entry: second)
        }
        .onPreferenceChange(LibraryGeometrySizePreferenceKey.self, perform: onChange)
    }

    private func measuredTile(id: String, entry: LibraryBook) -> some View {
        LibraryTile(
            entry: entry,
            copy: BookclubCopy(language: .englishUS),
            namespace: nil,
            onOpen: {}
        )
        .frame(maxWidth: .infinity)
        .background {
            GeometryReader { proxy in
                Color.clear.preference(
                    key: LibraryGeometrySizePreferenceKey.self,
                    value: [id: proxy.size]
                )
            }
        }
    }
}
