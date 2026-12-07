package com.sildeag.sound2text.sttdesktop.stt.vosk

import com.sildeag.sound2text.core.stt.engine.BaseSttEngine
import com.sildeag.sound2text.core.stt.engine.UnifiedBackend
import com.sildeag.sound2text.core.stt.model.UnifiedBackendResult

class VoskBackend(
    private val engine: BaseSttEngine
) : UnifiedBackend {

    // Holds the latest state received from the engine's internal/callback flow
    private var latestResult: UnifiedBackendResult = UnifiedBackendResult("", isFinal = false)

    override suspend fun start() {
        engine.start()
    }

    override suspend fun process(chunk: ByteArray): UnifiedBackendResult {
        // engine.processAudio returns Unit as defined in your architecture
        engine.processAudio(chunk)

        // Return the current state accumulated from the engine
        return latestResult
    }

    override suspend fun finish(): String {
        engine.finish()
        val text = latestResult.text
        latestResult = UnifiedBackendResult("", isFinal = false) // Reset state
        return text
    }
    /*
    override suspend fun finish() {
        engine.finish()
        val text = latestResult.text
        latestResult = UnifiedBackendResult("", isFinal = false) // Reset state
        return
    }
    */
    override suspend fun stop() {
        engine.stop()
    }
}