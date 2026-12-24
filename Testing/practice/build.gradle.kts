import info.solidsoft.gradle.pitest.PitestPluginExtension

plugins {
    kotlin("jvm") version "2.4.21" apply false
    kotlin("plugin.serialization") version "2.4.21" apply false
    id("info.solidsoft.pitest") version "1.19.0" apply false
}

// Which exercise PIT checks: ./gradlew :kotlin-starter:pitest -Pex=ex02
val exercise = providers.gradleProperty("ex").getOrElse("ex01")

configure(listOf(project(":kotlin-starter"), project(":kotlin-solution"))) {
    apply(plugin = "org.jetbrains.kotlin.jvm")
    apply(plugin = "info.solidsoft.pitest")

    dependencies {
        "implementation"(project(":production"))

        "testImplementation"(platform("org.junit:junit-bom:6.1.3"))
        "testImplementation"("org.junit.jupiter:junit-jupiter")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher")
        "testImplementation"("org.assertj:assertj-core:3.27.7")
        "testImplementation"("io.mockk:mockk:1.14.13")
        "testImplementation"("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
        "testImplementation"("app.cash.turbine:turbine:1.2.1")
        "testImplementation"("io.kotest:kotest-property:6.3.0")
        "testImplementation"("com.squareup.okhttp3:mockwebserver3:5.5.1")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("passed", "failed")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
        }
    }

    val productionClasses = project(":production").layout.buildDirectory.dir("classes/kotlin/main")
    configure<PitestPluginExtension> {
        pitestVersion = "1.31.1"
        junit5PluginVersion = "1.2.3"
        targetClasses = listOf("$exercise.*")
        targetTests = listOf("$exercise.*")
        additionalMutableCodePaths = files(productionClasses).files
        // ex10 has 28 mutants. One of them (the response is never closed) is a bonus, so 95 is enough there.
        mutationThreshold = if (exercise == "ex10") 95 else 100

        // PIT changes the code in small ways. DEFAULTS is its standard set of changes.
        // INLINE_CONSTS also changes numbers (30 becomes 31): useful where a number is the rule.
        // NON_VOID_METHOD_CALLS drops a call and uses 0 or null instead: useful where objects work together.
        mutators = when (exercise) {
            "ex03" -> listOf("DEFAULTS", "INLINE_CONSTS")
            "ex06", "ex10" -> listOf("DEFAULTS", "NON_VOID_METHOD_CALLS")
            // A suspend function without a result returns Unit. Nobody reads it, so "returns null" is no bug.
            "ex07" -> listOf("DEFAULTS", "INLINE_CONSTS", "-NULL_RETURNS")
            "ex23" -> listOf("DEFAULTS", "-NULL_RETURNS")
            else -> listOf("DEFAULTS")
        }

        // The rest removes mutants in code that the compiler writes. They are not bugs you could make.
        // get*: getters only return a field. invokeSuspend: coroutine bookkeeping, in ex07 without logic of ours.
        excludedMethods = if (exercise == "ex07") listOf("get*", "invokeSuspend") else listOf("get*")
        // JSON code from the serialization plugin.
        excludedClasses = listOf("*\$\$serializer")
        // PIT skips every line that calls one of these. ResultKt: checks in every suspend function.
        // Intrinsics (ex23): null checks around Java calls. Json (ex10): the insides of decodeFromString.
        avoidCallsTo = when (exercise) {
            "ex10" -> listOf("kotlin.ResultKt", "kotlinx.serialization.json")
            "ex23" -> listOf("kotlin.ResultKt", "kotlin.jvm.internal")
            else -> listOf("kotlin.ResultKt")
        }

        reportDir = layout.buildDirectory.dir("reports/pitest/$exercise")
        timestampedReports = false
        outputFormats = listOf("HTML", "XML")
        threads = 4
    }
    tasks.named("pitest") { dependsOn(":production:classes") }

    // Runs the ex23 tests 20 times, each time in a new JVM and in another random order.
    // Run number N uses seed N, so a failing order can be repeated: ./gradlew :kotlin-starter:ex23Run7
    val runs = (1..20).map { seed ->
        tasks.register<Test>("ex23Run$seed") {
            val test = tasks.named<Test>("test").get()
            testClassesDirs = test.testClassesDirs
            classpath = test.classpath
            filter { includeTestsMatching("ex23.*") }
            systemProperty("junit.jupiter.testmethod.order.default", "org.junit.jupiter.api.MethodOrderer\$Random")
            systemProperty("junit.jupiter.execution.order.random.seed", seed)
            outputs.upToDateWhen { false }
            ignoreFailures = gradle.startParameter.taskNames.any { it.endsWith("repeatEx23") } // count first, fail at the end
        }
    }
    tasks.register("repeatEx23") {
        dependsOn(runs)
        val results = layout.buildDirectory.dir("test-results")
        doLast {
            val failed = (1..20).filter { seed ->
                results.get().dir("ex23Run$seed").asFileTree.any { it.extension == "xml" && "<failure" in it.readText() }
            }
            println("ex23: ${20 - failed.size} of 20 runs passed")
            if (failed.isNotEmpty()) throw GradleException("ex23 is flaky. Failed runs: $failed")
        }
    }
}
