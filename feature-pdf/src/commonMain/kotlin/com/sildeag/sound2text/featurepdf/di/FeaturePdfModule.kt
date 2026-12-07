package com.sildeag.sound2text.featurepdf.di

import com.sildeag.sound2text.featurepdf.viewmodel.FormDiscoveryViewModel
import com.sildeag.sound2text.featurepdf.viewmodel.PdfFeatureViewModel
import org.koin.core.module.Module
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module

val featurePdfModule: Module = module {
    // 1. Bind :feature-pdf implementations of :core interfaces
    // Replace the right-hand sides with your concrete class names in :feature-pdf:
    // single<PdfTextExtractor> { PdfBoxTextExtractor(dispatchers = get()) }
    // single<PdfRenderer> { PdfBoxRenderer(dispatchers = get()) }
    // single<SttFormManager> { DefaultSttFormManager(dispatchers = get()) }

    // 2. ViewModels injected into PdfFeatureProvider.content()
    factoryOf(::PdfFeatureViewModel)
    factoryOf(::FormDiscoveryViewModel)
}