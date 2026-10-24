import SwiftUI

/// The quiet "Data: Google Books" line that credits the provider a book row came from.
/// Manual and unrecognised sources have nothing to credit, so they draw nothing.
struct BookSourceAttribution: View {
    let source: BookSearchItem.Source
    let copy: BookclubCopy

    static func text(for source: BookSearchItem.Source, copy: BookclubCopy) -> String? {
        switch source {
        case .googleBooks: copy.bookSourceAttributionGoogleBooks
        case .openLibrary: copy.bookSourceAttributionOpenLibrary
        case .manual, .unknown: nil
        }
    }

    var body: some View {
        if let text = Self.text(for: source, copy: copy) {
            Text(text)
                .bookclubText(.labelSm)
                .foregroundStyle(BookclubColor.onSurfaceVariant)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityIdentifier("search.attribution.\(source.rawValue)")
        }
    }
}

/// One attribution line per provider present in a results list, in order of first appearance.
struct BookSourceAttributionList: View {
    let items: [BookSearchItem]
    let copy: BookclubCopy

    static func sources(in items: [BookSearchItem]) -> [BookSearchItem.Source] {
        var seen: [BookSearchItem.Source] = []
        for item in items where item.source.isProvider && !seen.contains(item.source) {
            seen.append(item.source)
        }
        return seen
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BookclubSpace.s1) {
            ForEach(Self.sources(in: items), id: \.rawValue) { source in
                BookSourceAttribution(source: source, copy: copy)
            }
        }
    }
}
