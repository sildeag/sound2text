package com.sildeag.sound2text.testharness

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.sttvosk.VoskModelProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.koin.core.context.startKoin
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose
import java.io.File
fun buildTestBenchModule(modelPath: String) = module {
    single<String>(named("voskModelPath")) { modelPath }
    single {
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    } onClose { scope ->
        scope?.cancel()
    }
    single {
        VoskModelProvider(
            modelDirPath = { get<String>(named("voskModelPath")) },
            dispatchers = get<DispatcherProvider>(),
            logger = get<Logger>()
        )
    } onClose { provider ->
        provider?.close()
    }
    single<SttEngine> {
        VoskSttEngine(
            modelProvider = get(),
            dispatchers = get(),
            logger = get()
        )
    }
    single {
        AudioFilePcmReader(dispatchers = get())
    }
    factory {
        SttFeatureViewModel(
            sttEngine = get(),
            pcmReader = get(),
            scope = get()
        )
    }
}
fun main() = runBlocking {
    val koinApp = startKoin {
        modules(
            coreModule, // provides DispatcherProvider and Logger
            buildTestBenchModule(modelPath = "/path/to/vosk-modelsmall-en-us-0.15")
        )
    }
    val viewModel = koinApp.koin.get<SttFeatureViewModel>()
    val samples = listOf(
        File("samples/sample_one.wav"),
        File("samples/sample_two.mp3")
    )
    viewModel.transcribeFiles(samples)
    // Poll or collect viewModel.uiState in your UI / test until !
    isRunning
    while (viewModel.uiState.value.isRunning) {
        kotlinx.coroutines.delay(150)
    }
    viewModel.uiState.value.items.forEach { item ->
        println("[${item.status}] ${item.fileName} -> $
        {item.transcript} ${item.error ?: ""}")
    }
    koinApp.close()
}