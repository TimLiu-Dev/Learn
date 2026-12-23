plugins { id("pulse.kmp") }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            api(project(":core:realtime"))
        }
        commonTest.dependencies { implementation(libs.coroutines.test) }
    }
}
