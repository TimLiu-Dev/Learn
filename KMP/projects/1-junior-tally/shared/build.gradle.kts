import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

// Your work lives in src/milestones. Add -Psolutions to any command to build with src/solutions instead.
val answers = if (providers.gradleProperty("solutions").isPresent) "solutions" else "milestones"

kotlin {
    android {
        namespace = "dev.tally.shared"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
        androidResources { enable = true }
    }
    // The JVM target exists so tests run in seconds, with no emulator.
    jvm { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("src/$answers/kotlin")
            dependencies {
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.material3)
                implementation(libs.compose.resources)
                implementation(libs.lifecycle.viewmodel)
                implementation(libs.lifecycle.runtime)
                implementation(libs.navigation3.ui)
                implementation(libs.coroutines.core)
                implementation(libs.serialization.json)
                implementation(libs.datastore.preferences)
                implementation(libs.datetime)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            implementation(libs.turbine)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.coroutines.swing)
        }
    }
}

compose.resources { packageOfResClass = "dev.tally.resources" }
