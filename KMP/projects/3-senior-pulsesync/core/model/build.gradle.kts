import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins { id("pulse.kmp") }

kotlin {
    // Swift sees these types too, so their public API is checked like the one in :pulse-sdk.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    sourceSets {
        commonMain.dependencies { implementation(libs.serialization.json) }
    }
}
