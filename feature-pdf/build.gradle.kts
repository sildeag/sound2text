plugins {
 id("internal.kmp.compose.library")
 //id("internal.kmp.room")
}

val jfxVersion: String = libs.versions.javafx.ver.get() // Gets "21.0.2" from TOML

kotlin {
 android {
  namespace = "com.sildeag.sound2text.featurepdf"
 }

 sourceSets {
  commonMain.dependencies {
   implementation(project(":core"))
   implementation(project(":ui-common"))
   implementation(project(":di"))

  }

  androidMain.dependencies {
   implementation(libs.coroutines.android)
  }
  jvmMain {
  }
 }
}

/*
plugins {
 id("internal.kmp.library")
}
kotlin {
 sourceSets {
 commonMain {
 dependencies {
 implementation(project(":core"))
 implementation(project(":ui"))
 implementation(libs.koin.core)
 implementation(libs.compose.runtime)
 }
 }
 androidMain { }
 jvmMain { }
 }
}
