import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { kotlin("jvm") version "2.4.21" }

// ./gradlew apiTest -Psolution   also runs the model tests in solution/
val solution = providers.gradleProperty("solution").isPresent
if (solution) kotlin.sourceSets["test"].kotlin.srcDir("solution/kotlin")

dependencies {
    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.assertj:assertj-core:3.27.7")

    // API tests (lesson 0033)
    testImplementation("io.rest-assured:rest-assured:7.0.1")
    testImplementation("io.rest-assured:kotlin-extensions:7.0.1")
    testImplementation("io.rest-assured:json-schema-validator:7.0.1")
    testImplementation("io.rest-assured:json-path-gpath:7.0.1") // new in version 7: needed for body("totalCents", ...)

    // Database checks (lesson 0033)
    testImplementation("org.postgresql:postgresql:42.7.15")
    // A real PostgreSQL as a normal process, only for the SQL exercises. No Docker needed.
    testImplementation(platform("io.zonky.test.postgres:embedded-postgres-binaries-bom:18.7.0"))
    testImplementation("io.zonky.test:embedded-postgres:2.2.3")
    testImplementation("io.zonky.test.postgres:embedded-postgres-binaries-darwin-arm64v8")
    testImplementation("io.zonky.test.postgres:embedded-postgres-binaries-linux-arm64v8")

    testImplementation("org.seleniumhq.selenium:selenium-java:4.55.0") // web (lesson 0018)
    testImplementation("io.appium:java-client:11.1.0") // mobile (lesson 0017)
    testRuntimeOnly("org.slf4j:slf4j-nop:2.0.17")
}

// Any JDK from 21 works. The compiled classes are for Java 21.
kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_21 } }
tasks.withType<JavaCompile>().configureEach { options.release = 21 }

// One Gradle task for each kind of test, because each kind needs something else to be running.
fun testTask(name: String, tag: String, about: String) = tasks.register<Test>(name) {
    group = "verification"
    description = about
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags(tag) }
    outputs.upToDateWhen { false } // the server can change although this project did not
    systemProperty("solution", solution)
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
    }
}
testTask("apiTest", "api", "REST Assured and database tests. Needs PulseOrder: ./gradlew dev in the neighbour folder.")
testTask("sqlTest", "sql", "Checks your queries in sql/. Needs nothing else.")
testTask("webTest", "web", "Selenium tests of the admin page. Needs PulseOrder and Google Chrome.")
testTask("mobileTest", "mobile", "Appium test of PulseCart. Needs an emulator and an Appium server.")
tasks.test { enabled = false } // use one of the four tasks above
