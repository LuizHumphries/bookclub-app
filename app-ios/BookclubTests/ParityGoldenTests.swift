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

private enum ClubVaultGoldenAction: Equatable {
    case pending
    case unowned
    case owned
}

@MainActor
private struct ClubVaultGoldenPresentation {
    let clubID: String
    let clubBookID: String
    let store: LibraryStore
    let service: ClubService
    let bookSearchService: BookSearchService
    let sharedEntries: [APIClubBookShared]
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
final class ParityGoldenTests: XCTestCase {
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
        let fixture = GoldenCase(
            name: "page-sparse-viewport-probe",
            language: .portugueseBR,
            theme: .dark,
            content: {
                AnyView(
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
            }
        )

        let image = try XCTUnwrap(try render(fixture).cgImage)
        let bytes = try rgbaBytes(image)
        let sampleY = image.height / 2
        for sampleX in [2, image.width - 3] {
            let offset = (sampleY * image.width + sampleX) * 4
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset]) - 0x12), 2)
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset + 1]) - 0x14), 2)
            XCTAssertLessThanOrEqual(abs(Int(bytes[offset + 2]) - 0x16), 2)
        }
    }

    func testIOSProductGoldensMatchCurrentViews() throws {
        try assertGoldens(makeCases())
    }

    func testIOSClubVaultReactionsGoldenMatchesCurrentView() throws {
        try assertGoldens(makeCases().filter { $0.name == "club-vault-reactions-en-light" })
    }

    func testIOSClubVaultPendingGoldenMatchesCurrentView() throws {
        try assertGoldens(makeHomeClubCases().filter { $0.name == "club-vault-pending-en-light" })
    }

    func testIOSReactionsGoldensMatchCurrentViews() throws {
        try assertGoldens(makeCases().filter { $0.name.hasPrefix("reactions-") })
    }

    /// Candidate renders keep a review-friendly export alongside the committed references.
    /// They exercise the production composer with seeded state so every step can be inspected
    /// without a second mock implementation.
    func testIOSReactionsComposerCurrentViewCandidates() throws {
        let directory = URL(fileURLWithPath: "/private/tmp/bookclub-reactions-composer-candidates", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        for golden in makeComposerCases() {
            let image = try render(golden)
            let data = try XCTUnwrap(image.pngData())
            try data.write(to: directory.appendingPathComponent("\(golden.name).png"), options: .atomic)
            let attachment = XCTAttachment(image: image)
            attachment.name = golden.name
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testIOSReactionsComposerGoldensMatchCurrentViews() throws {
        try assertGoldens(makeComposerCases())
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

    /// Export the two production ClubBook art contexts before an intentional baseline update.
    /// Both renders use the same fixture closures as the committed product goldens.
    func testIOSReactionArtCurrentViewCandidates() throws {
        let directory = URL(fileURLWithPath: "/private/tmp/bookclub-reactions-art-candidates", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let names = Set(["club-vault-reactions-en-light", "club-vault-pending-en-light"])
        for golden in (makeCases() + makeHomeClubCases()) where names.contains(golden.name) {
            let image = try render(golden)
            let data = try XCTUnwrap(image.pngData())
            try data.write(to: directory.appendingPathComponent("\(golden.name).png"), options: .atomic)
            let attachment = XCTAttachment(image: image)
            attachment.name = golden.name
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    /// Export the current typed Reactions feed renders to inspect visual drift before
    /// updating their reviewed references.
    func testIOSReactionFeedCurrentViewCandidates() throws {
        let directory = URL(fileURLWithPath: "/private/tmp/bookclub-reactions-feed-candidates", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let names = Set([
            "reactions-yours-en-light",
            "reactions-club-en-light",
            "reactions-yours-narrow-en-light",
            "reactions-club-narrow-en-light",
            "reactions-yours-accessibility-en-light",
            "reactions-club-accessibility-en-light",
            "reactions-club-typed-en-light",
            "reactions-club-typed-expanded-en-light"
        ])
        for golden in makeCases() where names.contains(golden.name) {
            let image = try render(golden)
            let data = try XCTUnwrap(image.pngData())
            try data.write(to: directory.appendingPathComponent("\(golden.name).png"), options: .atomic)
            let attachment = XCTAttachment(image: image)
            attachment.name = golden.name
            attachment.lifetime = .keepAlways
            add(attachment)
        }
    }

    func testIOSReactionFeedGoldensMatchCurrentViews() throws {
        let names = Set([
            "reactions-yours-en-light",
            "reactions-club-en-light",
            "reactions-yours-narrow-en-light",
            "reactions-club-narrow-en-light",
            "reactions-yours-accessibility-en-light",
            "reactions-club-accessibility-en-light",
            "reactions-club-typed-en-light",
            "reactions-club-typed-expanded-en-light"
        ])
        try assertGoldens(makeCases().filter { names.contains($0.name) })
    }

    func testIOSLandingLegalAlignmentGoldens() throws {
        try assertGoldens(makeCases().filter { $0.name.hasPrefix("auth-landing-") })
    }

    func testIOSLegalAccessGoldens() throws {
        try assertGoldens([
            GoldenCase(
                name: "auth-create-legal-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: {
                    AnyView(CreateAccountView(model: AccountViewModel(), onNavigate: { _ in }))
                }
            ),
            GoldenCase(
                name: "legal-links-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(BookclubPage(flow: .page, backdrop: .none) {
                        LegalAccessLinks(
                            legalAccess: LegalAccessConfiguration(infoDictionary: [:]),
                            copy: BookclubCopy(language: .portugueseBR)
                        )
                    })
                }
            )
        ])
    }

    func testIOSAppIconPickerGolden() throws {
        try assertGoldens([
            GoldenCase(
                name: "app-icon-picker-en-light",
                language: .englishUS,
                theme: .light,
                content: { AnyView(ParityAppIconPickerCatalog()) }
            )
        ])
    }

    func testIOSHomeClubStateGoldensMatchCurrentViews() throws {
        try assertGoldens(makeHomeClubCases())
    }

    func testIOSClubBookDeckGoldenMatchesCurrentView() throws {
        try assertGoldens([makeClubBookDeckCase()])
    }

    func testIOSSharedReadingClubBookGoldensMatchCurrentViews() throws {
        try assertGoldens(makeSharedReadingClubBookCases())
    }


    func testIOSLoadingGoldensMatchCurrentViews() throws {
        try assertGoldens(makeLoadingCases())
    }

    func testIOSPastReadsGoldensMatchCurrentViews() throws {
        try assertGoldens(makePastReadsVisualCases())
    }

    func testIOSBadgeGoldensMatchCurrentViews() async throws {
        let zeroEarned = try await makeBadgeStore(responseName: "zeroEarned")
        let partialEarned = try await makeBadgeStore(responseName: "partialEarned")
        try assertGoldens(makeBadgeCases(zeroEarned: zeroEarned, partialEarned: partialEarned))
    }

    func testIOSBadgeDetailGoldensMatchCurrentViews() async throws {
        let zeroEarned = try await makeBadgeStore(responseName: "zeroEarned")
        let partialEarned = try await makeBadgeStore(responseName: "partialEarned")
        try assertGoldens(
            makeBadgeCases(zeroEarned: zeroEarned, partialEarned: partialEarned)
                .filter { $0.name.hasPrefix("badges-detail-") }
        )
    }

    func testIOSBadgeSheetPresentsExpandedAndCanReopen() async throws {
        let store = try await makeBadgeStore(responseName: "partialEarned")
        let defaults = try XCTUnwrap(UserDefaults(suiteName: "ParityGoldenTests.badges-sheet-presentation"))
        defaults.removePersistentDomain(forName: "ParityGoldenTests.badges-sheet-presentation")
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

        let defaults = try XCTUnwrap(UserDefaults(suiteName: "ParityGoldenTests.badges-home-cycle"))
        defaults.removePersistentDomain(forName: "ParityGoldenTests.badges-home-cycle")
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
        throw NSError(domain: "ParityGoldenTests", code: 1)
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
        throw NSError(domain: "ParityGoldenTests", code: 2)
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
        throw NSError(domain: "ParityGoldenTests", code: 3)
    }

    private func makeBadgeCases(
        zeroEarned: BadgesStore,
        partialEarned: BadgesStore
    ) -> [GoldenCase] {
        let partialDetailItem = partialEarned.items.first(where: { $0.id == "library_books_5" })!
        let partialDetailProgress = partialEarned.families.first(where: { $0.family == partialDetailItem.family })
        let zeroDetailItem = zeroEarned.items.first(where: { $0.id == "duration_under_7_days" })!
        let zeroDetailProgress = zeroEarned.families.first(where: { $0.family == zeroDetailItem.family })
        let burstItems = ["first_book_added", "first_club_created", "library_books_2"]
            .compactMap { id in partialEarned.items.first(where: { $0.id == id }) }

        return [
            GoldenCase(
                name: "badges-zero-earned-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: {
                    AnyView(BadgesView(store: zeroEarned))
                }
            ),
            GoldenCase(
                name: "badges-partial-earned-en-dark",
                language: .englishUS,
                theme: .dark,
                content: {
                    AnyView(BadgesView(store: partialEarned))
                }
            ),
            GoldenCase(
                name: "home-badge-featured-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .home, topPadding: BookclubSpace.s2) {
                            BadgesHomePreview(store: partialEarned, copy: BookclubCopy(language: .englishUS), onOpen: {})
                        }
                    )
                }
            ),
            GoldenCase(
                name: "home-badge-no-earned-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .home, topPadding: BookclubSpace.s2) {
                            BadgesHomePreview(store: zeroEarned, copy: BookclubCopy(language: .portugueseBR), onOpen: {})
                        }
                    )
                }
            ),
            GoldenCase(
                name: "badges-detail-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: {
                    AnyView(BadgeDetailSheet(
                        item: zeroDetailItem,
                        familyProgress: zeroDetailProgress,
                        copy: BookclubCopy(language: .portugueseBR)
                    ))
                }
            ),
            GoldenCase(
                name: "badges-detail-large-text-dark",
                language: .portugueseBR,
                theme: .dark,
                dynamicType: .accessibility2,
                content: {
                    AnyView(BadgeDetailSheet(
                        item: partialDetailItem,
                        familyProgress: partialDetailProgress,
                        copy: BookclubCopy(language: .portugueseBR)
                    ))
                }
            ),
            GoldenCase(
                name: "badges-award-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BadgeAwardModal(
                            item: partialEarned.items.first(where: { $0.id == "first_book_added" })!,
                            copy: BookclubCopy(language: .englishUS),
                            animatesEntrance: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "badges-award-burst-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BadgeAwardModal(
                            items: burstItems,
                            copy: BookclubCopy(language: .englishUS),
                            animatesEntrance: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "badges-award-pt-large-text-dark",
                language: .portugueseBR,
                theme: .dark,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        BadgeAwardModal(
                            item: partialEarned.items.first(where: { $0.id == "library_books_2" })!,
                            copy: BookclubCopy(language: .portugueseBR),
                            animatesEntrance: false
                        )
                    )
                }
            )
        ]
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

    private func makeLoadingCases() -> [GoldenCase] {
        return [
            GoldenCase(
                name: "home-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .home, topPadding: BookclubSpace.s2) {
                        HomeLoadingState(label: copy.homeLoading)
                    })
                }
            ),
            GoldenCase(
                name: "library-loading-grid-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        LibraryLoadingState(label: copy.libraryLoading)
                    })
                }
            ),
            GoldenCase(
                name: "library-loading-list-en-dark", language: .englishUS, theme: .dark,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        LibraryLoadingState(label: copy.libraryLoading, viewMode: .list)
                    })
                }
            ),
            GoldenCase(
                name: "clubs-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        ClubsLoadingState(label: copy.clubsLoading)
                    })
                }
            ),
            GoldenCase(
                name: "club-detail-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .clubDetail, topPadding: BookclubSpace.s2) {
                        ClubDetailLoadingState(label: copy.clubLoading)
                    })
                }
            ),
            GoldenCase(
                name: "club-shared-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        SharedReadingBooksLoadingCard(label: copy.sharedReadingLoading)
                    })
                }
            ),
            GoldenCase(
                name: "search-loading-pt-large-text", language: .portugueseBR, theme: .light,
                dynamicType: .accessibility2,
                content: {
                    let copy = BookclubCopy(language: .portugueseBR)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        SearchLoadingState(label: copy.searchLoading)
                    })
                }
            ),
            GoldenCase(
                name: "club-book-picker-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        ClubBookSearchLoading(label: copy.clubLoading)
                    })
                }
            ),
            GoldenCase(
                name: "club-vault-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        ClubVaultLoadingState(label: copy.clubVaultLoading)
                    })
                }
            ),
            GoldenCase(
                name: "club-invitations-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        ClubInvitationsLoadingState(label: copy.clubInvitationsLoading)
                    })
                }
            ),
            GoldenCase(
                name: "shared-reading-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .literary, topPadding: BookclubSpace.zero) {
                        VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                            VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                                Text(copy.sharedReadingTitle)
                                    .bookclubText(.headlineMd)
                                    .foregroundStyle(BookclubColor.onSurface)
                                Text(copy.sharedReadingSubtitle)
                                    .bookclubText(.bodyMd)
                                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                            }
                            SharedReadingLoadingState(label: copy.sharedReadingLoading, canManage: true)
                        }
                    })
                }
            ),
            GoldenCase(
                name: "personal-book-loading-en-light", language: .englishUS, theme: .light,
                content: {
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        PersonalBookLoadingState(label: copy.libraryLoading)
                    })
                }
            ),
        ]
    }

    private func makePastReadsVisualCases() -> [GoldenCase] {
        let presentation = makeClubVaultPresentation(action: .unowned)
        let snapshot = presentation.service.snapshot(for: presentation.clubID)!
        let pastBook = APIClubBook(
            id: "00000000-0000-4000-8000-000000000733",
            clubId: presentation.clubID,
            state: "past_read",
            registeredAt: "2026-08-01T12:00:00Z",
            archivedAt: nil,
            pastReadAt: "2026-09-05T12:00:00Z",
            shelfGraceEndsAt: nil,
            createdAt: "2026-08-01T12:00:00Z",
            updatedAt: "2026-09-05T12:00:00Z",
            book: makeBook(
                id: "00000000-0000-4000-8000-000000000734",
                externalID: "past-reads-past",
                title: "The Dispossessed",
                author: "Ursula K. Le Guin",
                pages: 387
            )
        )
        let collectionSnapshot = ClubSnapshot(
            club: snapshot.club,
            memberships: snapshot.memberships,
            membershipPolicy: snapshot.membershipPolicy,
            clubBookPolicy: snapshot.clubBookPolicy,
            books: snapshot.books + [pastBook],
            readings: snapshot.readings
        )
        let collectionStore = presentation.store
        let searchBook = try! JSONDecoder().decode(
            BookSearchItem.self,
            from: Data(#"{"source":"google_books","externalId":"past-reads-search","title":"The Left Hand of Darkness","subtitle":null,"authors":["Ursula K. Le Guin"],"pageCount":304,"publisher":"Ace","coverImageUrl":null,"averageRating":null,"ratingsCount":null,"description":null,"publishedDate":"1969","mainCategory":null,"categories":[],"language":"en","isbn10":null,"isbn13":null}"#.utf8)
        )
        let pickerService = ClubService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
        let pickerSearchService = BookSearchService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
        let pickerPolicy = ClubBookPolicy(maxAvailableClubBooks: 4, availableClubBooks: 4)
        return [
            GoldenCase(
                name: "club-past-reads-collection-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1000),
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            BookclubSectionHeader(title: BookclubCopy(language: .englishUS).clubBooksTitle)
                            ClubBooks(
                                club: collectionSnapshot.club,
                                books: collectionSnapshot.books,
                                readings: collectionSnapshot.readings,
                                store: collectionStore,
                                copy: BookclubCopy(language: .englishUS),
                                canStartReading: true,
                                canAddBook: false,
                                onOpenBook: { _ in },
                                onAddBook: {},
                                onStartReading: { _ in },
                                onResumeReading: { _ in },
                                isShowingBookDrawer: .constant(false)
                            )
                        }
                    )
                }
            ),
            GoldenCase(
                name: "club-past-read-picker-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    AnyView(
                        ClubBookPickerView(
                            clubID: presentation.clubID,
                            service: pickerService,
                            searchService: pickerSearchService,
                            existingBookIDs: [],
                            clubBookPolicy: pickerPolicy,
                            canAddClubBook: false,
                            canAddPastRead: true,
                            onCapacityReached: {},
                            onAdded: { _ in },
                            previewResults: [searchBook],
                            previewTerm: "Ursula",
                            previewPastRead: false
                        )
                    )
                }
            )
        ]
    }

    private func assertGoldens(_ cases: [GoldenCase]) throws {
        XCTAssertFalse(cases.isEmpty)

        for golden in cases {
            try XCTContext.runActivity(named: golden.name) { _ in
                let actual = try render(golden)
                try assertOrRecord(actual, named: golden.name)
            }
        }
    }

    private struct GoldenCase {
        let name: String
        let language: AppLanguage
        let theme: AppTheme
        var dynamicType: DynamicTypeSize = .large
        var canvasSize: CGSize = CGSize(width: 393, height: 852)
        let content: () -> AnyView
    }

    private func makeCases() -> [GoldenCase] {
        let store = makeStore()
        let libraryStore = makeLibraryAlignmentStore()
        let safetyReportTarget = SafetyReportTarget.sharedNote(
            clubID: "00000000-0000-4000-8000-000000000211",
            clubBookID: "00000000-0000-4000-8000-000000000711",
            membershipID: "00000000-0000-4000-8000-000000000811",
            annotationID: "00000000-0000-4000-8000-000000000911"
        )
        let safetyReportService = ClubContractService(
            client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!)
        )
        let safetyReportReceipt = makeSafetyReportReceipt()
        var cases = [
            GoldenCase(
                name: "auth-landing-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(AccountLandingView(model: AccountViewModel(), onNavigate: { _ in }))
                }
            ),
            GoldenCase(
                name: "auth-sign-in-pt-dark",
                language: .portugueseBR,
                theme: .dark,
                content: {
                    let model = AccountViewModel()
                    model.email = "leitora@exemplo.com"
                    return AnyView(
                        SignInView(
                            model: model,
                            onNavigate: { _ in },
                            onReturnToLanding: {}
                        )
                    )
                }
            ),
            GoldenCase(
                name: "safety-report-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        SafetyReportSheet(
                            target: safetyReportTarget,
                            service: safetyReportService,
                            supportURL: URL(string: "https://bookclub.invalid/support")
                        )
                    )
                }
            ),
            GoldenCase(
                name: "safety-report-error-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        SafetyReportSheet(
                            target: safetyReportTarget,
                            service: safetyReportService,
                            supportURL: URL(string: "https://bookclub.invalid/support"),
                            initialReason: .harassment,
                            initialExplanation: "The shared notes include threatening language.",
                            initialErrorMessage: BookclubCopy(language: .englishUS).safetyReportFailed,
                            initiallyFailed: true
                        )
                    )
                }
            ),
            GoldenCase(
                name: "safety-report-submitting-pt-dark",
                language: .portugueseBR,
                theme: .dark,
                content: {
                    AnyView(
                        SafetyReportSheet(
                            target: safetyReportTarget,
                            service: safetyReportService,
                            supportURL: URL(string: "https://bookclub.invalid/support"),
                            initialReason: .privacy,
                            initialExplanation: "Esta denúncia inclui informações privadas.",
                            initiallySubmitting: true
                        )
                    )
                }
            ),
            GoldenCase(
                name: "safety-report-sent-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        SafetyReportSheet(
                            target: safetyReportTarget,
                            service: safetyReportService,
                            supportURL: URL(string: "https://bookclub.invalid/support"),
                            initialReason: .harassment,
                            initialExplanation: "As anotações compartilhadas incluem ameaças.",
                            initialReceipt: safetyReportReceipt
                        )
                    )
                }
            ),
            GoldenCase(
                name: "club-restricted-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(ParityRestrictedClubIdentityCatalog(language: .englishUS))
                }
            ),
            GoldenCase(
                name: "club-restricted-pt-dark",
                language: .portugueseBR,
                theme: .dark,
                content: {
                    AnyView(ParityRestrictedClubIdentityCatalog(language: .portugueseBR))
                }
            ),
            GoldenCase(
                name: "club-restricted-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(ParityRestrictedClubIdentityCatalog(language: .portugueseBR))
                }
            ),
            GoldenCase(
                name: "library-all-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        LibraryView(
                            store: libraryStore,
                            filter: .constant(.all),
                            onNavigate: { _ in },
                            onOpenBook: { _ in }
                        )
                    )
                }
            ),
            GoldenCase(
                name: "library-all-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        LibraryView(
                            store: libraryStore,
                            filter: .constant(.all),
                            onNavigate: { _ in },
                            onOpenBook: { _ in }
                        )
                    )
                }
            ),
            GoldenCase(
                name: "clubs-populated-en-dark",
                language: .englishUS,
                theme: .dark,
                content: {
                    AnyView(
                        ClubsView(
                            store: store,
                            invitationCoordinator: AppLinkCoordinator()
                        )
                    )
                }
            ),
            GoldenCase(
                name: "personal-book-club-tape-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(UserBookView(bookID: Self.readingUserBookID, store: store))
                }
            ),
            GoldenCase(
                name: "club-vault-reactions-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1600),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    return AnyView(
                        ClubVaultView(
                            clubID: reactionsVault.clubID,
                            clubBookID: reactionsVault.clubBookID,
                            store: reactionsVault.store,
                            service: reactionsVault.service,
                            bookSearchService: reactionsVault.bookSearchService,
                            initialSharedEntries: reactionsVault.sharedEntries
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-yours-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    let reactions = self.makeReactionsStore()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                initialScope: .yours
                            ),
                            store: reactions,
                            service: ClubService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-club-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    let reactions = self.makeReactionsStore()
                    let annotations = self.makeReactionClubAnnotations()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                clubID: reactionsVault.clubID,
                                clubBookID: reactionsVault.clubBookID,
                                initialScope: .club
                            ),
                            store: reactions,
                            service: reactionsVault.service,
                            initialClubSnapshot: reactionsVault.service.snapshot(for: reactionsVault.clubID),
                            initialClubAnnotations: annotations,
                            loadInitialClubData: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-club-typed-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    let typed = [
                        self.makePageReactionFixture(
                            id: "00000000-0000-4000-8000-000000000611",
                            page: 42,
                            text: "This sentence felt like a memory I had forgotten.",
                            membershipID: "00000000-0000-4000-8000-000000000401",
                            displayName: "Avery"
                        ),
                        self.makePageReactionFixture(
                            id: "00000000-0000-4000-8000-000000000612",
                            page: 42,
                            text: "I read this scene twice. I still cannot decide whether she was right.",
                            membershipID: "00000000-0000-4000-8000-000000000402",
                            displayName: "Jo Rivera"
                        )
                    ]
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                clubID: reactionsVault.clubID,
                                clubBookID: reactionsVault.clubBookID,
                                initialScope: .club
                            ),
                            store: reactionsVault.store,
                            service: reactionsVault.service,
                            initialClubSnapshot: reactionsVault.service.snapshot(for: reactionsVault.clubID),
                            initialClubPageReactions: typed,
                            loadInitialClubData: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-club-typed-expanded-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1600),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    let typed = [
                        self.makePageReactionFixture(
                            id: "00000000-0000-4000-8000-000000000611",
                            page: 42,
                            text: "This sentence felt like a memory I had forgotten.",
                            membershipID: "00000000-0000-4000-8000-000000000401",
                            displayName: "Avery"
                        ),
                        self.makePageReactionFixture(
                            id: "00000000-0000-4000-8000-000000000612",
                            page: 42,
                            text: "I read this scene twice. I still cannot decide whether she was right.",
                            membershipID: "00000000-0000-4000-8000-000000000402",
                            displayName: "Jo Rivera"
                        )
                    ]
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                clubID: reactionsVault.clubID,
                                clubBookID: reactionsVault.clubBookID,
                                initialScope: .club
                            ),
                            store: reactionsVault.store,
                            service: reactionsVault.service,
                            initialClubSnapshot: reactionsVault.service.snapshot(for: reactionsVault.clubID),
                            initialClubPageReactions: typed,
                            initialExpandedSectionIDs: ["42-single"],
                            loadInitialClubData: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-yours-narrow-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 320, height: 1400),
                content: {
                    let reactions = self.makeReactionsStore()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                initialScope: .yours
                            ),
                            store: reactions,
                            service: ClubService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-club-narrow-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 320, height: 1400),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    let reactions = self.makeReactionsStore()
                    let annotations = self.makeReactionClubAnnotations()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                clubID: reactionsVault.clubID,
                                clubBookID: reactionsVault.clubBookID,
                                initialScope: .club
                            ),
                            store: reactions,
                            service: reactionsVault.service,
                            initialClubSnapshot: reactionsVault.service.snapshot(for: reactionsVault.clubID),
                            initialClubAnnotations: annotations,
                            loadInitialClubData: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-yours-accessibility-en-light",
                language: .englishUS,
                theme: .light,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 1600),
                content: {
                    let reactions = self.makeReactionsStore()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                initialScope: .yours
                            ),
                            store: reactions,
                            service: ClubService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-club-accessibility-en-light",
                language: .englishUS,
                theme: .light,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 1600),
                content: {
                    let reactionsVault = self.makeClubVaultPresentation(action: .owned)
                    let reactions = self.makeReactionsStore()
                    let annotations = self.makeReactionClubAnnotations()
                    return AnyView(
                        ReactionsView(
                            route: ReactionsRoute(
                                userBookID: Self.readingUserBookID,
                                clubID: reactionsVault.clubID,
                                clubBookID: reactionsVault.clubBookID,
                                initialScope: .club
                            ),
                            store: reactions,
                            service: reactionsVault.service,
                            initialClubSnapshot: reactionsVault.service.snapshot(for: reactionsVault.clubID),
                            initialClubAnnotations: annotations,
                            loadInitialClubData: false
                        )
                    )
                }
            ),
            GoldenCase(
                name: "personal-book-club-tape-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    AnyView(UserBookView(bookID: Self.readingUserBookID, store: store))
                }
            ),
            GoldenCase(
                name: "account-pt-dark",
                language: .portugueseBR,
                theme: .dark,
                content: {
                    AnyView(
                        AccountTabView(
                            user: AuthUser(
                                id: "reader-1",
                                name: "Marina Costa",
                                email: "marina@exemplo.com",
                                emailVerified: true,
                                image: nil
                            ),
                            model: AccountTabViewModel()
                        )
                    )
                }
            ),
            GoldenCase(
                name: "account-long-name-accessibility-en-light",
                language: .englishUS,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        AccountTabView(
                            user: AuthUser(
                                id: "reader-long-name",
                                name: "Alexandria Beatrice Montgomery-Silva",
                                email: "alexandria.beatrice.montgomery-silva@example.com",
                                emailVerified: true,
                                image: nil
                            ),
                            model: AccountTabViewModel()
                        )
                    )
                }
            ),
            GoldenCase(
                name: "component-contracts-en-light",
                language: .englishUS,
                theme: .light,
                content: { AnyView(ParityComponentCatalog()) }
            ),
            GoldenCase(
                name: "club-create-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: { AnyView(CreateClubView(store: LibraryStore())) }
            ),
            GoldenCase(
                name: "club-create-rules-pt-light",
                language: .portugueseBR,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1600),
                content: { AnyView(CreateClubView(store: LibraryStore())) }
            ),
            GoldenCase(
                name: "club-create-rules-pt-large-text-dark",
                language: .portugueseBR,
                theme: .dark,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 2200),
                content: { AnyView(CreateClubView(store: LibraryStore())) }
            ),
            GoldenCase(
                name: "club-rules-info-pt-light",
                language: .portugueseBR,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 2200),
                content: {
                    AnyView(ClubRulesInfoSheet(copy: BookclubCopy(language: .portugueseBR)))
                }
            ),
            GoldenCase(
                name: "personal-book-finished-pt-light",
                language: .portugueseBR,
                theme: .light,
                content: {
                    AnyView(UserBookView(bookID: "00000000-0000-4000-8000-000000000104", store: store))
                }
            ),
            GoldenCase(
                name: "reading-feedback-en-light",
                language: .englishUS,
                theme: .light,
                content: { AnyView(ParityReadingFeedbackCatalog(language: .englishUS)) }
            ),
            GoldenCase(
                name: "reading-feedback-pt-large-text",
                language: .portugueseBR,
                theme: .dark,
                dynamicType: .accessibility2,
                content: { AnyView(ParityReadingFeedbackCatalog(language: .portugueseBR)) }
            )
        ]
        cases.append(contentsOf: makeComposerCases())
        return cases
    }

    private func makeComposerCases() -> [GoldenCase] {
        let store = makeStore()
        let book = store.books.first(where: { $0.id == Self.readingUserBookID })?.book
        let pageCount = book?.pageCount ?? 300
        let eligible = Array(store.clubs.prefix(2)).enumerated().map { index, club in
            ClubBookAudienceOption(
                clubID: club.id,
                clubName: club.name,
                clubBookID: "composer-club-book-\(index)",
                bookID: book?.id ?? "book-1"
            )
        }
        let option = eligible.first
        let media = solidImage(color: UIColor.systemBlue, size: CGSize(width: 320, height: 220)).pngData()
        let common: (PageReactionComposerSeed) -> AnyView = { seed in
            AnyView(
                PageReactionComposerSheet(
                    copy: BookclubCopy(language: .englishUS),
                    audienceOptions: eligible,
                    audienceOptionsLoading: false,
                    audienceOptionsLoaded: true,
                    audienceOptionsError: nil,
                    onRetryAudience: {},
                    isSaving: false,
                    errorMessage: nil,
                    pageCount: pageCount,
                    seed: seed,
                    onPublish: { _, _, _, _ in }
                )
            )
        }
        return [
            GoldenCase(
                name: "reactions-composer-candidate-audience",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: { common(PageReactionComposerSeed()) }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-pages",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: { common(PageReactionComposerSeed(step: .pages)) }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-audience-personalized",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    common(PageReactionComposerSeed(
                        audience: .personalized,
                        selectedClubBookIDs: Set(option.map { [$0.clubBookID] } ?? [])
                    ))
                }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-personalized-picker",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    AnyView(
                        PageReactionPersonalizedClubPicker(
                            copy: BookclubCopy(language: .englishUS),
                            options: eligible,
                            initialSelection: Set(eligible.prefix(1).map(\.clubBookID)),
                            isLoading: false,
                            loaded: true,
                            errorMessage: nil,
                            onRetry: {},
                            onDone: { _ in }
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-compose-empty",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: { common(PageReactionComposerSeed(step: .compose)) }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-compose-media",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    common(PageReactionComposerSeed(
                        step: .compose,
                        text: "A quiet detail worth keeping.",
                        mediaData: media,
                        mediaKind: .image,
                        mediaMIME: "image/png",
                        altText: "Blue square placeholder"
                    ))
                }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-compose-narrow",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 320, height: 852),
                content: { common(PageReactionComposerSeed(step: .compose, text: "A compact note.")) }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-compose-large-text",
                language: .englishUS,
                theme: .light,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 852),
                content: { common(PageReactionComposerSeed(step: .compose, text: "A note that remains readable at a larger text size.")) }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-review",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    common(PageReactionComposerSeed(
                        step: .review,
                        audience: .personalized,
                        selectedClubBookIDs: Set(option.map { [$0.clubBookID] } ?? []),
                        startPage: "12",
                        text: "A quiet detail worth keeping."
                    ))
                }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-personalized-empty",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    AnyView(
                        PageReactionComposerSheet(
                            copy: BookclubCopy(language: .englishUS),
                            audienceOptions: [],
                            audienceOptionsLoading: false,
                            audienceOptionsLoaded: true,
                            audienceOptionsError: nil,
                            onRetryAudience: {},
                            isSaving: false,
                            errorMessage: nil,
                            pageCount: pageCount,
                            seed: PageReactionComposerSeed(audience: .personalized),
                            onPublish: { _, _, _, _ in }
                        )
                    )
                }
            ),
            GoldenCase(
                name: "reactions-composer-candidate-review-media",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: {
                    common(PageReactionComposerSeed(
                        step: .review,
                        startPage: "12",
                        text: "A quiet detail worth keeping.",
                        mediaData: media,
                        mediaKind: .image,
                        mediaMIME: "image/png",
                        altText: "Blue square placeholder"
                    ))
                }
            ),
            GoldenCase(
                name: "reactions-card-candidate",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 852),
                content: { AnyView(ClubReactionsCard(label: BookclubCopy(language: .englishUS).reactionsSeeAll)) }
            )
        ]
    }

    private func makeClubBookDeckCase() -> GoldenCase {
        GoldenCase(
            name: "club-book-deck-en-light",
            language: .englishUS,
            theme: .light,
            content: {
                AnyView(ParityClubBookDeckCatalog(language: .englishUS))
            }
        )
    }

    private func makeSharedReadingClubBookCases() -> [GoldenCase] {
        let firstBook = makeSharedReadingBook(
            index: 1,
            title: "The Memory Police",
            author: "Yoko Ogawa"
        )
        let secondBook = makeSharedReadingBook(
            index: 2,
            title: "The Dispossessed",
            author: "Ursula K. Le Guin"
        )
        let round = APISharedReadingRound(
            id: "00000000-0000-4000-8000-000000000701",
            clubId: firstBook.clubId,
            clubBookId: firstBook.id,
            state: .active,
            startsAt: "2026-08-15T18:00:00Z",
            deadlineAt: "2026-09-15T18:00:00Z",
            durationDays: 31,
            lateJoinPolicySnapshot: "allowed",
            startedAt: "2026-08-15T18:00:00Z",
            finalizedAt: nil,
            readings: []
        )
        let poll = APISharedReadingPoll(
            id: "00000000-0000-4000-8000-000000000702",
            clubId: firstBook.clubId,
            state: .open,
            selectedClubBookId: nil,
            options: [
                APISharedReadingPollOption(clubBookId: firstBook.id, voteCount: 4),
                APISharedReadingPollOption(clubBookId: secondBook.id, voteCount: 3)
            ],
            totalVotes: 7,
            viewerVoteClubBookId: firstBook.id,
            createdAt: "2026-09-01T18:00:00Z",
            closedAt: nil
        )

        return [
            GoldenCase(
                name: "club-shared-selected-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            SharedReadingSelectedBookCard(
                                clubID: firstBook.clubId,
                                round: round,
                                book: firstBook,
                                totalBookCount: 4,
                                copy: BookclubCopy(language: .englishUS),
                                onOpenBook: { _ in },
                                onViewBooks: {}
                            )
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            ),
            GoldenCase(
                name: "club-shared-selected-en-dark",
                language: .englishUS,
                theme: .dark,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            BookclubSectionHeader(title: "Books")
                            SharedReadingSelectedBookCard(
                                clubID: firstBook.clubId,
                                round: round,
                                book: firstBook,
                                totalBookCount: 4,
                                copy: BookclubCopy(language: .englishUS),
                                onOpenBook: { _ in },
                                onViewBooks: {}
                            )
                            BookclubSectionHeader(title: "Leaderboard")
                            BookclubSectionHeader(title: "Members")
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            ),
            GoldenCase(
                name: "club-shared-selected-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            SharedReadingSelectedBookCard(
                                clubID: firstBook.clubId,
                                round: round,
                                book: firstBook,
                                totalBookCount: 4,
                                copy: BookclubCopy(language: .portugueseBR),
                                onOpenBook: { _ in },
                                onViewBooks: {}
                            )
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            ),
            GoldenCase(
                name: "club-shared-manager-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            BookclubSectionHeader(title: "Books")
                            SharedReadingManagerSelectionCard(
                                eligibleBookCount: 4,
                                copy: BookclubCopy(language: .englishUS),
                                isSubmitting: false,
                                onChooseManual: {},
                                onChooseRandom: {},
                                onStartPoll: {}
                            )
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            ),
            GoldenCase(
                name: "club-shared-poll-en-dark",
                language: .englishUS,
                theme: .dark,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            SharedReadingPollCard(
                                poll: poll,
                                books: [firstBook, secondBook],
                                copy: BookclubCopy(language: .englishUS),
                                canManage: false,
                                canVote: true,
                                isSubmitting: false,
                                onChooseManual: {},
                                onVote: { _, _ in },
                                onCancel: { _ in }
                            )
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            ),
            GoldenCase(
                name: "club-shared-manual-en-light", language: .englishUS, theme: .light,
                content: {
                    AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        SharedReadingManualPicker(books: [firstBook, secondBook], copy: BookclubCopy(language: .englishUS), onChoose: { _ in })
                    }.toolbar(.hidden, for: .navigationBar))
                }
            ),
            GoldenCase(
                name: "club-shared-duration-en-light", language: .englishUS, theme: .light,
                content: {
                    AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        Text(BookclubCopy(language: .englishUS).sharedReadingSetPace).bookclubText(.headlineLg)
                        SharedReadingBookOption(book: firstBook)
                        SharedReadingDurationPicker(duration: .constant(30), copy: BookclubCopy(language: .englishUS))
                    }.toolbar(.hidden, for: .navigationBar))
                }
            ),
            GoldenCase(
                name: "club-shared-duration-pt-large-text", language: .portugueseBR, theme: .light, dynamicType: .accessibility2,
                content: {
                    AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        SharedReadingDurationPicker(duration: .constant(30), copy: BookclubCopy(language: .portugueseBR))
                    }.toolbar(.hidden, for: .navigationBar))
                }
            ),
            GoldenCase(
                name: "club-shared-draw-en-light", language: .englishUS, theme: .light,
                content: {
                    let plan = SharedReadingDrawPlan(bookIDs: [firstBook.id, secondBook.id], winnerID: secondBook.id)!
                    let copy = BookclubCopy(language: .englishUS)
                    return AnyView(BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                        VStack(spacing: BookclubSpace.stackMd) {
                            Text(copy.sharedReadingDrawTitle).bookclubText(.headlineLg)
                            SharedReadingDrawStage(books: [firstBook, secondBook], plan: plan, position: CGFloat(plan.landingIndex), revealed: true)
                            Text(copy.sharedReadingDrawWinner).bookclubText(.headlineMd)
                            Text(secondBook.book.title).bookclubText(.headlineSm).foregroundStyle(BookclubColor.primary)
                            Text(secondBook.book.authors.joined(separator: ", ")).bookclubText(.bodyMd).foregroundStyle(BookclubColor.onSurfaceVariant)
                            Button(copy.sharedReadingUseBook) {}.buttonStyle(BookclubButtonStyle())
                            Button(copy.sharedReadingReroll) {}.buttonStyle(BookclubButtonStyle(variant: .text, size: .md))
                        }.multilineTextAlignment(.center)
                    }.toolbar(.hidden, for: .navigationBar))
                }
            ),
            GoldenCase(
                name: "club-shared-poll-setup-en-light", language: .englishUS, theme: .light,
                content: {
                    AnyView(SharedReadingPollSetupSheet(books: [firstBook, secondBook], isSubmitting: false, onConfirm: { _ in false }))
                }
            ),
            GoldenCase(
                name: "club-shared-waiting-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
                            SharedReadingWaitingCard(
                                copy: BookclubCopy(language: .englishUS),
                                allowsMotion: false
                            )
                        }
                        .toolbar(.hidden, for: .navigationBar)
                    )
                }
            )
        ]
    }

    private func makeSharedReadingBook(
        index: Int,
        title: String,
        author: String
    ) -> APIClubBook {
        APIClubBook(
            id: "00000000-0000-4000-8000-00000000071\(index)",
            clubId: "00000000-0000-4000-8000-000000000201",
            state: "available",
            registeredAt: "2026-08-24T00:00:00Z",
            archivedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            book: makeBook(
                id: "00000000-0000-4000-8000-00000000072\(index)",
                externalID: "shared-reading-golden-\(index)",
                title: title,
                author: author,
                pages: 280 + (index * 40)
            )
        )
    }

    private func makeHomeClubCases() -> [GoldenCase] {
        let closedOwnerStore = makeHomeStore(
            club: ClubSummary(
                id: "00000000-0000-4000-8000-000000000211",
                name: "After Hours",
                memberCount: 8,
                isOwner: true,
                reading: ClubReading(
                    book: BookSummary(
                        id: "00000000-0000-4000-8000-000000000011",
                        title: "A Stale Closed Reading",
                        author: "Fixture Author",
                        coverURL: nil,
                        pageCount: 320
                    ),
                    targetPage: 170,
                    readerPage: 143,
                    readerCount: 5
                ),
                description: "Books worth staying up for.",
                bookCount: 1,
                state: .closed,
                canReopen: true
            )
        )
        let openNoBookStore = makeHomeStore(
            club: ClubSummary(
                id: "00000000-0000-4000-8000-000000000212",
                name: "Sunday Margins",
                memberCount: 5,
                isOwner: false,
                reading: nil,
                description: "Slow reads and loud notes.",
                bookCount: 0,
                state: .open
            )
        )
        let multiCardStore = makeHomeCarouselStore()

        return [
            GoldenCase(
                name: "home-closed-owner-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    AnyView(
                        HomeView(
                            userName: "Avery",
                            store: closedOwnerStore,
                            namespace: nil,
                            onNavigate: { _ in },
                            onOpenBook: { _ in },
                            onReopenClub: { _, _ in },
                            greetingHour: 18
                        )
                    )
                }
            ),
            GoldenCase(
                name: "home-open-no-book-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    AnyView(
                        HomeView(
                            userName: "Avery",
                            store: openNoBookStore,
                            namespace: nil,
                            onNavigate: { _ in },
                            onOpenBook: { _ in },
                            onReopenClub: { _, _ in },
                            greetingHour: 18
                        )
                    )
                }
            ),
            GoldenCase(
                name: "home-long-name-accessibility-en-light",
                language: .englishUS,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    AnyView(
                        HomeView(
                            userName: "Alexandria Beatrice Montgomery-Silva",
                            store: openNoBookStore,
                            namespace: nil,
                            onNavigate: { _ in },
                            onOpenBook: { _ in },
                            onReopenClub: { _, _ in },
                            greetingHour: 18
                        )
                    )
                }
            ),
            GoldenCase(
                name: "home-multi-card-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1500),
                content: {
                    AnyView(
                        HomeView(
                            userName: "Avery",
                            store: multiCardStore,
                            namespace: nil,
                            onNavigate: { _ in },
                            onOpenBook: { _ in },
                            onReopenClub: { _, _ in },
                            greetingHour: 18
                        )
                    )
                }
            ),
            GoldenCase(
                name: "home-multi-card-pt-large-text-dark",
                language: .portugueseBR,
                theme: .dark,
                dynamicType: .accessibility2,
                canvasSize: CGSize(width: 393, height: 1800),
                content: {
                    AnyView(
                        HomeView(
                            userName: "Avery",
                            store: multiCardStore,
                            namespace: nil,
                            onNavigate: { _ in },
                            onOpenBook: { _ in },
                            onReopenClub: { _, _ in },
                            greetingHour: 18
                        )
                    )
                }
            ),
            GoldenCase(
                name: "club-vault-pending-en-light",
                language: .englishUS,
                theme: .light,
                canvasSize: CGSize(width: 393, height: 1200),
                content: {
                    let pendingVault = self.makeClubVaultPresentation(action: .pending)
                    return AnyView(
                        ClubVaultView(
                            clubID: pendingVault.clubID,
                            clubBookID: pendingVault.clubBookID,
                            store: pendingVault.store,
                            service: pendingVault.service,
                            bookSearchService: pendingVault.bookSearchService,
                            initialSharedEntries: pendingVault.sharedEntries
                        )
                    )
                }
            ),
            GoldenCase(
                name: "club-vault-unowned-en-light",
                language: .englishUS,
                theme: .light,
                content: {
                    let unownedVault = self.makeClubVaultPresentation(action: .unowned)
                    return AnyView(
                        ClubVaultView(
                            clubID: unownedVault.clubID,
                            clubBookID: unownedVault.clubBookID,
                            store: unownedVault.store,
                            service: unownedVault.service,
                            bookSearchService: unownedVault.bookSearchService,
                            initialSharedEntries: unownedVault.sharedEntries
                        )
                    )
                }
            ),
            GoldenCase(
                name: "club-vault-owned-pt-large-text",
                language: .portugueseBR,
                theme: .light,
                dynamicType: .accessibility2,
                content: {
                    let ownedVault = self.makeClubVaultPresentation(action: .owned)
                    return AnyView(
                        ClubVaultView(
                            clubID: ownedVault.clubID,
                            clubBookID: ownedVault.clubBookID,
                            store: ownedVault.store,
                            service: ownedVault.service,
                            bookSearchService: ownedVault.bookSearchService,
                            initialSharedEntries: ownedVault.sharedEntries
                        )
                    )
                }
            )
        ]
    }

    private func render(_ golden: GoldenCase) throws -> UIImage {
        let canvas = golden.canvasSize
        let suite = "ParityGoldenTests.\(golden.name)"
        guard let defaults = UserDefaults(suiteName: suite) else {
            throw SnapshotError.couldNotCreateSettings
        }
        defaults.removePersistentDomain(forName: suite)
        let profileDirectory = FileManager.default.temporaryDirectory
            .appendingPathComponent("bookclub-parity-\(golden.name)", isDirectory: true)
        let settings = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(directory: profileDirectory)
        )
        settings.setLanguage(golden.language)
        settings.theme = golden.theme

        let toastCenter = BookclubToastCenter(announcer: SilentAccessibilityAnnouncer())
        let content = NavigationStack {
            golden.content()
        }
        .environment(settings)
        .environment(toastCenter)
        .environment(\.locale, golden.language.locale)
        .dynamicTypeSize(golden.dynamicType)
        .preferredColorScheme(golden.theme.colorScheme)
        .frame(width: canvas.width, height: canvas.height, alignment: .top)
        .background(BookclubColor.surface)

        // ImageRenderer does not lay out ScrollView/NavigationStack-backed product pages
        // reliably off-window. A real hosting controller exercises the same UIKit/SwiftUI
        // bridge as the app and gives scroll content a concrete viewport.
        let host = UIHostingController(rootView: content)
        host.view.frame = CGRect(origin: .zero, size: canvas)
        host.view.backgroundColor = UIColor(BookclubColor.surface)
        host.view.overrideUserInterfaceStyle = golden.theme == .dark ? .dark : .light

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

    private func assertOrRecord(_ actual: UIImage, named name: String) throws {
        let url = baselineDirectory.appendingPathComponent("\(name).png")
        if isRecording {
            try FileManager.default.createDirectory(
                at: baselineDirectory,
                withIntermediateDirectories: true
            )
            guard let png = actual.pngData() else { throw SnapshotError.pngEncodingFailed }
            try png.write(to: url, options: .atomic)
            return
        }

        guard let expected = UIImage(contentsOfFile: url.path) else {
            XCTFail("Missing baseline \(url.path). Record with RECORD_PARITY_GOLDENS=1.")
            return
        }

        let difference = try pixelDifference(expected, actual)
        if difference.meanChannelDelta > 0.002 || difference.changedPixelRatio > 0.01 {
            let expectedAttachment = XCTAttachment(image: expected)
            expectedAttachment.name = "\(name)-expected"
            expectedAttachment.lifetime = .keepAlways
            add(expectedAttachment)

            let actualAttachment = XCTAttachment(image: actual)
            actualAttachment.name = "\(name)-actual"
            actualAttachment.lifetime = .keepAlways
            add(actualAttachment)

            XCTFail(
                "Golden \(name) changed: mean channel delta " +
                String(format: "%.5f", difference.meanChannelDelta) +
                ", changed pixels " + String(format: "%.3f%%", difference.changedPixelRatio * 100)
            )
        }
    }

    private var isRecording: Bool {
        let environment = ProcessInfo.processInfo.environment
        return environment["RECORD_PARITY_GOLDENS"] == "1" ||
            environment["TEST_RUNNER_RECORD_PARITY_GOLDENS"] == "1"
    }

    private var baselineDirectory: URL {
        URL(fileURLWithPath: #filePath)
            .deletingLastPathComponent() // BookclubTests
            .deletingLastPathComponent() // app-ios
            .deletingLastPathComponent() // repository
            .appendingPathComponent("docs/product/visual-baselines/ios", isDirectory: true)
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
        case pngEncodingFailed
        case dimensionMismatch
        case pixelDecodeFailed
    }

    private static let readingUserBookID = "00000000-0000-4000-8000-000000000101"

    private func makeHomeStore(club: ClubSummary) -> LibraryStore {
        let book = makeBook(
            id: "00000000-0000-4000-8000-000000000021",
            externalID: "fixture-home-reading",
            title: "The Left Hand of Darkness",
            author: "Ursula K. Le Guin",
            pages: 304
        )
        let reading = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000121",
            book: book,
            status: .reading,
            page: 74,
            rating: nil,
            notes: []
        )
        return LibraryStore(books: [reading], clubs: [club])
    }

    private func makeHomeCarouselStore() -> LibraryStore {
        let firstBook = makeBook(
            id: "00000000-0000-4000-8000-000000000031",
            externalID: "fixture-home-reading-one",
            title: "The Left Hand of Darkness",
            author: "Ursula K. Le Guin",
            pages: 304
        )
        let secondBook = makeBook(
            id: "00000000-0000-4000-8000-000000000032",
            externalID: "fixture-home-reading-two",
            title: "Tomorrow, and Tomorrow, and Tomorrow",
            author: "Gabrielle Zevin",
            pages: 416
        )
        let firstClub = ClubSummary(
            id: "00000000-0000-4000-8000-000000000221",
            name: "After Hours",
            memberCount: 8,
            isOwner: true,
            reading: ClubReading(
                book: BookSummary(
                    id: "00000000-0000-4000-8000-000000000041",
                    title: "Sea of Tranquility",
                    author: "Emily St. John Mandel",
                    coverURL: nil,
                    pageCount: 272
                ),
                targetPage: 272,
                readerPage: 72,
                readerCount: 4
            ),
            description: "Books worth staying up for.",
            bookCount: 3
        )
        let secondClub = ClubSummary(
            id: "00000000-0000-4000-8000-000000000222",
            name: "Sunday Margins",
            memberCount: 5,
            isOwner: false,
            reading: ClubReading(
                book: BookSummary(
                    id: "00000000-0000-4000-8000-000000000042",
                    title: "A Psalm for the Wild-Built",
                    author: "Becky Chambers",
                    coverURL: nil,
                    pageCount: 160
                ),
                targetPage: 160,
                readerPage: 80,
                readerCount: 2
            ),
            description: "Slow reads and loud notes.",
            bookCount: 2
        )
        return LibraryStore(
            books: [
                makeLibraryBook(
                    userBookID: "00000000-0000-4000-8000-000000000131",
                    book: firstBook,
                    status: .reading,
                    page: 74,
                    rating: nil,
                    notes: []
                ),
                makeLibraryBook(
                    userBookID: "00000000-0000-4000-8000-000000000132",
                    book: secondBook,
                    status: .reading,
                    page: 218,
                    rating: nil,
                    notes: []
                )
            ],
            clubs: [firstClub, secondClub]
        )
    }

    private func makeStore() -> LibraryStore {
        let readingBook = makeBook(
            id: "00000000-0000-4000-8000-000000000001",
            externalID: "google-reading-room",
            title: "The Invisible Life of Addie LaRue",
            author: "V. E. Schwab",
            pages: 448
        )
        let pausedBook = makeBook(
            id: "00000000-0000-4000-8000-000000000002",
            externalID: "google-paused",
            title: "Tomorrow, and Tomorrow, and Tomorrow",
            author: "Gabrielle Zevin",
            pages: 416
        )
        let nextBook = makeBook(
            id: "00000000-0000-4000-8000-000000000003",
            externalID: "google-next",
            title: "A Psalm for the Wild-Built",
            author: "Becky Chambers",
            pages: 160
        )
        let finishedBook = makeBook(
            id: "00000000-0000-4000-8000-000000000004",
            externalID: "google-finished",
            title: "The Song of Achilles",
            author: "Madeline Miller",
            pages: 384
        )

        let reading = makeLibraryBook(
            userBookID: Self.readingUserBookID,
            book: readingBook,
            status: .reading,
            page: 143,
            rating: 4.5,
            notes: ["The deal with the dark keeps changing shape."]
        )
        let paused = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000102",
            book: pausedBook,
            status: .paused,
            page: 92,
            rating: 4,
            notes: []
        )
        let wantToRead = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000103",
            book: nextBook,
            status: nil,
            page: 0,
            rating: nil,
            notes: []
        )
        let finished = makeLibraryBook(
            userBookID: "00000000-0000-4000-8000-000000000104",
            book: finishedBook,
            status: .completed,
            page: 384,
            rating: 5,
            notes: ["Tender and devastating."]
        )

        let clubBook = BookSummary(
            id: readingBook.id,
            title: readingBook.title,
            author: readingBook.authorLine,
            coverURL: nil,
            pageCount: readingBook.pageCount
        )
        let clubs = [
            ClubSummary(
                id: "00000000-0000-4000-8000-000000000201",
                name: "After Hours",
                memberCount: 8,
                isOwner: true,
                reading: ClubReading(
                    book: clubBook,
                    targetPage: 170,
                    readerPage: 143,
                    readerCount: 5
                ),
                description: "Books worth staying up for.",
                bookCount: 4,
                bookConnections: [
                    ClubBookConnection(
                        bookID: readingBook.id,
                        externalID: readingBook.externalId,
                        hasViewerReading: true
                    )
                ]
            ),
            ClubSummary(
                id: "00000000-0000-4000-8000-000000000202",
                name: "Sunday Margins",
                memberCount: 5,
                isOwner: false,
                reading: nil,
                description: "Slow reads and loud notes.",
                bookCount: 2
            )
        ]

        return LibraryStore(books: [reading, paused, wantToRead, finished], clubs: clubs)
    }

    private func makeReactionsStore() -> LibraryStore {
        let base = makeStore()
        let reactions = [
            makeReactionAnnotation(
                id: "00000000-0000-4000-8000-000000000601",
                reaction: "moved",
                page: 0,
                createdAt: "2026-09-01T12:00:00Z",
                text: "I underlined this twice.",
                visibility: "all_clubs"
            ),
            makeReactionAnnotation(
                id: "00000000-0000-4000-8000-000000000602",
                reaction: "surprised",
                page: 300,
                createdAt: "2026-09-03T12:00:00Z",
                text: "The turn at the end surprised me."
            ),
            makeReactionAnnotation(
                id: "00000000-0000-4000-8000-000000000603",
                reaction: "excited",
                page: 300,
                createdAt: "2026-09-04T12:00:00Z"
            ),
            makeReactionAnnotation(
                id: "00000000-0000-4000-8000-000000000604",
                reaction: "confused",
                page: 300,
                createdAt: "2026-09-05T12:00:00Z"
            ),
            makeReactionAnnotation(
                id: "00000000-0000-4000-8000-000000000605",
                reaction: "future_reaction",
                page: nil,
                createdAt: "2026-09-06T12:00:00Z",
                text: "A whole-book feeling.",
                visibility: "private"
            )
        ]
        var books = base.books
        if let index = books.firstIndex(where: { $0.id == Self.readingUserBookID }) {
            books[index].userBook.annotations = reactions
            books[index].userBook.notes = reactions.compactMap { $0.text }
        }
        return LibraryStore(books: books, clubs: base.clubs)
    }

    private func makeReactionClubAnnotations() -> [APIClubBookAnnotation] {
        let viewer = APIClubBookAnnotation.Author(
            membershipId: "00000000-0000-4000-8000-000000000401",
            profile: APIClubBookAnnotation.Author.Profile(
                userId: "reader-1",
                displayName: "Avery",
                image: nil
            )
        )
        let other = APIClubBookAnnotation.Author(
            membershipId: "00000000-0000-4000-8000-000000000402",
            profile: APIClubBookAnnotation.Author.Profile(
                userId: "reader-2",
                displayName: "Jo Rivera",
                image: nil
            )
        )
        let restricted = APIClubBookAnnotation.Author(
            membershipId: "00000000-0000-4000-8000-000000000403",
            profile: nil
        )
        return [
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000601",
                author: viewer,
                text: "I underlined this twice.",
                reaction: "moved",
                page: 0,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-01T12:00:00Z",
                updatedAt: "2026-09-01T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000602",
                author: other,
                text: "A shared club thought.",
                reaction: "sad",
                page: 42,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-02T12:00:00Z",
                updatedAt: "2026-09-02T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000603",
                author: other,
                text: "Another shared club thought.",
                reaction: "excited",
                page: 42,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-03T12:00:00Z",
                updatedAt: "2026-09-03T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000604",
                author: other,
                text: "A third shared club thought.",
                reaction: "confused",
                page: 42,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-04T12:00:00Z",
                updatedAt: "2026-09-04T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000606",
                author: restricted,
                text: "A member with a restricted profile.",
                reaction: "moved",
                page: 42,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-05T12:00:00Z",
                updatedAt: "2026-09-05T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: true
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000607",
                author: other,
                text: "Stale restricted note must stay hidden.",
                reaction: "surprised",
                page: 42,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-06T12:00:00Z",
                updatedAt: "2026-09-06T12:00:00Z",
                visibility: "club",
                notesRestricted: true,
                profileRestricted: false
            ),
            APIClubBookAnnotation(
                annotationId: "00000000-0000-4000-8000-000000000608",
                author: other,
                text: "A whole-book feeling.",
                reaction: "future_reaction",
                page: nil,
                totalPagesSnapshot: 300,
                createdAt: "2026-09-07T12:00:00Z",
                updatedAt: "2026-09-07T12:00:00Z",
                visibility: "club",
                notesRestricted: false,
                profileRestricted: false
            )
        ]
    }

    private func makeClubVaultPresentation(
        action: ClubVaultGoldenAction
    ) -> ClubVaultGoldenPresentation {
        let clubID = "00000000-0000-4000-8000-000000000201"
        let clubBookID = "00000000-0000-4000-8000-000000000501"
        let book = makeBook(
            id: "00000000-0000-4000-8000-000000000001",
            externalID: "google-reading-room",
            title: "The Invisible Life of Addie LaRue",
            author: "V. E. Schwab",
            pages: 448
        )
        let viewer = APIClubMembership(
            id: "00000000-0000-4000-8000-000000000401",
            role: "owner",
            state: "active",
            joinedAt: "2026-07-01T12:00:00Z",
            blockedAt: nil,
            createdAt: "2026-07-01T12:00:00Z",
            updatedAt: "2026-08-20T12:00:00Z",
            user: APIClubUser(id: "reader-1", name: "Avery", image: nil),
            availableActions: nil
        )
        let club = APIClub(
            id: clubID,
            name: "After Hours",
            description: "Books worth staying up for.",
            image: nil,
            state: .open,
            allowsReadingImport: true,
            readingMode: "shared_reading",
            sharedReadingDurationDays: 30,
            lateJoinPolicy: "join_current",
            closedAt: nil,
            createdAt: "2026-07-01T12:00:00Z",
            updatedAt: "2026-08-20T12:00:00Z",
            viewerMembership: viewer,
            availableActions: []
        )
        let clubBook = APIClubBook(
            id: clubBookID,
            clubId: clubID,
            state: "available",
            registeredAt: "2026-07-01T12:00:00Z",
            archivedAt: nil,
            createdAt: "2026-07-01T12:00:00Z",
            updatedAt: "2026-08-20T12:00:00Z",
            book: book
        )
        let reading = APIClubReading(
            id: "00000000-0000-4000-8000-000000000601",
            clubMembershipId: viewer.id,
            clubBookId: clubBookID,
            trackedPages: 143,
            outcome: nil,
            startedAt: action == .pending ? nil : "2026-08-10T12:00:00Z",
            resolvedAt: nil,
            sharedReadingRoundId: "00000000-0000-4000-8000-000000000701",
            lifecycle: action == .pending ? "pending" : "active"
        )
        let snapshot = ClubSnapshot(
            club: club,
            memberships: [viewer],
            membershipPolicy: ClubMembershipPolicy(maxMembershipsPerClub: 12, totalMemberships: 1),
            clubBookPolicy: ClubBookPolicy(maxAvailableClubBooks: 8, availableClubBooks: 1),
            books: [clubBook],
            readings: action == .unowned ? [] : [reading]
        )
        let service = ClubService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!))
        service.store(snapshot)

        let baseStore = makeStore()
        let store: LibraryStore
        if action == .pending || action == .unowned {
            store = LibraryStore(
                books: baseStore.books.filter { $0.book.externalId != book.externalId },
                clubs: baseStore.clubs
            )
        } else {
            store = baseStore
        }
        let sharedEntries = [
            APIClubBookShared(
                membershipId: "00000000-0000-4000-8000-000000000402",
                user: APIClubUser(id: "reader-2", name: "Jo Rivera", image: nil),
                rating: 4,
                notes: ["The quiet parts stayed with me."],
                trackedPages: 118
            ),
            APIClubBookShared(
                membershipId: "00000000-0000-4000-8000-000000000403",
                user: APIClubUser(id: "reader-3", name: "Marina Costa", image: nil),
                rating: nil,
                notes: ["I kept thinking about the margins."],
                trackedPages: nil
            )
        ]
        return ClubVaultGoldenPresentation(
            clubID: clubID,
            clubBookID: clubBookID,
            store: store,
            service: service,
            bookSearchService: BookSearchService(client: APIClient(baseURL: URL(string: "https://bookclub.invalid")!)),
            sharedEntries: sharedEntries
        )
    }

    private func makeLibraryAlignmentStore() -> LibraryStore {
        let base = makeStore()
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
            books: [cleanCode, pragmaticProgrammer] + Array(base.books.dropFirst(2)),
            clubs: base.clubs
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

    private func makeSafetyReportReceipt() -> APISafetyReportReceipt {
        let data = Data(
            "{\"reportId\":\"report-2026-0001\",\"status\":\"open\",\"submittedAt\":\"2026-09-06T12:00:00Z\",\"closedAt\":null,\"expiresAt\":\"2026-10-06T12:00:00Z\"}".utf8
        )
        return try! JSONDecoder().decode(APISafetyReportReceipt.self, from: data)
    }

    private func makePageReactionFixture(
        id: String,
        page: Int,
        text: String,
        membershipID: String,
        displayName: String
    ) -> APIPageReaction {
        let object: [String: Any] = [
            "reactionId": id,
            "ownerUserBookId": NSNull(),
            "bookPage": page,
            "bookPageEnd": NSNull(),
            "content": ["kind": "text", "text": text],
            "visibility": "club",
            "clubBookIds": ["00000000-0000-4000-8000-000000000501"],
            "author": [
                "membershipId": membershipID,
                "profile": ["userId": membershipID, "displayName": displayName, "image": NSNull()]
            ],
            "createdAt": "2026-09-10T12:00:00Z",
            "updatedAt": "2026-09-10T12:00:00Z",
            "contentRestricted": false,
            "profileRestricted": false
        ]
        let data = try! JSONSerialization.data(withJSONObject: object)
        return try! JSONDecoder().decode(APIPageReaction.self, from: data)
    }
}

