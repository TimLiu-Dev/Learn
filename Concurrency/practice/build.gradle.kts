import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { kotlin("jvm") version "2.3.21" }

repositories { mavenCentral() }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation(kotlin("test"))
    // A real PostgreSQL that starts inside the tests. No Docker needed.
    testImplementation("io.zonky.test:embedded-postgres:2.2.3")
    testImplementation(platform("io.zonky.test.postgres:embedded-postgres-binaries-bom:19.0.0"))
    testRuntimeOnly("io.zonky.test.postgres:embedded-postgres-binaries-darwin-arm64v8")
    testImplementation("org.jetbrains.lincheck:lincheck:4.0") // tries every thread schedule
    testRuntimeOnly("org.slf4j:slf4j-nop:2.0.17")
}

// Tests run against your code. Add -Psolution to run them against the reference answers.
val code = if (providers.gradleProperty("solution").isPresent) "solutions" else "exercises"
sourceSets.main { java.setSrcDirs(listOf("src/$code/java")) }
kotlin.sourceSets.main { kotlin.setSrcDirs(listOf("src/$code/kotlin")) }

kotlin.compilerOptions.jvmTarget = JvmTarget.JVM_21
tasks.withType<JavaCompile> { options.release = 21 }

tasks.test {
    useJUnitPlatform()
    // Unfinished exercises can hang for ever. Fail them after 30 seconds instead.
    systemProperty("junit.jupiter.execution.timeout.default", "30 s")
    systemProperty("junit.jupiter.execution.timeout.thread.mode.default", "SEPARATE_THREAD")
    outputs.upToDateWhen { false } // races are timing-dependent, so always really run
    testLogging { events("passed", "failed"); exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT }
}
