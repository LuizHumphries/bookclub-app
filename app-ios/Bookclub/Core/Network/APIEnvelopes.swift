import Foundation

struct APIResponse<Value> {
    let value: Value
    let response: HTTPURLResponse
}

struct APIErrorEnvelope: Decodable {
    let code: String
    let message: String
}