private struct ParityRestrictedClubIdentityCatalog: View {
    let language: AppLanguage

    private var copy: BookclubCopy { BookclubCopy(language: language) }

    private var restrictedMembership: APIClubMembership {
        APIClubMembership(
            id: "00000000-0000-4000-8000-000000000801",
            role: "member",
            state: "active",
            joinedAt: "2026-08-01T12:00:00Z",
            blockedAt: nil,
            createdAt: "2026-08-01T12:00:00Z",
            updatedAt: "2026-08-01T12:00:00Z",
            user: APIClubUser(
                id: "00000000-0000-4000-8000-000000000802",
                name: nil,
                image: nil,
                isRestricted: true
            ),
            availableActions: nil
        )
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.zero) {
            VStack(alignment: .leading, spacing: BookclubSpace.stackLg) {
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    ClubMark(
                        name: copy.clubRestrictedFallback,
                        image: nil,
                        url: nil,
                        size: .lg
                    )
                    Text(copy.clubRestrictedFallback)
                        .bookclubText(.headlineLg)
                        .foregroundStyle(BookclubColor.onSurface)
                    HStack(spacing: BookclubSpace.s1) {
                        Image(systemName: "lock")
                            .bookclubIcon(BookclubIcon.xs)
                        BookclubStatusBadge(label: copy.clubClosed, tone: .neutral)
                        Text(verbatim: "·")
                        Text(copy.clubMemberCount(4))
                            .bookclubText(.labelSm)
                    }
                    .foregroundStyle(BookclubColor.onSurfaceVariant)
                    BookclubNotice(text: copy.clubRestrictedNotice, tone: .info)
                }

                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubSectionHeader(title: copy.clubMembersTitle)
                    BookclubCard(padding: 0) {
                        ClubMemberRow(
                            membership: restrictedMembership,
                            copy: copy,
                            isManageable: false,
                            canReport: false,
                            onSelect: {}
                        )
                    }
                }
            }
        }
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

