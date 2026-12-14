plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    // JSON for /login and the token's header and payload
    implementation("tools.jackson.core:jackson-databind:3.2.4")

    testImplementation("org.junit.jupiter:junit-jupiter:6.0.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "chat.Main"
    applicationName = "chat"            // installDist makes build/install/chat/bin/chat
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
