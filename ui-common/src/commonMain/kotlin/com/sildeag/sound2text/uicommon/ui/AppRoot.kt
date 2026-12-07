package com.sildeag.sound2text.uicommon.ui
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sildeag.sound2text.di.FeatureRegistry

import com.sildeag.sound2text.uicommon.navigation.Toolbar
import com.sildeag.sound2text.uicommon.theme.AppTheme
import com.sildeag.sound2text.uicommon.viewmodels.NavigationViewModel

import org.koin.compose.koinInject
@Composable
fun AppRoot(
    navVm: NavigationViewModel = koinInject(),
    featureRegistry: FeatureRegistry = koinInject()
) {
    val currentRoute by navVm.route.collectAsState()
    val canGoBack by navVm.canGoBack.collectAsState()
    val features = featureRegistry.processors
    val activeFeature = featureRegistry.findByRoute(currentRoute)
    val toolbarTitle = activeFeature?.title
        ?: currentRoute.replaceFirstChar { it.uppercase() }

    LaunchedEffect(features, activeFeature) {
        if (activeFeature == null && features.isNotEmpty()) {
            navVm.selectTab(features.first().route)
        }
    }

    AppTheme {
        Scaffold(
            topBar = {
                Toolbar(
                    title = toolbarTitle,
                    onBack = if (canGoBack) {
                        { navVm.pop() }
                    } else null
                )
            },
            bottomBar = {
                if (features.isNotEmpty()) {
                    NavigationBar {
                        features.forEach { feature ->
                            NavigationBarItem(
                                selected = currentRoute ==
                                        feature.route,
                                onClick =
                                    { navVm.selectTab(feature.route) },
                                label = { Text(feature.title) },
                                icon = {}
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize()
            ) {
                when {
                    activeFeature != null -> activeFeature.content()
                    features.isEmpty() -> Text(
                        text = "No features registered.",
                        modifier = Modifier.padding(16.dp)
                    )
                    else -> features.first().content()
                }
            }
        }
    }
}



/*
package com.sildeag.wac2wav.uicommon.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.sildeag.sound2text.uicommon.navigation.NavigationHost
import com.sildeag.sound2text.uicommon.navigation.Toolbar
import com.sildeag.wac2wav.uicommon.screens.RecordingScreen
import com.sildeag.wac2wav.uicommon.theme.AppTheme
import com.sildeag.wac2wav.uicommon.viewmodels.NavigationViewModel
import org.koin.compose.koinInject

@Composable
fun AppRoot(
    navVm: NavigationViewModel = koinInject(), // Direct Koin injection inside Compose
    renderPdfScreen: @Composable (String, Int) -> Unit
) {
    val currentRoute by navVm.route.collectAsState()
    val canGoBack by navVm.canGoBack.collectAsState()
    AppTheme {
        Scaffold(
            topBar = {
                Toolbar(
                    title = currentRoute.replaceFirstChar { it.uppercase() },
                    onBack = if (canGoBack) {
                        { navVm.pop() }
                    } else null
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.padding(paddingValues)) {
                NavigationHost(
                    route = currentRoute,
                    home = { HomeScreen() },
                    recording = { RecordingScreen() },
                    pdfWizard = { renderPdfScreen("path/to/doc.pdf", 1) }
                )
            }
        }
    }
}
*/