private struct ParityClubBookDeckCatalog: View {
    let language: AppLanguage

    private let books = [
        ("The Left Hand of Darkness", "Ursula K. Le Guin"),
        ("Tomorrow, and Tomorrow, and Tomorrow", "Gabrielle Zevin"),
        ("A Psalm for the Wild-Built", "Becky Chambers"),
        ("Sea of Tranquility", "Emily St. John Mandel"),
        ("Piranesi", "Susanna Clarke")
    ].enumerated().map { index, fixture in
        APIClubBook(
            id: "00000000-0000-4000-8000-00000000040\(index)",
            clubId: "00000000-0000-4000-8000-000000000201",
            state: "available",
            registeredAt: "2026-08-24T00:00:00Z",
            archivedAt: nil,
            createdAt: "2026-08-24T00:00:00Z",
            updatedAt: "2026-08-24T00:00:00Z",
            book: APIBook(
                id: "00000000-0000-4000-8000-00000000050\(index)",
                source: "google_books",
                externalId: "golden-deck-\(index)",
                title: fixture.0,
                subtitle: nil,
                description: nil,
                authors: [fixture.1],
                pageCount: 240 + (index * 40),
                publisher: "Fixture Press",
                publishedDate: "2026",
                mainCategory: "Fiction",
                categories: ["Fiction"],
                coverImageUrl: nil,
                language: "en",
                averageRating: nil,
                ratingsCount: nil
            )
        )
    }

