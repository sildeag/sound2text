package com.sildeag.sound2text.appcommon

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.sildeag.sound2text.di.FeatureModuleProvider

fun main() {
    val classLoader = FeatureModuleProvider::class.java.classLoader
        ?: Thread.currentThread().contextClassLoader
    val serviceName = "META-INF/services/${FeatureModuleProvider::class.java.name}"
    val serviceUrls = classLoader?.getResources(serviceName)?.toList().orEmpty()

    println("=== KOIN DEBUG: META-INF URLs found: $serviceUrls ===")
    initKoin()
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "sound2text"
        ) {
            App()
        }
    }
}
