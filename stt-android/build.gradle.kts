plugins {
    id("internal.kmp.android.library")
}

kotlin {
    android {
        namespace = "com.sildeag.sound2text.sttandroid"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(project(":ui-common"))
        }
        androidMain.dependencies {
            implementation(libs.androidx.datastore.core)
            //implementation(libs.vosk.android)
            // implementation(libs.jna.android) // Remove to resolve duplicate class error with vosk-android
            implementation(libs.vosk.model.en)
            implementation(libs.coroutines.android)
        }
    }
}
// Use the explicit compilation target configuration for heavy, native Android AAR dependencies
dependencies {
    //"androidCompilationImplementation"(libs.pdfbox.android)
    //"androidCompilationImplementation"(libs.bundles.itext)
    "androidCompilationImplementation"(libs.vosk.android)
    // Add Koin Android Bundle here for native compilation scope
    "androidCompilationImplementation"(libs.bundles.koin.android)

    // Or if referencing the individual core Koin Android library:
    // "androidCompilationImplementation"(libs.koin.android)
}
