plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

// ./gradlew jvmTest               -> runs the tests against YOUR code (src/exercises)
// ./gradlew jvmTest -Psolutions   -> runs the same tests against the reference answers (src/solutions)
val answers = if (providers.gradleProperty("solutions").isPresent) "solutions" else "exercises"

kotlin {
    jvm()
    iosSimulatorArm64()

    sourceSets {
        commonMain {
            kotlin.srcDir("src/$answers/kotlin")
            dependencies {
                implementation(libs.coroutines.core)
                implementation(libs.serialization.json)
                implementation(libs.ktor.core)
                implementation(libs.ktor.auth)
                implementation(libs.ktor.negotiation)
                implementation(libs.ktor.json)
            }
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            implementation(libs.turbine)
            implementation(libs.ktor.mock)
        }
    }
}
