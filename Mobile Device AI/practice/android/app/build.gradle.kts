plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.example.edgelens"
    // Android 17 QPR2. The newest Compose needs at least 37.1. Install it in the SDK Manager.
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "com.example.edgelens"
        minSdk = 31
        targetSdk = 36
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    // Remove the // when you reach the lesson:
    // implementation("com.google.mlkit:genai-prompt:1.0.0")                          // L05
    // implementation("androidx.camera:camera-camera2:1.7.0")                         // L06
    // implementation("androidx.camera:camera-lifecycle:1.7.0")                       // L06
    // implementation("androidx.camera:camera-view:1.7.0")                            // L06
    // implementation("com.google.ai.edge.litert:litert:2.5.0")                       // L06, delete it in L07
    // implementation("com.google.ai.edge.litert:litert-gpu:2.5.0")                   // L06, delete it in L07
    // implementation("com.google.ai.edge.litert:litert-api:2.5.0")                   // L07
    // implementation("com.google.ai.edge.litertlm:litertlm-android:0.21.0")          // L07
    // implementation("com.google.ai.edge.litert:litert-npu-runtime-qualcomm:2.5.0")  // L12
    // implementation("com.qualcomm.qti:qnn-runtime:2.50.0")                          // L12
    // implementation("androidx.sqlite:sqlite-bundled:2.7.1")                         // L13

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    androidTestImplementation("androidx.test:core:1.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
}
