plugins { id("pulse.android.app") }

android {
    namespace = "dev.pulse.android"
    defaultConfig {
        applicationId = "dev.pulse.android"
        versionCode = 1
        versionName = "1.0"
    }
}

dependencies {
    implementation(project(":pulse-sdk"))
    implementation(project(":core:rollout"))
    implementation(libs.activity.compose)
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.runtime)
}
