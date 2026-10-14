import Foundation
import Observation
import PhotosUI
import SwiftUI
import UIKit

struct ClubBookSearchLoading: View {
    let label: String
    var body: some View { BookclubSearchLoadingRows(label: label, showsDetails: false) }
}
