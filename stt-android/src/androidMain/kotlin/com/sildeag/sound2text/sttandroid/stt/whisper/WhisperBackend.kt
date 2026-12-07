package com.sildeag.sound2text.sttandroid.stt.whisper

import com.sildeag.sound2text.core.stt.engine.*
import com.sildeag.sound2text.core.stt.model.UnifiedBackendResult

class WhisperBackend(
    engineFactory: (
        onFinal: (String) -> Unit,
        onError: (String) -> Unit
    ) -> WhisperSttEngine
) : UnifiedBackend {

    private var latestResult: UnifiedBackendResult? = null

    private val engine = engineFactory(
        { text -> latestResult = UnifiedBackendResult(text = text, isFinal = true) },
        { message -> latestResult = UnifiedBackendResult(text = "", isFinal = true, error = message) }
    )

    override suspend fun process(chunk: ByteArray): UnifiedBackendResult {
        latestResult = null
        engine.processAudio(chunk)
        return latestResult ?: UnifiedBackendResult(text = "", isFinal = false)
    }

    override suspend fun start() {
        engine.start()
    }
    /*
        override suspend fun process(chunk: ByteArray): UnifiedBackendResult {
            return when (val result:SttResult = engine.processAudio(chunk)) {
                is SttResult.Final -> UnifiedBackendResult(result.text, true)

                is SttResult.Partial -> UnifiedBackendResult(result.text, false)

                is SttResult.Error -> UnifiedBackendResult(result.message, true)
            }
        }
    */
    override suspend fun finish(): String =
        engine.finish()


    override suspend fun stop() {
        engine.stop()
    }
}
/*
import com.sildeag.wac2wav.core.stt.engine.*
import com.sildeag.wac2wav.core.stt.model.SttResult
import com.sildeag.wac2wav.core.stt.model.UnifiedBackendResult
import com.sildeag.wac2wav.sttandroid.stt.whisper.WhisperSttEngine
import com.sildeag.wac2wav.sttandroid.stt.unified.UnifiedBackendRouter

class WhisperBackend(
    private val engine: WhisperSttEngine
) : UnifiedBackend {

    override suspend fun start() {
        engine.start()
    }

    override suspend fun process(chunk: ByteArray): UnifiedBackendResult {
        val result:SttResult = engine.processAudio(chunk)
        return when (result) {
            is SttResult.Final -> UnifiedBackendResult(result.text, true)

            is SttResult.Partial -> UnifiedBackendResult(result.text, false)

            is SttResult.Error -> UnifiedBackendResult(result.message, true)
        }
    }

    override suspend fun finish(): String =
        engine.finish()

    override suspend fun stop() {
        engine.stop()
    }
}

 */