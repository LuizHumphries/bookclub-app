import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

/// The only two values the share sheet may receive. A missing backend URL is a
/// token fallback, never an URL reconstructed from the API transport origin.
enum ClubInviteSharePayload: Equatable, Sendable {
    case url(URL)
    case token(String)

    init(invitation: APIIssuedClubInvitation) {
        if let shareURL = invitation.shareUrl {
            self = .url(shareURL)
        } else {
            self = .token(invitation.token)
        }
    }
}