    var body: some View {
        let copy = BookclubCopy(language: language)

        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
            Text("Book deck")
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            ClubBookDeckCard(
                books: Array(books.prefix(4)),
                totalBookCount: 4,
                copy: copy
            )

            ClubBookDeckCard(
                books: books,
                totalBookCount: books.count,
                copy: copy
            )
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

private struct ParityReadingFeedbackCatalog: View {
    let language: AppLanguage

    var body: some View {
        let copy = BookclubCopy(language: language)
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
            HStack(spacing: BookclubSpace.stackSm) {
                ForEach([12, 38, 64, 92], id: \.self) { page in
                    BookclubReadingDial(page: page, pageCount: 100)
                }
            }
            .frame(maxWidth: .infinity)

            BookclubFinishCard(copy: copy, onDismiss: {})
                .frame(maxWidth: BookclubSpace.completionCardWidth)
                .frame(maxWidth: .infinity)

            BookclubToast(message: copy.bookNoteDeleted)
            BookclubToast(message: copy.bookNoteDeleteFailed, isError: true)
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

private struct ParityComponentCatalog: View {
    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
            Text("Component contracts")
                .bookclubText(.headlineLg)
                .foregroundStyle(BookclubColor.onSurface)

            HStack(spacing: BookclubSpace.s1) {
                BookclubChip(label: "Reading", isSelected: true, action: {})
                BookclubChip(label: "Paused", isSelected: false, action: {})
            }

            Button("Primary action") {}
                .buttonStyle(BookclubButtonStyle(variant: .solid, size: .lg))

            Button("Quiet action") {}
                .buttonStyle(BookclubButtonStyle(variant: .tonal, size: .md))

            BookclubNotice(text: "Your changes are ready.", tone: .success)

            HStack(spacing: BookclubSpace.stackMd) {
                BookclubCover(title: "No cover needed", size: .md)
                VStack(alignment: .leading, spacing: BookclubSpace.stackSm) {
                    BookclubReadingDial(page: 143, pageCount: 448)
                    BookclubRatingMark(rating: 4.5, accessibilityLabel: "4.5 out of 5")
                }
            }

            BookclubRatingStars(
                rating: 3.5,
                onChange: { _ in },
                accessibilityLabel: "Rating"
            )

            BookclubEmptyState(
                title: "Nothing here yet",
                message: "The action explains the next useful move.",
                glyph: "book.closed",
                accent: .moss
            ) {
                Button("Add book") {}
                    .buttonStyle(
                        BookclubButtonStyle(variant: .solid, size: .md, fullWidth: false)
                    )
            }
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}

private struct ParityAppIconPickerCatalog: View {
    private let copy = BookclubCopy(language: .englishUS)

    private var items: [BookclubAppIconPickerItem] {
        let choices: [(AppIcon, String)] = [
            (.nooklingA1, copy.appIconOriginal),
            (.nooklingA2, copy.appIconSpark),
            (.nooklingA3, copy.appIconTide),
            (.nooklingA4, copy.appIconGarden),
            (.nooklingA5, copy.appIconCozy),
            (.nooklingA6, copy.appIconNight)
        ]
        return choices.map { icon, label in
            BookclubAppIconPickerItem(
                id: icon.id,
                label: label,
                previewAsset: icon.previewAsset
            )
        }
    }

    var body: some View {
        BookclubPage(flow: .page, backdrop: .none, topPadding: BookclubSpace.s2) {
            BookclubSettingsGroup(title: copy.accountSectionPreferences) {
                BookclubAppIconPicker(
                    title: copy.appIconLabel,
                    items: items,
                    selectedID: AppIcon.nooklingA4.id,
                    onSelect: { _ in }
                )
            }
        }
        .toolbar(.hidden, for: .navigationBar)
    }
}
