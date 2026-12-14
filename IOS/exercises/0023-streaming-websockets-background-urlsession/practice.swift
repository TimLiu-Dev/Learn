import Foundation

struct SSEMessage: Equatable, Sendable {
    let id: String?
    let event: String
    let data: String
}

enum SSEParser {
    // Parse an async sequence of raw lines following the W3C SSE spec:
    // - Lines starting with ":" are comments (ignore)
    // - "id: <val>" sets current event id
    // - "event: <val>" sets current event name (defaults to "message" if omitted)
    // - "data: <val>" appends <val> to current data buffer (multiple data lines join with "\n")
    // - If a data payload equals "[DONE]", immediately stop parsing and return emitted messages
    // - An empty line ("") flushes the current event IF at least one data line was buffered, then resets id/event/data
    static func consumeStream<S: AsyncSequence>(lines: S) async throws -> [SSEMessage] where S.Element == String {
        // TODO: Implement streaming SSE frame state machine
        fatalError("TODO: Implement consumeStream")
    }
}

enum ReconnectSchedule {
    // TODO: Compute min(maxMs, baseMs * (2 ^ attempt)) for attempt >= 0 (e.g. attempt 0 -> baseMs)
    static func delayMilliseconds(attempt: Int, baseMs: Int = 500, maxMs: Int = 16_000) -> Int {
        fatalError("TODO: Implement delayMilliseconds")
    }
}

struct MockAsyncLines: AsyncSequence {
    typealias Element = String
    let lines: [String]
    struct AsyncIterator: AsyncIteratorProtocol {
        var idx = 0
        let lines: [String]
        mutating func next() async -> String? {
            guard idx < lines.count else { return nil }
            defer { idx += 1 }
            return lines[idx]
        }
    }
    func makeAsyncIterator() -> AsyncIterator { AsyncIterator(lines: lines) }
}

func runTests() async throws {
    print("🧪 Running Lesson 2.12 Verification Tests...")
    let raw = [
        ": keep-alive comment",
        "id: evt_1",
        "event: token",
        "data: Hello",
        "data: World",
        "",
        "data: Second chunk",
        "",
        "data: [DONE]",
        "data: Ignored after DONE",
        ""
    ]
    let parsed = try await SSEParser.consumeStream(lines: MockAsyncLines(lines: raw))
    assert(parsed.count == 2, "Test 1 Failed: Expected 2 messages, got \(parsed.count)")
    assert(parsed[0] == SSEMessage(id: "evt_1", event: "token", data: "Hello\nWorld"), "Test 2 Failed")
    assert(parsed[1] == SSEMessage(id: nil, event: "message", data: "Second chunk"), "Test 3 Failed")

    assert(ReconnectSchedule.delayMilliseconds(attempt: 0) == 500, "Test 4A Failed")
    assert(ReconnectSchedule.delayMilliseconds(attempt: 3) == 4000, "Test 4B Failed")
    assert(ReconnectSchedule.delayMilliseconds(attempt: 9) == 16_000, "Test 4C Failed: Must cap at maxMs")
    print("  ✅ Challenge Passed: Streaming SSE frame parser & exponential backoff verified!")
}
try await runTests()
