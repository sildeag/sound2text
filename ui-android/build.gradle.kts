plugins {
    id("internal.android.application")
}

android {
    namespace = "com.sildeag.sound2text"

    defaultConfig {
        applicationId = "com.sildeag.sound2text"
        ndk {
            abiFilters += listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
        }
    }
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.koin.android)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)

    implementation(project(":core"))
    implementation(project(":di"))
    implementation(project(":appcommon"))
    implementation(project(":ui-common"))
    implementation(project(":appcommon"))
    implementation(project(":pdf-android"))
    implementation(libs.kotlinx.serialization.json)

    // Lifecycle
    implementation(libs.lifecycle.runtime.ktx)
    implementation(libs.lifecycle.viewmodel.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.compose)
}
