package com.sildeag.sound2text.sttdesktop.stt.vosk

import com.sildeag.sound2text.core.stt.engine.CallbackSttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileInputStream

class VoskSttEngine(
    private val modelPath: String,
    private val sampleRate: Int = 16000,
    private val onPartial: ((String) -> Unit)? = null,
    private val onFinal: ((String) -> Unit)? = null,
    private val onError: ((String) -> Unit)? = null
) : CallbackSttEngine {

    override var onResult: ((SttResult) -> Unit)? = null

    private var model: Model? = null
    private var recognizer: Recognizer? = null
    private val finalSegments = mutableListOf<String>()

    private fun emitError(message: String) {
        onError?.invoke(message)
        onResult?.invoke(SttResult.Error(message))
    }

    private fun emitPartial(text: String) {
        onPartial?.invoke(text)
        onResult?.invoke(SttResult.Partial(text))
    }

    private fun emitFinal(text: String) {
        onFinal?.invoke(text)
        onResult?.invoke(SttResult.Final(text))
    }

    override suspend fun start() {
        stop()
        finalSegments.clear()
        try {
            val loadedModel = Model(modelPath)
            val loadedRecognizer = Recognizer(loadedModel, sampleRate.toFloat())
            model = loadedModel
            recognizer = loadedRecognizer
        } catch (e: Exception) {
            stop()
            emitError("Vosk start error: ${e.message}")
        }
    }

    override suspend fun processAudio(chunk: ByteArray) {
        val rec = recognizer ?: return
        if (chunk.isEmpty()) return

        try {
            val isFinal = rec.acceptWaveForm(chunk, chunk.size)
            if (isFinal) {
                val text = parseVoskJson(rec.result).trim()
                if (text.isNotEmpty()) {
                    finalSegments += text
                    emitFinal(text)
                }
            } else {
                val partialText = parseVoskJson(rec.partialResult).trim()
                if (partialText.isNotEmpty()) {
                    emitPartial(partialText)
                }
            }
        } catch (e: Exception) {
            emitError("Vosk audio error: ${e.message}")
        }
    }

    override suspend fun finish(): String {
        val rec = recognizer
        if (rec == null) {
            emitError("Recognizer not initialized")
            return ""
        }

        return try {
            val text = parseVoskJson(rec.finalResult).trim()
            if (text.isNotEmpty()) {
                finalSegments += text
                emitFinal(text)
            }
            finalSegments.joinToString(" ").trim()
        } catch (e: Exception) {
            emitError("Vosk finish error: ${e.message}")
            ""
        }
    }

    override suspend fun stop() {
        try {
            recognizer?.close()
        } catch (_: Exception) {
        } finally {
            recognizer = null
        }

        try {
            model?.close()
        } catch (_: Exception) {
        } finally {
            model = null
        }
    }

    private fun parseVoskJson(jsonString: String): String {
        if (jsonString.isBlank()) return ""
        return try {
            val json = JSONObject(jsonString)
            when {
                json.has("text") -> json.getString("text")
                json.has("partial") -> json.getString("partial")
                else -> ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    suspend fun transcribeFile(
        audioFile: File,
        chunkSizeBytes: Int = 4096
    ): SttResult {
        if (!audioFile.exists() || !audioFile.isFile) {
            return SttResult.Error("Audio file not found: ${audioFile.absolutePath}")
        }

        start()
        if (recognizer == null) {
            return SttResult.Error("Failed to initialize Vosk recognizer for ${audioFile.name}")
        }

        return try {
            FileInputStream(audioFile).use { inputStream ->
                val buffer = ByteArray(chunkSizeBytes)
                while (true) {
                    val bytesRead = inputStream.read(buffer, 0, buffer.size)
                    if (bytesRead < 0) break
                    if (bytesRead > 0) {
                        val chunk = if (bytesRead == buffer.size) {
                            buffer.copyOf()
                        } else {
                            buffer.copyOf(bytesRead)
                        }
                        processAudio(chunk)
                    }
                }
            }
            val transcript = finish()
            SttResult.Final(transcript)
        } catch (e: Exception) {
            SttResult.Error("Failed reading file: ${e.message}")
        } finally {
            stop()
        }
    }
}