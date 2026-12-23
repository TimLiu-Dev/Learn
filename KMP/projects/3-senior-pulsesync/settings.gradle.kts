pluginManagement {
    includeBuild("build-logic")
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement { repositories { google(); mavenCentral() } }
rootProject.name = "PulseSync"
include(":core:model", ":core:realtime", ":core:rollout", ":feature:incidents", ":pulse-sdk", ":androidApp")
