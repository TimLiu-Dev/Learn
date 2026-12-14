import Foundation
import Combine

func consumeUniquePositiveValues<P: Publisher>(
    from publisher: P,
    limit: Int
) async -> [Int] where P.Output == Int, P.Failure == Never {
    // TODO: 1. Guard limit > 0 else { return [] }
    // TODO: 2. Build pipeline: publisher.filter { $0 > 0 }.removeDuplicates()
    // TODO: 3. Iterate `for await val in pipeline.values`, collect `limit` items, then break and return them
    fatalError("TODO: Implement Combine -> AsyncSequence pipeline")
}

func runTests() async {
    print("🧪 Running Combine to Swift Concurrency Verification Tests...")
    let streamPublisher = [10, 10, -4, 25, 25, 0, 40, 99].publisher
    let results = await consumeUniquePositiveValues(from: streamPublisher, limit: 3)
    assert(results == [10, 25, 40], "Test 1 Failed: Expected [10, 25, 40], got \(results)")

    let emptyResults = await consumeUniquePositiveValues(from: [-5, 0].publisher, limit: 2)
    assert(emptyResults.isEmpty, "Test 2 Failed: Expected empty array for non-positive inputs")
    print("  ✅ Challenge Passed: Combine operator pipeline + .values AsyncSequence verified under Swift 6!")
}
await runTests()
