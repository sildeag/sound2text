package com.sildeag.sound2text.core.feature

import androidx.compose.runtime.Composable
import org.koin.core.module.Module

interface FeatureProvider {
    val id: String
    val title: String
    val route: String
    val order: Int
    val koinModules: List<Module>

    @Composable
    fun content()
}