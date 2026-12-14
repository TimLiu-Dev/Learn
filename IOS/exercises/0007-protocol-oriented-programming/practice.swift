import Foundation

protocol PaymentGateway {
    var providerName: String { get }
    // TODO: 1. Promote calculateFee(cents: Int) -> Int into a formal protocol requirement
    // so conforming types dispatch through the Protocol Witness Table (PWT) instead of static extension shadowing!
}

extension PaymentGateway {
    // Default 3% fee
    func calculateFee(cents: Int) -> Int {
        (cents * 3) / 100
    }
}

struct StandardGateway: PaymentGateway {
    let providerName = "StandardStripe"
}

struct VIPZeroFeeGateway: PaymentGateway {
    let providerName = "EnterpriseDirect"
    func calculateFee(cents: Int) -> Int { 0 }
}

// TODO: 2. Implement totalNetSettlement(centsAmounts: [Int], using gateway: some PaymentGateway) -> Int
// For each amount, subtract gateway.calculateFee(cents: amount) and return the sum.
func totalNetSettlement(centsAmounts: [Int], using gateway: some PaymentGateway) -> Int {
    fatalError("TODO: Implement totalNetSettlement")
}

func runTests() {
    print("🧪 Running POP & Witness Table Dispatch Verification Tests...")
    let standard = StandardGateway()
    let vip = VIPZeroFeeGateway()
    let existentialVIP: any PaymentGateway = vip

    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: standard) == 2910, "Test 1 Failed: Standard 3% fee expected")
    assert(totalNetSettlement(centsAmounts: [1000, 2000], using: vip) == 3000, "Test 2 Failed: VIP PWT override was shadowed by protocol extension!")
    assert(existentialVIP.calculateFee(cents: 5000) == 0, "Test 3 Failed: Existential container PWT lookup failed!")
    print("  ✅ Challenge Passed: Protocol Witness Table dispatch & generic specialization verified!")
}
runTests()
