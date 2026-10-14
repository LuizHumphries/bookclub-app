import Foundation

/// The contract-facing facade intentionally accepts mutation IDs from its caller. A
/// retry must reuse the same ID and payload; generating one inside this layer would make
/// an otherwise safe retry look like a new user intent to the API.
@MainActor
final class ClubContractService {
    let client: APIClient

    init(client: APIClient) {
        self.client = client
    }
}
