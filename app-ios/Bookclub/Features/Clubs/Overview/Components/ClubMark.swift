import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The club's mark: its picked image if there is one, otherwise its initials on an
/// accent pair hashed from the name — so the same club is the same colour on every
/// screen and after every relaunch, and no two clubs in a list look alike.
///
/// Deliberately small. At 40–72pt the 64px image the API can carry is at or above
/// native resolution, which is the only size at which it is not a defect.
struct ClubMark: View {
    enum Size {
        /// A club's own screen.
        case lg
        /// A row or a card about one club.
        case md

        var side: CGFloat {
            switch self {
            case .lg: return 72
            case .md: return BookclubSpace.s6
            }
        }

        var initialsStyle: BookclubTextStyle {
            switch self {
            case .lg: return .headlineMd
            case .md: return .headlineSm
            }
        }
    }

    let name: String
    var image: UIImage?
    var url: URL?
    var size: Size = .md

    private var accent: BookclubAccent { BookclubAccent.forKey(name) }

    /// Up to two initials, from the first and last meaningful word. Portuguese club
    /// names are full of "do"/"da"/"de", which are not initials.
    private var initials: String {
        let skipped: Set<String> = ["do", "da", "de", "dos", "das", "e", "of", "the", "and"]
        let words = name
            .split(whereSeparator: { !$0.isLetter && !$0.isNumber })
            .filter { !skipped.contains($0.lowercased()) }

        guard let first = words.first else { return "?" }
        guard let last = words.last, words.count > 1 else {
            return String(first.prefix(2)).uppercased()
        }
        return (String(first.prefix(1)) + String(last.prefix(1))).uppercased()
    }

    var body: some View {
        art
            .frame(width: size.side, height: size.side)
            .background(accent.fill)
            .clipShape(Circle())
            .accessibilityHidden(true)
    }

    @ViewBuilder
    private var art: some View {
        if let image {
            Image(uiImage: image)
                .resizable()
                .scaledToFill()
        } else if let url {
            BookclubCachedRemoteImage(url: url) { image in
                Image(uiImage: image)
                    .resizable()
                    .scaledToFill()
            } placeholder: {
                typeset
            } failure: {
                typeset
            }
        } else {
            typeset
        }
    }

    private var typeset: some View {
        Text(initials)
            .bookclubText(size.initialsStyle)
            .foregroundStyle(accent.ink)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}
