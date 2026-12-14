plugins {
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.jackson.databind)       // JSON, as in L32
    implementation(libs.sqlite.jdbc)            // JDBC driver with SQLite inside, as in L36
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "ledger.Main"
    applicationName = "ledger"          // installDist makes build/install/ledger/bin/ledger
    // sqlite-jdbc loads a native library; this flag silences the JDK's restricted-method warning
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}

tasks.named<Test>("test") {
    useJUnitPlatform()
    jvmArgs("--enable-native-access=ALL-UNNAMED")
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
