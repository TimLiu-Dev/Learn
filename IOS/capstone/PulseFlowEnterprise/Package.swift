// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "PulseFlowEnterprise",
    platforms: [
        .macOS(.v15),
        .iOS(.v18),
    ],
    products: [
        // Static linkage across local feature/core libraries to keep dyld4 pre-main launch < 400ms
        .library(name: "PulseDomain", type: .static, targets: ["PulseDomain"]),
        .library(name: "Telemetry", type: .static, targets: ["Telemetry"]),
        .library(name: "CoreNetwork", type: .static, targets: ["CoreNetwork"]),
        .library(name: "CoreDatabase", type: .static, targets: ["CoreDatabase"]),
        .library(name: "DesignSystem", type: .static, targets: ["DesignSystem"]),
        .library(name: "FeatureDashboard", type: .static, targets: ["FeatureDashboard"]),
        .executable(name: "PulseFlowVerify", targets: ["PulseFlowVerify"]),
    ],
    targets: [
        .target(name: "PulseDomain"),
        .target(name: "Telemetry", dependencies: ["PulseDomain"]),
        .target(name: "CoreNetwork", dependencies: ["PulseDomain", "Telemetry"]),
        .target(name: "CoreDatabase", dependencies: ["PulseDomain", "Telemetry"]),
        .target(name: "DesignSystem", dependencies: ["PulseDomain"]),
        .target(
            name: "FeatureDashboard",
            dependencies: [
                "PulseDomain",
                "CoreNetwork",
                "CoreDatabase",
                "DesignSystem",
                "Telemetry",
            ]
        ),
        .executableTarget(
            name: "PulseFlowVerify",
            dependencies: [
                "PulseDomain",
                "Telemetry",
                "CoreNetwork",
                "CoreDatabase",
                "DesignSystem",
                "FeatureDashboard",
            ]
        ),
    ],
    swiftLanguageModes: [.v6]
)
