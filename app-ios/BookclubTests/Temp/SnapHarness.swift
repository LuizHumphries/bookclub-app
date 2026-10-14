import SwiftUI
import UIKit
import XCTest
@testable import Bookclub

@MainActor
private final class SnapAnnouncer: AccessibilityAnnouncing {
    func announce(_ message: String) {}
}

@MainActor
enum SnapAX {
    static func dump(_ root: NSObject, depth: Int = 0, into out: inout [String]) {
        let pad = String(repeating: "  ", count: depth)
        let f = root.accessibilityFrame
        var desc = "\(pad)\(type(of: root))"
        if let l = root.accessibilityLabel, !l.isEmpty { desc += " label=\"\(l)\"" }
        if let v = root.accessibilityValue, !v.isEmpty { desc += " value=\"\(v)\"" }
        if let h = root.accessibilityHint, !h.isEmpty { desc += " hint=\"\(h)\"" }
        if let i = (root as? UIAccessibilityIdentification)?.accessibilityIdentifier, !i.isEmpty { desc += " id=\"\(i)\"" }
        desc += " traits=\(root.accessibilityTraits.rawValue)"
        desc += " frame=\(Int(f.origin.x.rounded())),\(Int(f.origin.y.rounded())),\(Int(f.size.width.rounded())),\(Int(f.size.height.rounded()))"
        out.append(desc)
        if let els = root.accessibilityElements {
            for case let e as NSObject in els { dump(e, depth: depth + 1, into: &out) }
        } else {
            let n = root.accessibilityElementCount()
            if n != NSNotFound && n > 0 {
                for i in 0..<n { if let e = root.accessibilityElement(at: i) as? NSObject { dump(e, depth: depth + 1, into: &out) } }
            }
        }
        if let view = root as? UIView, root.accessibilityElements == nil, root.accessibilityElementCount() == NSNotFound || root.accessibilityElementCount() == 0 {
            for sub in view.subviews where !sub.isHidden { dump(sub, depth: depth + 1, into: &out) }
        }
    }
}

@MainActor
enum Snap {
    static var outDir: String { ProcessInfo.processInfo.environment["SNAP_OUT"] ?? "/tmp/snap-out" }

    static func settings(language: AppLanguage, theme: AppTheme) -> AppSettings {
        let suite = "snap.\(UUID().uuidString)"
        let defaults = UserDefaults(suiteName: suite)!
        let s = AppSettings(
            defaults: defaults,
            profileImages: ProfileImageStore(
                directory: FileManager.default.temporaryDirectory.appendingPathComponent(suite))
        )
        s.setLanguage(language)
        s.theme = theme
        return s
    }

    /// Renders `content` for en-US/pt-BR x light/dark and writes PNG + AX dump.
    static func capture<V: View>(
        _ name: String,
        size: CGSize = CGSize(width: 390, height: 1200),
        languages: [AppLanguage] = AppLanguage.allCases,
        navigation: Bool = true,
        settle: TimeInterval = 0.6,
        @ViewBuilder content: @escaping (AppLanguage, AppTheme) -> V
    ) {
        try? FileManager.default.createDirectory(atPath: outDir, withIntermediateDirectories: true)
        for language in languages {
            for theme in AppTheme.allCases {
                let settings = settings(language: language, theme: theme)
                let toast = BookclubToastCenter(announcer: SnapAnnouncer())
                let inner = content(language, theme)
                let root = Group {
                    if navigation { NavigationStack { inner } } else { inner }
                }
                .environment(settings)
                .environment(toast)
                .environment(\.locale, language.locale)
                .dynamicTypeSize(.large)
                .preferredColorScheme(theme.colorScheme)
                .transaction { $0.animation = nil }
                .frame(width: size.width, height: size.height, alignment: .top)
                .background(BookclubColor.surface)

                let host = UIHostingController(rootView: root)
                host.view.frame = CGRect(origin: .zero, size: size)
                host.view.backgroundColor = UIColor(BookclubColor.surface)
                host.view.overrideUserInterfaceStyle = theme == .dark ? .dark : .light
                let window = UIWindow(frame: CGRect(origin: .zero, size: size))
                window.rootViewController = host
                window.makeKeyAndVisible()
                let was = UIView.areAnimationsEnabled
                UIView.setAnimationsEnabled(false)
                host.view.setNeedsLayout()
                host.view.layoutIfNeeded()
                RunLoop.main.run(until: Date().addingTimeInterval(settle))
                host.view.layoutIfNeeded()
                let fmt = UIGraphicsImageRendererFormat()
                fmt.scale = 1
                fmt.opaque = true
                let image = UIGraphicsImageRenderer(size: size, format: fmt).image { _ in
                    if !host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true) {
                        host.view.layer.render(in: UIGraphicsGetCurrentContext()!)
                    }
                }
                let base = "\(outDir)/\(name)-\(language.rawValue)-\(theme.rawValue)"
                try? image.pngData()?.write(to: URL(fileURLWithPath: base + ".png"))
                var lines: [String] = []
                SnapAX.dump(host.view, into: &lines)
                try? lines.joined(separator: "\n").write(toFile: base + ".ax.txt", atomically: true, encoding: .utf8)
                UIView.setAnimationsEnabled(was)
                window.isHidden = true
            }
        }
    }
}
