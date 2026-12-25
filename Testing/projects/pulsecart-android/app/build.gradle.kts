plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.roborazzi)
}

fun setting(name: String) = "\"${providers.gradleProperty("pulsecart.$name").get()}\""

android {
    namespace = "com.pulsecart.android"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "com.pulsecart.android"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "MODE", setting("mode"))
        buildConfigField("String", "BASE_URL", setting("baseUrl"))
        buildConfigField("String", "ACCESS_TOKEN", setting("accessToken"))
        buildConfigField("String", "REFRESH_TOKEN", setting("refreshToken"))
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions.unitTests.isIncludeAndroidResources = true // Robolectric needs the app's resources
    // MigrationTestHelper reads the exported schemas from the assets.
    sourceSets["debug"].assets.directories.add("schemas")
}

kotlin { jvmToolchain(21) }

room { schemaDirectory("$projectDir/schemas") }

roborazzi {
    outputDir = file("src/test/screenshots") // the expected pictures, kept in git
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    compare { outputDir = layout.buildDirectory.dir("outputs/roborazzi") } // the _compare.png of a failed check
}

// -Pbug=NN: compile a copy of the sources in which one file has a bug (see bugs/).
// Each bug has its own build folder, so a buggy class can never end up in your normal build.
providers.gradleProperty("bug").orNull?.let { layout.buildDirectory = rootDir.resolve("build/bugs/$it/$name") }
seededBugDir()?.let { bug ->
    val sources = tasks.register<SourcesWithBug>("sourcesWithBug") {
        original = layout.projectDirectory.dir("src/main/kotlin")
        replacement = bug
    }
    android.sourceSets["main"].kotlin.directories.clear()
    androidComponents.onVariants { it.sources.kotlin!!.addGeneratedSourceDirectory(sources) { task -> task.output } }
}

// -Psolution: also compile the model tests.
if (providers.gradleProperty("solution").isPresent) {
    android.sourceSets["test"].kotlin.directories.add("$rootDir/solution/app")
    android.sourceSets["androidTest"].kotlin.directories.add("$rootDir/solution/app-device")
}

// The contract test (lesson 0014) writes the pact file. PulseOrder reads it from app/build/pacts.
tasks.withType<Test>().matching { it.name == "testDebugUnitTest" }.configureEach {
    val pacts = layout.buildDirectory.dir("pacts").get().asFile
    outputs.dir(pacts) // Gradle runs the tests again when the file is gone
    doFirst { pacts.deleteRecursively() } // no leftovers from a test you renamed
    systemProperty("pact.rootDir", pacts.path)
    systemProperty("pact_do_not_track", "true") // Pact counts its users by default: switch that off
}

dependencies {
    implementation(project(":domain"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.coroutines.android)
    implementation(libs.serialization.json)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.recyclerview) // only for the old XML screen in support/

    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit4)
    testImplementation(libs.truth)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.junit)
    testImplementation(libs.room.testing)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.espresso.core)
    testImplementation(libs.espresso.contrib) // RecyclerViewActions
    testImplementation(libs.pact.consumer.junit4)

    // Ready for the optional device tests in src/androidTest.
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.truth)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.uiautomator)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.espresso.contrib)
    androidTestImplementation(libs.compose.ui.test.junit4)
}
