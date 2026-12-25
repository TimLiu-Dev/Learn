import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    java
    kotlin("jvm") version "2.4.21" // only the tests use Kotlin
    kotlin("plugin.spring") version "2.4.21"
    id("org.springframework.boot") version "4.2.1"
    id("info.solidsoft.pitest") version "1.19.0"
}

// ---------------------------------------------------------------- source folders
// src/dev holds the local-only server: throwaway database, demo users, fake payments. It is never packaged.
val dev = sourceSets.create("dev") {
    compileClasspath += sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().output
}
configurations["devImplementation"].extendsFrom(configurations.implementation.get())
configurations["devRuntimeOnly"].extendsFrom(configurations.runtimeOnly.get())

// ./gradlew test -Psolution   also runs the model tests in solution/
if (providers.gradleProperty("solution").isPresent) {
    sourceSets.test {
        java.srcDir("solution/java")
        kotlin.srcDir("solution/kotlin")
    }
}

// ./gradlew test -Pbug=01     replaces one production file with the broken version in bugs/01-*
providers.gradleProperty("bug").orNull?.let { number ->
    val folder = file("bugs").listFiles().orEmpty().singleOrNull { it.name.startsWith("$number-") }
        ?: error("No single folder bugs/$number-*")
    val broken = fileTree(folder) { include("**/*.java") }
    val replaced = broken.files.map { it.relativeTo(folder).path }
    replaced.forEach { check(file("src/main/java/$it").exists()) { "$folder replaces a missing file: $it" } }
    tasks.compileJava { setSource(fileTree("src/main/java") { exclude(replaced) } + broken) }
}

// ---------------------------------------------------------------- libraries
dependencies {
    implementation(platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES))
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-validation")
    implementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework.boot:spring-boot-starter-restclient")
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-flyway")
    runtimeOnly("org.flywaydb:flyway-database-postgresql")
    runtimeOnly("org.postgresql:postgresql")

    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server-test")
    testImplementation("org.springframework.boot:spring-boot-starter-restclient-test")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-flyway-test")
    testImplementation("com.ninja-squad:springmockk:5.0.1") // MockK for Kotlin tests: @MockkBean
    testImplementation("com.tngtech.archunit:archunit:1.5.1")
    testImplementation("au.com.dius.pact.provider:spring7:4.7.7") // contract test, see PulseOrderPactTest
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")

    // Testcontainers: what most teams use. Needs Docker, see PostgresContainerTest.
    testImplementation("org.springframework.boot:spring-boot-testcontainers")
    testImplementation("org.testcontainers:testcontainers-junit-jupiter")
    testImplementation("org.testcontainers:testcontainers-postgresql")

    // A real PostgreSQL started as a normal process, so the fast tests and the dev server need no Docker.
    for (use in listOf("testImplementation", "devImplementation")) {
        use(enforcedPlatform("io.zonky.test.postgres:embedded-postgres-binaries-bom:18.7.0"))
        use("io.zonky.test:embedded-postgres:2.2.3")
        use("io.zonky.test.postgres:embedded-postgres-binaries-darwin-arm64v8")
        use("io.zonky.test.postgres:embedded-postgres-binaries-linux-arm64v8")
    }
}

// ---------------------------------------------------------------- tasks
tasks.withType<JavaCompile>().configureEach { options.release = 21 }
kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_21 } }

tasks.withType<Test>().configureEach {
    jvmArgs("-XX:+EnableDynamicAgentLoading", "-Xshare:off") // Mockito and MockK attach themselves at run time
    if (JavaVersion.current() >= JavaVersion.VERSION_26) jvmArgs("--enable-final-field-mutation=ALL-UNNAMED") // Spring Security's test support
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
    }
}

tasks.test { useJUnitPlatform { excludeTags("docker", "pact") } }

// The contract with the Android app (lesson 0014). The file is written by a test in the neighbour project PulseCart.
val pactFile = file("../pulsecart-android/app/build/pacts/PulseCartAndroid-PulseOrder.json")
tasks.register<Test>("pactTest") {
    description = "Checks this API against the contract written by the Android app. Skipped when there is no contract file."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("pact") }
    if (providers.gradleProperty("solution").isPresent) filter { includeTestsMatching("com.pulseorder.solution.*") }
    testLogging { // show the whole message: it names the field that does not fit
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStackTraces = false
    }
    systemProperty("pact_do_not_track", "true") // Pact counts its users by default: switch that off
    inputs.files(pactFile) // a new contract means: run again
    onlyIf("the contract file exists") {
        if (!pactFile.exists()) logger.warn(
            "SKIPPED: there is no contract file yet. Write it first:\n" +
                "  cd ../pulsecart-android && ./gradlew :app:testDebugUnitTest --tests '*PactTest*'",
        )
        pactFile.exists()
    }
}

tasks.register<Test>("dockerTest") {
    description = "Runs the tests tagged \"docker\". They fail when Docker is not running."
    group = "verification"
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("docker") }
}

tasks.register<JavaExec>("dev") {
    description = "Starts the API on http://localhost:8080 with demo data. For your own machine only."
    group = "application"
    classpath = dev.runtimeClasspath
    mainClass = "com.pulseorder.dev.DevServer"
}

pitest {
    pitestVersion = "1.31.1"
    junit5PluginVersion = "1.2.3"
    targetClasses = setOf("com.pulseorder.domain.*")
    targetTests = setOf("com.pulseorder.domain.*", "com.pulseorder.solution.domain.*")
    mutationThreshold = 88 // the build fails below this score: reaching it is part of the exercise
    timestampedReports = false
}
