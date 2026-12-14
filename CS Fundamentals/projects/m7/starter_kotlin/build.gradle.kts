plugins {
    kotlin("jvm") version "2.4.0"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.jetbrains.kotlin:kotlin-test")
    testImplementation("org.junit.jupiter:junit-jupiter-engine:6.0.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Mixed sources: the legacy Java stays in src/main/java, new Kotlin goes in src/main/kotlin.
// Kotlin compiles first and can see the Java sources; javac then compiles the Java against
// the Kotlin classes, so calls work in both directions while you strangle the legacy.
kotlin {
    jvmToolchain(25)
}

application {
    mainClass = "libsys.Main"
    applicationDefaultJvmArgs = listOf("-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8")
}

tasks.withType<JavaCompile>().configureEach {
    // The legacy uses a @Deprecated class on purpose; keep the build quiet about it.
    options.compilerArgs.add("-Xlint:-deprecation")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
