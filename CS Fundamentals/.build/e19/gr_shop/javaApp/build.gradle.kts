plugins {
    java
    application
}

repositories { mavenCentral() }

java { toolchain { languageVersion = JavaLanguageVersion.of(25) } }

dependencies {
    implementation(project(":shared"))      // Gradle picks the JVM variant of the multiplatform library
    testImplementation("org.junit.jupiter:junit-jupiter:6.0.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application { mainClass = "app.Checkout" }

tasks.test {
    useJUnitPlatform()
    testLogging { events("passed", "failed") }
}
