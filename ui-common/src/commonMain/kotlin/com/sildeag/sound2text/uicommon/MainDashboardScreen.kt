package com.sildeag.sound2text.uicommon

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sildeag.sound2text.di.FeatureRegistry

@Composable
fun MainDashboardScreen(
    featureRegistry: FeatureRegistry,
    modifier: Modifier = Modifier
) {
    val features = featureRegistry.processors
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    val safeIndex = if (features.isEmpty()) {
        0
    } else {
        selectedTab.coerceIn(0, features.lastIndex)
    }

    LaunchedEffect(features) {
        if (selectedTab != safeIndex) {
            selectedTab = safeIndex
        }
        println("=== KOIN DEBUG: Found ${features.size} featureRegistry.processors ===")
        features.forEach { feature ->
            println(" -> processor: ${feature::class.qualifiedName}, title: ${feature.title}")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            if (features.isNotEmpty()) {
                NavigationBar {
                    features.forEachIndexed { index, feature ->
                        NavigationBarItem(
                            selected = safeIndex == index,
                            onClick = { selectedTab = index },
                            label = {
                                Text(
                                    text = feature.title,
                                    maxLines = 1
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.Widgets,
                                    contentDescription = feature.title
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            if (features.isEmpty()) {
                Text(
                    text = "No features registered!",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                features[safeIndex].content()
            }
        }
    }
}
