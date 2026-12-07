package com.sildeag.sound2text.sttandroid.stt.vosk

import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import org.vosk.Model
import org.vosk.Recognizer
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream

class VoskSttEngine(
    private val modelPath: String,
    private val sampleRate: Int = 16000,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit
) : SttEngine {

    private var model: Model? = null
    private var recognizer: Recognizer? = null

    override suspend fun start() {
        try {
            model = Model(modelPath)
            recognizer = Recognizer(model, sampleRate.toFloat())
        } catch (e: Exception) {
            onError("Vosk start error: ${e.message}")
        }
    }

    override suspend fun processAudio(chunk: ByteArray) {
        val rec = recognizer ?: return

        try {
            val isFinal = rec.acceptWaveForm(chunk, chunk.size)
            if (isFinal) {
                val text = parseVoskJson(rec.result)
                if (text.isNotEmpty()) {
                    onFinal(text)
                }
            } else {
                val partialText = parseVoskJson(rec.partialResult)
                onPartial(partialText)
            }
        } catch (e: Exception) {
            onError("Vosk audio error: ${e.message}")
        }
    }

    override suspend fun finish(): String {
        val rec = recognizer ?: return onError("Recognizer not initialized").toString()

        return try {
            // rec.finalResult flushes remaining audio in the buffer
            val rawJson = rec.finalResult
            val text = parseVoskJson(rawJson)

            if (text.isNotEmpty()) {
                onFinal(text)
            } else {
                val errorMsg = "Vosk finish error: text is empty"
                onError(errorMsg)
            }
            //SttResult.Final(text)
        } catch (e: Exception) {
            val errorMsg = "Vosk finish error: ${e.message}"
            onError(errorMsg)
            //SttResult.Error(errorMsg)
        }.toString()
    }

    override suspend fun stop() {
        recognizer?.close()
        model?.close()
        recognizer = null
        model = null
    }

    /**
     * Extracts plain text from Vosk's raw JSON responses.
     * Raw outputs: {"text": "hello world"} or {"partial": "hello"}
     */
    private fun parseVoskJson(jsonString: String): String {
        if (jsonString.isBlank()) return ""
        return try {
            val json = JSONObject(jsonString)
            when {
                json.has("text") -> json.getString("text")
                json.has("partial") -> json.getString("partial")
                else -> ""
            }
        } catch (e: Exception) {
            ""
        }
    }

    /**
     * Transcribes an entire audio file sequentially chunk-by-chunk.
     */
    suspend fun transcribeFile(
        audioFile: File,
        chunkSizeBytes: Int = 4096
    ): SttResult {
        if (!audioFile.exists()) {
            return SttResult.Error("Audio file not found: ${audioFile.absolutePath}")
        }

        start()

        try {
            FileInputStream(audioFile).use { inputStream ->
                val buffer = ByteArray(chunkSizeBytes)
                var bytesRead: Int

                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    val chunk = if (bytesRead == chunkSizeBytes) {
                        buffer
                    } else {
                        buffer.copyOf(bytesRead)
                    }
                    processAudio(chunk)
                }
            }
        } catch (e: Exception) {
            stop()
            return SttResult.Error("Failed reading file: ${e.message}")
        }

        val result = finish()
        stop()
        return SttResult.Final("Finished")
    }
}
