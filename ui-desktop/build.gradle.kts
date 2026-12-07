plugins {
    id("internal.kmp.compose")
    //id("internal.kmp.compose.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":core"))
            implementation(project(":appcommon"))
            implementation(project(":ui-common"))
            //implementation(project(":platform"))
            //implementation(project(":feature-recording"))
            implementation(project(":pdf-desktop"))
            //implementation(project(":stt-desktop"))

            //implementation(project(":stt-desktop"))
            //implementation(compose.desktop.currentOs)
            //implementation(libs.compose.material3)
            //implementation(libs.bundles.itext)
            //implementation(libs.vosk.model.en)
            //implementation(libs.vosk.core)
        }

        jvmMain {
            dependencies {
                implementation(libs.compose.mpp.desktop)
                runtimeOnly(libs.compose.desktop.windows.x64)
            }
            resources.srcDir("src/jvmMain/resources")
        }
    }
    targets.named<org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget>("jvm") {
        val mainCompilation = compilations.getByName("main")
        tasks.register<JavaExec>("run") {
            group = "application"
            description = "Runs the Compose Desktop application"
            mainClass.set("com.sildeag.sound2text.uidesktop.MainKt")
            classpath = mainCompilation.runtimeDependencyFiles +
                    mainCompilation.output.allOutputs
            jvmArgs("--enable-native-access=ALL-UNNAMED")
        }
    }
}
