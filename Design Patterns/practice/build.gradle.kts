plugins {
    kotlin("jvm") version "2.4.21" apply false // the version Spring Boot 4.2.1 is tested with
    id("org.springframework.boot") version "4.2.1" apply false
}

// Starter and solution share the same tests: you are done when the starter passes them too.
subprojects {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("passed", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
        }
    }
}
