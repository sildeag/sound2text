plugins {
    //id("internal.kmp.library") // was this only
    id("internal.kmp.compose.library")
    //id("internal.jvm") must not use this as it conflicts with KMP sourceSets
}

kotlin {
    android {
        namespace = "com.sildeag.sound2text.pdfdesktop"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            implementation(project(":ui-common"))
            ////implementation(project(":di"))
            implementation(libs.bundles.itext)
            implementation(libs.compose.mpp.ui)
            //implementation(libs.coroutines.core)
        }

        jvmMain.dependencies {
            implementation(libs.pdfbox)
            implementation(libs.djl.api)
            runtimeOnly(libs.djl.onnx)
            implementation(libs.compose.mpp.desktop)
        }

        androidMain.dependencies {
        }
    }
}
