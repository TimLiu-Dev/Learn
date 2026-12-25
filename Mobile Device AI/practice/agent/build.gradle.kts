plugins {
    kotlin("jvm") version "2.4.0"
    application
}

repositories {
    google()
    mavenCentral()
}

dependencies {
    // The same library as litertlm-android, but for Mac, Windows and Linux. It needs Java 25 or newer.
    implementation("com.google.ai.edge.litertlm:litertlm-jvm:0.21.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
}

// Uses YOUR ToolFirewall from ../kotlin. With -Psolution it uses the answer.
sourceSets.main {
    kotlin.srcDir(if (project.hasProperty("solution")) "../kotlin/solutions" else "../kotlin/src/main/kotlin")
}

application {
    mainClass = "MainKt"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.named<JavaExec>("run") { standardInput = System.`in` }
