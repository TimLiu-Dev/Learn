plugins { id("pulse.kmp") }

kotlin {
    sourceSets {
        commonMain.dependencies { implementation(libs.serialization.json) }
    }
}
