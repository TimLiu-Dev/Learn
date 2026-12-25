plugins {
    kotlin("jvm") version "2.4.21" apply false
}

configure(subprojects.filter { it.name == "starter" || it.name == "solution" }) {
    val exercise = projectDir.parentFile
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "application")

    // The same judge tests run against your code and against the solution.
    extensions.configure<SourceSetContainer> {
        named("test") { java.srcDir(exercise.resolve("judge")) }
    }
    extensions.configure<org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension> {
        sourceSets.named("test") { kotlin.srcDir(exercise.resolve("judge")) }
    }
    extensions.configure<JavaApplication> { mainClass = "${exercise.name}.MainKt" }

    dependencies {
        "testImplementation"(platform("org.junit:junit-bom:6.1.3"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("passed", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
            showStackTraces = false
        }
    }

    // Extra libraries for one exercise, for example "implementation"("group:name:version")
    exercise.resolve("extra.gradle.kts").takeIf { it.exists() }?.let { apply(from = it) }
}
