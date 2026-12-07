package com.sildeag.sound2text.appcommon

import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.di.FeatureRegistry
import com.sildeag.sound2text.di.FeatureRegistryImpl
import com.sildeag.sound2text.di.coreModule
import com.sildeag.sound2text.uicommon.di.uiCommonPdfModule
import com.sildeag.sound2text.uicommon.viewmodels.NavigationViewModel
import org.koin.core.module.Module
import org.koin.dsl.module
fun createBaseAppModule(providers: List<FeatureProvider>): Module =
    module {
        includes(coreModule)
        includes(uiCommonPdfModule)
        single { NavigationViewModel() }
        single<FeatureRegistry> { FeatureRegistryImpl(providers) }
    }

expect fun initKoin(vararg platformModules: Module)