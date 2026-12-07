package com.sildeag.sound2text.featurestt.di

import androidx.compose.runtime.Composable
import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.featurestt.ui.SttScreen
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel
import org.koin.compose.koinInject
import org.koin.core.module.Module
import org.koin.mp.KoinPlatformTools

class SttFeatureProvider : FeatureProvider {
    override val id: String = "stt"
    override val title: String = "Speech to Text"
    override val route: String = "stt"
    override val order: Int = 10
    override val koinModules: List<Module> = listOf(featureSttModule)

    /*
    @Composable
    override fun Content() {
        val koin = KoinPlatformTools.defaultContext().get()
        val viewModel: SttFeatureViewModel = koin.get()
        SttScreen(viewModel = viewModel)
    }
    */
    @Composable
    override fun content() {
        val viewModel: SttFeatureViewModel = koinInject()
        SttScreen(viewModel = viewModel)
    }
}