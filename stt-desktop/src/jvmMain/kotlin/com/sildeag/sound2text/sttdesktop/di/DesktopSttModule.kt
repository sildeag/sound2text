package com.sildeag.sound2text.sttdesktop.di

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.resource.SttResourceLoader
import com.sildeag.sound2text.core.stt.audio.AudioFileStreamer
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.audio.AudioRecorder
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.di.FeatureModuleProvider
import com.sildeag.sound2text.sttdesktop.audio.DesktopAudioRecorder
import com.sildeag.sound2text.sttdesktop.audio.FilePcmStreamer
import com.sildeag.sound2text.sttdesktop.di.VoskModelConfig
import com.sildeag.sound2text.sttdesktop.resource.DesktopSttResourceLoader
import com.sildeag.sound2text.sttdesktop.stt.vosk.VoskStreamingController
import com.sildeag.sound2text.sttdesktop.stt.vosk.VoskSttEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
import org.vosk.Model

val desktopSttModule: Module = module {
    // 1. Vosk Model Instance
    single {
        Model(VoskModelConfig.resolveModelPath())
    }

    // 2. Vosk Engine & Streaming Controller
    single<SttEngine> {
        val logger: Logger? = getOrNull()
        val modelPath = VoskModelConfig.resolveModelPath()
        VoskSttEngine(
            modelPath = modelPath,
            sampleRate = 16000,
            onPartial = { partial -> logger?.d("VoskSttEngine", "Partial: $partial") },
            onFinal = { finalText -> logger?.d("VoskSttEngine", "Final: $finalText") },
            onError = { errorMsg -> logger?.e("VoskSttEngine", errorMsg) }
        )
    }

    single<SttStreamingController> {
        VoskStreamingController(
            model = get(),
            dispatchers = get(),
            logger = get(),
            sampleRate = 16000f
        )
    }

    // 3. Desktop Audio Capture & File PCM Streamer
    single<AudioRecorder> {
        val dispatchers: DispatcherProvider = get()
        DesktopAudioRecorder(
            streamingController = get(),
            sampleRate = 16000f,
            scope = CoroutineScope(
                SupervisorJob() + dispatchers.default
            )
        )
    }

    single<AudioFileStreamer> {
        FilePcmStreamer(
            streamingController = get(),
            ioDispatcher = get<DispatcherProvider>().io
        )
    }

    //single<SttResourceLoader>(named("stt")) { DesktopSttResourceLoader() }
    single<SttResourceLoader> { DesktopSttResourceLoader() }
    // ... existing VoskSpeechEngine / SttEngine bindings appear earlier ...

}

class DesktopSttModuleProvider : FeatureModuleProvider {
    override val module: Module = desktopSttModule
}
