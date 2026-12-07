package com.sildeag.sound2text.featurestt.di

import androidx.compose.runtime.Composable
import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.featurestt.viewmodel.SttBatchViewModel
import org.koin.compose.koinInject
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
val sttBatchFeatureModule: Module = module {
    factoryOf(::SttBatchViewModel)
}
class SttBatchFeatureProvider : FeatureProvider {
    override val id: String = "stt-batch"
    override val title: String = "Batch Transcription"
    override val route: String = "stt-batch"
    override val order: Int = 20
    override val koinModules: List<Module> =
        listOf(sttBatchFeatureModule)
    @Composable
    override fun content() {
        val viewModel: SttBatchViewModel = koinInject()
        // SttBatchScreen(viewModel = viewModel)
    }
}
