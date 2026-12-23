import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { kotlin("jvm") }

repositories { mavenCentral() }

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-debug:1.11.0")
    implementation("org.openjdk.jmh:jmh-core:1.37")
    implementation("org.openjdk.jcstress:jcstress-core:0.16")
    annotationProcessor("org.openjdk.jmh:jmh-generator-annprocess:1.37")
    annotationProcessor("org.openjdk.jcstress:jcstress-core:0.16")
}

kotlin.compilerOptions.jvmTarget = JvmTarget.JVM_21
tasks.withType<JavaCompile> { options.release = 21 }

fun run(name: String, about: String, main: String, vararg arguments: String) = tasks.register<JavaExec>(name) {
    group = "proof"; description = about
    mainClass = main
    classpath = sourceSets.main.get().runtimeClasspath
    workingDir = layout.buildDirectory.dir(name).get().asFile.apply { mkdirs() }
    args(*arguments)
}

run("jcstress", "Can the CPU reorder these writes? (about 1 minute)", "org.openjdk.jcstress.Main", "-v", "-m", "quick")
run("jmh1", "Counters with 1 thread", "org.openjdk.jmh.Main", "-t", "1")
run("jmh8", "Counters with 8 threads", "org.openjdk.jmh.Main", "-t", "8")
run("mystery", "A program that hangs. Use -Pcase=1, 2 or 3", "proof.MysteryKt", providers.gradleProperty("case").getOrElse("1"))
