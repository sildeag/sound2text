package com.sildeag.sound2text.appcommon

import androidx.compose.runtime.Composable
import com.sildeag.sound2text.di.FeatureRegistry
import com.sildeag.sound2text.uicommon.MainDashboardScreen
import com.sildeag.sound2text.uicommon.ui.AppRoot
import com.sildeag.sound2text.uicommon.viewmodels.NavigationViewModel
import org.koin.compose.koinInject

@Composable
fun App() {
    // koinInject works across Android, JVM/Desktop, iOS, WASM
    val featureRegistry: FeatureRegistry = koinInject()
    val navVm: NavigationViewModel = koinInject()
    //MainDashboardScreen(featureRegistry = featureRegistry)
    AppRoot(navVm = navVm,featureRegistry = featureRegistry)
}