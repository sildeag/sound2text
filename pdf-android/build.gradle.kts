plugins {
    id("internal.kmp.android.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(project(":ui-common"))
            //// implementation(project(":di"))
        }

        commonTest.dependencies {
            implementation(project(":core"))
        }

        // Leave androidMain strictly for KMP-compatible libraries
        androidMain.dependencies {
            implementation(libs.androidx.compose.ui.graphics)
            implementation(libs.coroutines.android)
        }
    }
}

// Use the explicit compilation target configuration for heavy, native Android AAR dependencies
dependencies {
    "androidCompilationImplementation"(libs.pdfbox.android)
    "androidCompilationImplementation"(libs.bundles.itext)
    //"androidCompilationImplementation"(libs.vosk.android)
    // Add Koin Android Bundle here for native compilation scope
    "androidCompilationImplementation"(libs.bundles.koin.android)

    // Or if referencing the individual core Koin Android library:
    // "androidCompilationImplementation"(libs.koin.android)
}
