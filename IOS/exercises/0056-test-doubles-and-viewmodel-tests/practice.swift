import Foundation
import Synchronization

enum ViewState: Equatable, Sendable {
    case idle
    case loading
    case loaded(String)
    case failed
}

protocol NameService: Sendable {
    func fetchName() async throws -> String
}

final class MockNameService: NameService {
    private struct SpyState {
        var stubbedResult: Result<String, Error> = .success("TestUser")
        var callCount: Int = 0
    }
    private let state = Mutex(SpyState())

    var callCount: Int { state.withLock { $0.callCount } }

    func setStub(_ result: Result<String, Error>) {
        state.withLock { $0.stubbedResult = result }
    }

    func fetchName() async throws -> String {
        let result = state.withLock { s -> Result<String, Error> in
            s.callCount += 1
            return s.stubbedResult
        }
        return try result.get()
    }
}

@MainActor
final class UserViewModel {
    private let service: any NameService
    private(set) var state: ViewState = .idle

    init(service: any NameService) {
        self.service = service
    }

    // TODO: Transition state -> .loading, await service.fetchName() -> .loaded(name), or .failed on error
    func loadData() async {
        fatalError("TODO: Implement deterministic @MainActor loadData")
    }
}

@MainActor
func runTests() async {
    print("🧪 Running Swift 6 Sendable Spy & ViewModel Verification Tests...")
    let spy = MockNameService()
    let vm = UserViewModel(service: spy)

    await vm.loadData()
    assert(vm.state == .loaded("TestUser"), "Test 1 Failed")
    assert(spy.callCount == 1, "Test 2 Failed")

    spy.setStub(.failure(URLError(.timedOut)))
    await vm.loadData()
    assert(vm.state == .failed, "Test 3 Failed")
    assert(spy.callCount == 2, "Test 4 Failed")
    print("  ✅ Challenge Passed: Swift 6 Mutex-backed Sendable spy & ViewModel transitions verified!")
}
await runTests()
