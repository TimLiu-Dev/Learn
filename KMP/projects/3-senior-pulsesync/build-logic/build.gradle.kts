plugins { `kotlin-dsl` }

dependencies {
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.serialization)
    implementation(libs.gradle.compose.compiler)
    implementation(libs.gradle.android)
}
