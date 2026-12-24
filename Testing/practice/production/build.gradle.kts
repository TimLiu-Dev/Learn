plugins {
    `java-library`
    kotlin("jvm")
    kotlin("plugin.serialization")
}

// The code under test. It is given: you write tests for it, you do not change it.
dependencies {
    api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    api("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
}
