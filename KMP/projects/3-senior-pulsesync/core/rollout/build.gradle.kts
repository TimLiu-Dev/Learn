plugins { id("pulse.kmp") }

kotlin {
    sourceSets {
        commonMain.dependencies { api(libs.coroutines.core) }
        commonTest.dependencies { implementation(libs.coroutines.test) }
    }
}
