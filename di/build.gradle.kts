plugins {
    id("internal.kmp.compose.library")
}


kotlin {
    // Keep your other targets (like jvm() if you are targeting desktop Compose)
    jvm()

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            //implementation(project(":platform"))
            //implementation(project(":settings"))
            //implementation(project(":storage"))
            implementation(libs.compose.mpp.runtime)
        }

        androidMain.dependencies {
            //implementation(project(":pdf-android"))
        }

        jvmMain.dependencies {
            //implementation(project(":pdf-desktop"))
        }
    }
}
