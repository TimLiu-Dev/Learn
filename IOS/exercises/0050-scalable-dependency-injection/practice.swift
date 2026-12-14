import Foundation
import Synchronization

enum ScopeLifetime: Sendable {
    case singleton
    case transient
}

final class ServiceContainer: Sendable {
    private struct Registration {
        let lifetime: ScopeLifetime
        let factory: @Sendable () -> Any
    }
    private struct State {
        var registrations: [ObjectIdentifier: Registration] = [:]
        var singletons: [ObjectIdentifier: Any] = [:]
    }
    private let state = Mutex(State())

    func register<T>(_ type: T.Type, lifetime: ScopeLifetime = .singleton, factory: @escaping @Sendable () -> T) {
        let key = ObjectIdentifier(type)
        state.withLock {
            $0.registrations[key] = Registration(lifetime: lifetime, factory: factory)
            $0.singletons.removeValue(forKey: key) // Clear stale singleton on test override!
        }
    }

    // TODO: Resolve T.Type:
    // - If lifetime == .singleton and a cached instance exists in `singletons[key]`, return it as? T
    // - Otherwise invoke `registration.factory()`; if lifetime == .singleton, cache it in `singletons[key]` before returning!
    func resolve<T>(_ type: T.Type) -> T? {
        fatalError("TODO: Implement thread-safe singleton vs transient resolution")
    }
}

protocol AnalyticsClient: AnyObject, Sendable { var instanceID: UUID { get } }
final class LiveAnalytics: AnalyticsClient { let instanceID = UUID() }
final class MockAnalytics: AnalyticsClient { let instanceID = UUID() }

func runTests() {
    print("🧪 Running Thread-Safe Scoped DI Container Verification Tests...")
    let container = ServiceContainer()
    container.register((any AnalyticsClient).self, lifetime: .singleton) { LiveAnalytics() }

    let a1 = container.resolve((any AnalyticsClient).self)!
    let a2 = container.resolve((any AnalyticsClient).self)!
    assert(a1.instanceID == a2.instanceID, "Test 1 Failed: Singleton must reuse cached instance")

    // Override with transient mock in unit test
    container.register((any AnalyticsClient).self, lifetime: .transient) { MockAnalytics() }
    let m1 = container.resolve((any AnalyticsClient).self)!
    let m2 = container.resolve((any AnalyticsClient).self)!
    assert(m1 is MockAnalytics, "Test 2 Failed: Override did not evict previous singleton")
    assert(m1.instanceID != m2.instanceID, "Test 3 Failed: Transient scope must create fresh instance per resolve")
    print("  ✅ Challenge Passed: Thread-safe singleton/transient DI container verified!")
}
runTests()
