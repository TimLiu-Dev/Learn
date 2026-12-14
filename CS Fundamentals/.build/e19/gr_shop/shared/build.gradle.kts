plugins {
    kotlin("multiplatform") version "2.4.20"
}

repositories { mavenCentral() }

kotlin {
    jvmToolchain(25)
    jvm()                                   // -> a jar any JVM project can use, Java included
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {                                // -> a .wasm module plus .mjs glue, run in Node.js
        nodejs()
        binaries.executable()               // also build a runnable program from wasmJsMain's main()
    }

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))  // kotlin.test: the right runner for each target
        }
    }
}

tasks.withType<AbstractTestTask>().configureEach {
    testLogging {
        events("passed", "failed")
        showStandardStreams = true
    }
}

// Use the Node.js already installed on this machine instead of downloading one
rootProject.plugins.withType<org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsRootPlugin> {
    rootProject.the<org.jetbrains.kotlin.gradle.targets.wasm.nodejs.WasmNodeJsEnvSpec>().download = false
}
