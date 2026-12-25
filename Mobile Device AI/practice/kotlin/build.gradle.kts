plugins { kotlin("jvm") version "2.4.0" }

repositories { mavenCentral() }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
}

// ./gradlew test            -> runs the tests on YOUR code in src/main/kotlin
// ./gradlew test -Psolution -> runs the same tests on the answers in solutions/
if (project.hasProperty("solution")) {
    sourceSets.main { kotlin.setSrcDirs(listOf("solutions")) }
}

tasks.test { useJUnitPlatform() }
