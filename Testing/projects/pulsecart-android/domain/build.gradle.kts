plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin { jvmToolchain(21) }

// -Pbug=NN: compile a copy of the sources in which one file has a bug (see bugs/).
// Each bug has its own build folder, so a buggy class can never end up in your normal build.
providers.gradleProperty("bug").orNull?.let { layout.buildDirectory = rootDir.resolve("build/bugs/$it/$name") }
seededBugDir()?.let { bug ->
    val sources = tasks.register<SourcesWithBug>("sourcesWithBug") {
        original = layout.projectDirectory.dir("src/main/kotlin")
        replacement = bug
        output = layout.buildDirectory.dir("sources-with-bug")
    }
    kotlin.sourceSets.main { kotlin.setSrcDirs(listOf(sources)) }
}

// -Psolution: also compile the model tests.
if (providers.gradleProperty("solution").isPresent) {
    kotlin.sourceSets.test { kotlin.srcDir(rootDir.resolve("solution/domain")) }
}

dependencies {
    api(libs.coroutines.core)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.truth)
    testImplementation(libs.coroutines.test)
}

tasks.test { useJUnitPlatform() }
