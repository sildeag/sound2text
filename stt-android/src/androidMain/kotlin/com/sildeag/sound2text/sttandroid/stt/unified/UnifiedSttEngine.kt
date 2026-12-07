package com.sildeag.sound2text.sttandroid.stt.unified
import com.sildeag.sound2text.core.stt.engine.BaseSttEngine
import com.sildeag.sound2text.core.stt.engine.UnifiedBackend
class UnifiedSttEngine(
    private val backend: UnifiedBackend,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit
) : BaseSttEngine() {
    private val sessionTextAccumulator = StringBuilder()
    override suspend fun start() {
        try {
            sessionTextAccumulator.clear()
            backend.start()
        } catch (e: Exception) {
            onError("Unified start error: ${e.message}")
        }
    }

    override suspend fun processAudio(chunk: ByteArray) {
        try {
            val result = backend.process(chunk)
            if (result.isFinal) {
                if (result.text.isNotEmpty()) {
                    sessionTextAccumulator.append(result.text).append(" ")
                    onFinal(result.text)
                }
            } else {
                onPartial(result.text)
            }
        } catch (e: Exception) {
            onError("Unified audio error: ${e.message}")
        }
    }

    override suspend fun finish(): String {
        try {
            val textResult = backend.finish()
            if (textResult.isNotEmpty()) {
                sessionTextAccumulator.append(textResult)
                onFinal(textResult)
            }
        } catch (e: Exception) {
            onError("Unified finish error: ${e.message}")
        }
        return sessionTextAccumulator.toString().trim()
    }
    override suspend fun stop() {
        try {
            backend.stop()
        } catch (e: Exception) {
            onError("Unified stop error: ${e.message}")
        }
    }
    fun getCompleteSessionTranscript(): String {
        return sessionTextAccumulator.toString().trim()
    }
}