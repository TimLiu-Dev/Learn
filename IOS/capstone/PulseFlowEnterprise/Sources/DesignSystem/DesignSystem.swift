import Foundation
import PulseDomain
import SwiftUI

public struct PulseDesignTokens: Sendable, Equatable {
    public let baseCardPadding: CGFloat
    public let elevatedContrast: Bool

    public init(baseCardPadding: CGFloat = 16, elevatedContrast: Bool = false) {
        self.baseCardPadding = baseCardPadding
        self.elevatedContrast = elevatedContrast
    }

    public func scaledPadding(for size: DynamicTypeSize) -> CGFloat {
        let factor: CGFloat = size.isAccessibilitySize ? 1.5 : 1.0
        return (baseCardPadding * factor) + (elevatedContrast ? 2.0 : 0.0)
    }
}

private struct PulseTokensEnvironmentKey: EnvironmentKey {
    static let defaultValue = PulseDesignTokens()
}

extension EnvironmentValues {
    public var pulseTokens: PulseDesignTokens {
        get { self[PulseTokensEnvironmentKey.self] }
        set { self[PulseTokensEnvironmentKey.self] = newValue }
    }
}

public struct DashboardCardSpec: Equatable, Sendable {
    public let title: String
    public let severity: IncidentSeverity

    public init(title: String, severity: IncidentSeverity) {
        self.title = title
        self.severity = severity
    }
}

/// Custom `@resultBuilder` DSL mirroring `@ViewBuilder` static tree construction
@resultBuilder
public struct DashboardCardBuilder {
    public static func buildExpression(_ card: DashboardCardSpec) -> [DashboardCardSpec] {
        [card]
    }

    public static func buildBlock(_ components: [DashboardCardSpec]...) -> [DashboardCardSpec] {
        components.flatMap { $0 }
    }

    public static func buildOptional(_ component: [DashboardCardSpec]?) -> [DashboardCardSpec] {
        component ?? []
    }

    public static func buildEither(first component: [DashboardCardSpec]) -> [DashboardCardSpec] {
        component
    }

    public static func buildEither(second component: [DashboardCardSpec]) -> [DashboardCardSpec] {
        component
    }

    public static func buildArray(_ components: [[DashboardCardSpec]]) -> [DashboardCardSpec] {
        components.flatMap { $0 }
    }
}

public func makeDashboardCards(@DashboardCardBuilder _ content: () -> [DashboardCardSpec]) -> [DashboardCardSpec] {
    content()
}
