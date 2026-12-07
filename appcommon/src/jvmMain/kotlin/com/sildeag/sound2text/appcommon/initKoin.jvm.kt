package com.sildeag.sound2text.appcommon
import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.pdfdesktop.di.desktopPdfFormScannerModule
import com.sildeag.sound2text.pdfdesktop.di.desktopPdfModule
import com.sildeag.sound2text.pdfdesktop.di.desktopPdfProcessorModule
import com.sildeag.sound2text.pdfdesktop.di.desktopPdfResourceLoaderModule
import com.sildeag.sound2text.sttdesktop.di.desktopSttModule
import java.util.ServiceLoader
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module
private val jvmBootstrapModule = module {
    includes(
        desktopSttModule,
        desktopPdfModule,
        desktopPdfProcessorModule,
        desktopPdfFormScannerModule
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
    println("=== JVM KOIN DEBUG: Found ${providers.size} FeatureProviders ===")
            providers.forEach { provider ->
        println(" -> [${provider.order}] ${provider::class.java.name}(id=${provider.id}, route=${provider.route})")
    }
            startKoin {
        modules(
            buildList {
                add(createBaseAppModule(providers))
                add(jvmBootstrapModule)
                addAll(providers.flatMap { it.koinModules })
                addAll(platformModules)
            }
        )
    }
}

/*
import com.sildeag.sound2text.core.feature.FeatureProvider
import com.sildeag.sound2text.di.FeatureRegistry
import com.sildeag.sound2text.di.FeatureRegistryImpl
import java.util.ServiceLoader
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.module

actual fun initKoin(vararg platformModules: Module) {
    val classLoader = FeatureProvider::class.java.classLoader
        ?: Thread.currentThread().contextClassLoader

    val providers = ServiceLoader
        .load(FeatureProvider::class.java, classLoader)
        .toList()
        .sortedBy { it.order }

    println("=== KOIN DEBUG: Found ${providers.size} FeatureProviders ===")
    providers.forEach { provider ->
        println(" -> [${provider.order}] ${provider::class.java.name} (id=${provider.id}, route=${provider.route})")
    }

    val registryModule = module {
        single<FeatureRegistry> { FeatureRegistryImpl(providers) }
    }

    startKoin {
        modules(
            buildList {
                add(masterDiModule)
                add(registryModule)
                addAll(providers.flatMap { it.koinModules })
                addAll(platformModules)
            }
        )
    }
}

 */
/*
import com.sildeag.sound2text.di.FeatureModuleProvider
import java.util.ServiceLoader
import org.koin.core.context.startKoin
import org.koin.core.module.Module


actual fun initKoin(vararg platformModules: Module) {
    val classLoader = Thread.currentThread().contextClassLoader
        ?: FeatureModuleProvider::class.java.classLoader
    val providers = ServiceLoader
        .load(FeatureModuleProvider::class.java, classLoader)
        .toList()
    println("=== KOIN DEBUG: Found ${providers.size}FeatureModuleProviders ===")
            providers.forEach {
        println(" -> Provider: ${it::class.java.name}, module: ${it.module}")
    }
            startKoin {
        modules(
            buildList {
                add(masterDiModule)
                addAll(providers.map { it.module })
                addAll(platformModules)
            }
        )
    }
}

 */
/*
package com.sildeag.sound2text.appcommon.di

import com.sildeag.sound2text.appcommon.di.AppKoinModules.allModules
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.module.Module
fun initAppKoin(
    platformAudioModules: List<Module>,
    engineAndStreamingModules: List<Module>,
    onKoinStarted: (org.koin.core.KoinApplication.() -> Unit)? = null
) {
    if (GlobalContext.getOrNull() != null) return
    startKoin {
        onKoinStarted?.invoke(this)
        val baseModules = allModules(engineAndStreamingModules)
        // Replace or supplement audio modules per target as needed
        modules(baseModules + platformAudioModules)
    }
}
*/