import Foundation
import Synchronization

final class LegacySensorEmitter: Sendable {
    private struct State {
        var callback: (@Sendable (Int) -> Void)?
        var isRunning: Bool = false
    }
    private let state = Mutex(State())

    var isRunning: Bool {
        state.withLock { $0.isRunning }
    }

    func start(onData: @escaping @Sendable (Int) -> Void) {
        state.withLock {
            $0.callback = onData
            $0.isRunning = true
        }
    }

    func emit(value: Int) {
        let cb = state.withLock { $0.callback }
        cb?(value)
    }

    func stop() {
        state.withLock {
            $0.isRunning = false
            $0.callback = nil
        }
    }
}

func makeEventStream(emitter: LegacySensorEmitter) -> AsyncStream<Int> {
    // TODO: Return AsyncStream(bufferingPolicy: .bufferingNewest(5)) { continuation in ... }
    // 1. Call emitter.start { value in continuation.yield(value) }
    // 2. Assign continuation.onTermination = { @Sendable _ in emitter.stop() }
    fatalError("TODO: Implement makeEventStream")
}

func runTests() async {
    print("🧪 Running AsyncStream Bridging Verification Tests...")
    let emitter = LegacySensorEmitter()

    let consumer = Task { () -> [Int] in
        var collected: [Int] = []
        for await val in makeEventStream(emitter: emitter) {
            collected.append(val)
            if collected.count == 2 { break }
        }
        return collected
    }

    while !emitter.isRunning {
        await Task.yield()
    }
    emitter.emit(value: 101)
    emitter.emit(value: 102)

    let collected = await consumer.value
    try? await Task.sleep(nanoseconds: 5_000_000)

    assert(collected == [101, 102], "Test 1 Failed: Expected [101, 102], got \(collected)")
    assert(emitter.isRunning == false, "Test 2 Failed: Emitter must stop on stream termination")
    print("  ✅ Challenge Passed: Strict Swift 6 AsyncStream bridging & termination cleanup verified!")
}
await runTests()
