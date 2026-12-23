import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Every shared module applies this one plugin, so targets and settings are decided in one place.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.android.kotlin.multiplatform.library")
}

// Your work lives in src/milestones. Add -Psolutions to any command to build with src/solutions instead.
val answers = if (providers.gradleProperty("solutions").isPresent) "solutions" else "milestones"

kotlin {
    explicitApi() // every public declaration is a deliberate choice
    android {
        namespace = "dev.pulse" + project.path.replace(":", ".").replace("-", "")
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 26
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
    }
    jvm { compilerOptions { jvmTarget = JvmTarget.JVM_17 } }
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain { kotlin.srcDir("src/$answers/kotlin") }
        commonTest.dependencies { implementation(kotlin("test")) }
    }
}
