package com.sildeag.sound2text.featurestt.di

import com.sildeag.sound2text.di.FeatureModuleProvider
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val featureSttModule: Module = module {
    factoryOf(::SttFeatureViewModel)
}

class FeatureSttProvider : FeatureModuleProvider {
    override val module: Module = featureSttModule
}