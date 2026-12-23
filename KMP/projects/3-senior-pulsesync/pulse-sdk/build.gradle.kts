import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

// The umbrella: the ONE framework iOS links. Two Kotlin frameworks in one app would each bring
// their own copy of the runtime, and their types would not match.
plugins { id("pulse.kmp") }

kotlin {
    // Records the public API in api/. A change you did not mean to make fails the check.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "PulseSdk"
            isStatic = true
            binaryOption("bundleId", "dev.pulse.sdk")
            // Only what Swift needs to name. :core:rollout and :core:realtime stay hidden.
            export(project(":core:model"))
            export(project(":feature:incidents"))
        }
    }
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(project(":feature:incidents"))
        }
        commonTest.dependencies { implementation(libs.coroutines.test) }
    }
}
