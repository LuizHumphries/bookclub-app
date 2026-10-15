import SwiftUI

struct BookSearchDetailRouteView: View {
    let itemID: String
    let model: SearchViewModel

    @Environment(AppSettings.self) private var settings

    private var copy: BookclubCopy {
        BookclubCopy(language: settings.language)
    }

    var body: some View {
        if let item = model.item(withID: itemID) {
            BookSearchDetailView(item: item, model: model)
        } else {
            BookclubPage(flow: .form, backdrop: .none, topPadding: BookclubSpace.s2) {
                BookclubNotice(text: copy.searchFailed, isError: true)
            }
            .navigationTitle(copy.searchDetailsTitle)
            .navigationBarTitleDisplayMode(.inline)
        }
    }
}
