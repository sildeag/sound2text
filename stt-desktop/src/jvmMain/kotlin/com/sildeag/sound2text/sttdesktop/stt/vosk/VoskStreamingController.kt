package com.sildeag.sound2text.sttdesktop.stt.vosk

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import org.vosk.Recognizer

class VoskStreamingController(
    private val model: Model,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val sampleRate: Float = 16000f
) : SttStreamingController {
    private val _results =
        MutableSharedFlow<SttResult>(extraBufferCapacity = 32)
    override val results: Flow<SttResult> =
        _results.asSharedFlow()
    private val mutex = Mutex()
    private var recognizer: Recognizer? = null
    override suspend fun start() = mutex.withLock() {
        withContext(dispatchers.io) {
            recognizer?.close()
            recognizer = Recognizer(model, sampleRate)
        }
    }
    override suspend fun feed(chunk: ByteArray) = mutex.withLock()
    {
        val activeRecognizer = recognizer ?: return@withLock
        withContext(dispatchers.io) {
            try {
                val isFinal =
                    activeRecognizer.acceptWaveForm(chunk, chunk.size)
                if (isFinal) {
                    val text = extractText(activeRecognizer.result)
                    if (text.isNotBlank())
                        _results.emit(SttResult.Final(text))
                } else {
                    val partial = extractPartialText(activeRecognizer.partialResult)
                    if (partial.isNotBlank())
                        _results.emit(SttResult.Partial(partial))
                }
            } catch (t: Throwable) {
                logger.e("VoskStreaming",
                    "Error feeding audio chunk", t)
                    _results.emit(SttResult.Error(t.message ?: "Vosk streaming error"))
            }
        }
    }
    override suspend fun stop() = mutex.withLock() {
        val activeRecognizer = recognizer ?: return@withLock
        recognizer = null
        withContext(dispatchers.io) {
            try {
                val finalText =
                    extractText(activeRecognizer.finalResult)
                if (finalText.isNotBlank()) {
                    _results.emit(SttResult.Final(finalText))
                }
            } finally {
                activeRecognizer.close()
            }
        }
    }
    private fun extractText(json: String): String {
        // Parse "text" field from Vosk JSON response: {"text" : "..."}
    return Regex("\"text\"\\s*:\\s*\"(.*?)\"").find(json)?.groupValues?.get(1).orEmpty()
    }
    private fun extractPartialText(json: String): String {
    // Parse "partial" field from Vosk JSON response: {"partial" : "..."}
    return Regex("\"partial\"\\s*:\\s*\"(.*?)\"").find(json)?.groupValues?.get(1).orEmpty()
    }
}