package com.sildeag.sound2text.sttdesktop.di

import com.sildeag.sound2text.sttdesktop.di.VoskModelConfig
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.sttdesktop.stt.vosk.VoskStreamingController
import com.sildeag.sound2text.sttdesktop.stt.vosk.VoskSttEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import org.koin.core.module.Module
import org.koin.dsl.module

class VoskResultStream(
    private val scope: CoroutineScope
) {
    private val _results = MutableSharedFlow<SttResult>(extraBufferCapacity = 64)
    val results: SharedFlow<SttResult> = _results.asSharedFlow()

    fun emitPartial(text: String) {
        scope.launch { _results.emit(SttResult.Partial(text)) }
    }

    fun emitFinal(text: String) {
        scope.launch { _results.emit(SttResult.Final(text)) }
    }

    fun emitError(message: String) {
        scope.launch { _results.emit(SttResult.Error(message)) }
    }
}


val sttEngineBindingModule: Module = module {
    single<SttEngine> {
        val logger: Logger = get()
        val modelPath = VoskModelConfig.resolveModelPath()

        VoskSttEngine(
            modelPath = modelPath,
            sampleRate = 16000,
            onPartial = { partial -> logger.d("VoskSttEngine", "Partial: $partial") },
            onFinal = { finalText -> logger.d("VoskSttEngine", "Final: $finalText") },
            onError = { errorMsg -> logger.e("VoskSttEngine", errorMsg) }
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
}