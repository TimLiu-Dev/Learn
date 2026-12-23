import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

// Your work lives in src/milestones. Add -Psolutions to any command to build with src/solutions instead.
val answers = if (providers.gradleProperty("solutions").isPresent) "solutions" else "milestones"

kotlin {
    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
    android {
        namespace = "dev.fieldnotes.shared"
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = libs.versions.android.minSdk.get().toInt()
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
        androidResources { enable = true }
    }
    jvm { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "dev.fieldnotes.shared")
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir("src/$answers/kotlin")
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.lifecycle.viewmodel)
            implementation(libs.lifecycle.navigation3)
            implementation(libs.lifecycle.runtime)
            implementation(libs.navigation3.ui)
            implementation(libs.coroutines.core)
            implementation(libs.serialization.json)
            implementation(libs.ktor.core)
            implementation(libs.ktor.auth)
            implementation(libs.ktor.negotiation)
            implementation(libs.ktor.json)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.ktor.mock) // only for the built-in demo server
            implementation(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            implementation(libs.turbine)
        }
        androidMain.dependencies {
            implementation(libs.ktor.okhttp)
            implementation(libs.work.runtime)
            implementation(libs.koin.android)
        }
        iosMain.dependencies { implementation(libs.ktor.darwin) }
        jvmMain.dependencies { implementation(libs.ktor.okhttp) }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.coroutines.swing)
        }
    }
}

dependencies {
    listOf("kspAndroid", "kspJvm", "kspIosArm64", "kspIosSimulatorArm64").forEach { add(it, libs.room.compiler) }
}

room3 { schemaDirectory("$projectDir/schemas") }
