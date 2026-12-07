package com.sildeag.sound2text.appcommon

import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.di.coreModule
import com.sildeag.sound2text.pdfandroid.di.androidPdfModule
import com.sildeag.sound2text.uicommon.di.uiCommonPdfModule
import java.util.ServiceLoader
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
private val androidBootstrapModule = module {
    includes(
        androidPdfModule
        // Add androidSttModule here later, mirroring jvmBootstrapModule
    )
}
actual fun initKoin(vararg platformModules: Module) {
    if (GlobalContext.getOrNull() != null) return
    val classLoader = FeatureProvider::class.java.classLoader
        ?: Thread.currentThread().contextClassLoader
    val providers = ServiceLoader
        .load(FeatureProvider::class.java, classLoader)
        .toList()
        .sortedBy { it.order }
    println("=== ANDROID KOIN DEBUG: Found ${providers.size}FeatureProviders ===")
            providers.forEach { provider ->
        println(" -> [${provider.order}] ${provider::class.java.name} (id=${provider.id}, route=${provider.route})")
    }
            startKoin {
        modules(
            buildList {
                add(coreModule)
                add(uiCommonPdfModule)
                add(module { single<List<FeatureProvider>>
                { providers } }) // keep only if UI injects List<FeatureProvider>
                add(androidBootstrapModule)
                addAll(providers.flatMap { it.koinModules })
                addAll(platformModules)
            }
        )
    }
}

/*
import android.content.Context
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module

actual fun initKoin(vararg platformModules: Module) {
    // No-op by default on Android unless context is initialized via initKoinAndroid
}

fun initKoinAndroid(appContext: Context, vararg platformModules: Module) {
    startKoin {
        androidContext(appContext)
        modules(platformModules.toList())
    }
}
*/