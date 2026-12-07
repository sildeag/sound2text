plugins {
    id("internal.kmp.compose.library")
}

//val jfxVersion: String = libs.versions.javafx.ver.get()

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.androidx.navigationevent)
            //implementation(libs.coroutines.core)
            implementation(project(":di"))
            implementation(project(":core"))
        }
        
        jvmMain.dependencies {
            //implementation(compose.desktop.currentOs)
        }

        androidMain.dependencies {
            // implementation(libs.findLibrary("coroutines-android").get())
        }

        jvmTest.dependencies {
        }
    }
}

// build.gradle.kts (Root or ui-common module)
tasks.withType<org.jetbrains.kotlin.gradle.plugin.mpp.MetadataDependencyTransformationTask>().configureEach {
    notCompatibleWithConfigurationCache("Metadata dependency transformation serialization issue in KGP")
}
