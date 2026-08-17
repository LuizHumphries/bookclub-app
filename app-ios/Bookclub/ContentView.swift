import SwiftUI

struct ContentView: View {
    let configuration: AppConfiguration

    var body: some View {
        NavigationStack {
            VStack(spacing: 24) {
                Image(systemName: "books.vertical.fill")
                    .font(.system(size: 56))
                    .foregroundStyle(.tint)
                    .accessibilityHidden(true)

                VStack(spacing: 8) {
                    Text("Bookclub")
                        .font(.largeTitle.bold())

                    Text("Your native iOS app is ready.")
                        .foregroundStyle(.secondary)
                }

                Text("API: \(configuration.apiBaseURL.absoluteString)")
                    .font(.footnote.monospaced())
                    .foregroundStyle(.secondary)
                    .multilineTextAlignment(.center)
                    .textSelection(.enabled)
            }
            .padding()
            .navigationTitle("Bookclub")
        }
    }
}
