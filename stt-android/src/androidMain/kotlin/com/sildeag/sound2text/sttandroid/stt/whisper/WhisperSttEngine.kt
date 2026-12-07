package com.sildeag.sound2text.sttandroid.stt.whisper

import com.sildeag.sound2text.core.stt.engine.SttEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

class WhisperSttEngine(
    private val modelPath: String,
    private val language: String? = null,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
    /**
     * Optional inference hook so the engine works immediately as a stub/test
     * and plugs directly into your JNI/whisper.cpp wrapper once wired up.
     */
    private val transcribeFn: suspend (audioData: ByteArray, language: String?) -> String = { audio, _ ->
        if (audio.isEmpty()) "" else "whisper transcription placeholder (${audio.size} bytes)"
    }
) : SttEngine {

    private val audioBuffer = ByteArrayOutputStream()
    private var isStarted = false
    private var lastFinalText = ""

    override suspend fun start() {
        try {
            audioBuffer.reset()
            lastFinalText = ""

            // Validate model path before JNI initialization (skip check if using placeholder stub)
            if (modelPath.isNotBlank()) {
                val modelFile = File(modelPath)
                if (!modelFile.exists()) {
                    onError("Whisper model not found at: $modelPath")
                    return
                }
            }

            // TODO: Initialize whisper.cpp context via JNI here
            isStarted = true
        } catch (e: Exception) {
            isStarted = false
            onError("Whisper start error: ${e.message}")
        }
    }

    override suspend fun processAudio(chunk: ByteArray) {
        if (!isStarted) {
            onError("Whisper engine not started before processAudio()")
            return
        }
        if (chunk.isEmpty()) return

        try {
            // Whisper works on buffered utterances rather than tiny streaming frames.
            // Accumulate PCM chunks here; run inference in finish() (or when a VAD threshold is met).
            audioBuffer.write(chunk)
        } catch (e: Exception) {
            onError("Whisper audio buffering error: ${e.message}")
        }
    }

    override suspend fun finish(): String {
        if (!isStarted) {
            return onError("Whisper starting error").toString()
        }

        try {
            val recordedBytes = audioBuffer.toByteArray()
            audioBuffer.reset()

            if (recordedBytes.isEmpty()) {
                return onError("Whisper buffer is empty").toString()
            }

            val transcript = withContext(Dispatchers.Default) {
                transcribeFn(recordedBytes, language).trim()
            }

            lastFinalText = transcript
            if (transcript.isNotEmpty()) {
                onFinal(transcript) // Delivers the final transcript via callback
            }
        } catch (e: Exception) {
            onError("Whisper finish error: ${e.message}")
        } finally {
            isStarted = false
        }
        return TODO("Whisper is finished")
    }


    override suspend fun stop() {
        try {
            isStarted = false
            audioBuffer.reset()
            // TODO: Free whisper.cpp native context via JNI here
        } catch (e: Exception) {
            onError("Whisper stop error: ${e.message}")
        }
    }
}
/*
import com.sildeag.wac2wav.core.stt.engine.SttEngine
import com.sildeag.wac2wav.core.stt.model.SttResult

class WhisperSttEngine(
    private val modelPath: String,
    private val language: String?,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit
) : SttEngine {

    override suspend fun start() {
        // Load whisper.cpp model here (JNI later)
        // For now, just a placeholder
        try {
            // TODO: load model
        } catch (e: Exception) {
            onError("Whisper start error: ${e.message}")
        }
    }

    override suspend fun processAudio(chunk: ByteArray) {
        try {
            // Whisper does not produce partials.
            // When JNI is added, call whisper.cpp here.
            onFinal("whisper transcription placeholder")
        } catch (e: Exception) {
            onError("Whisper audio error: ${e.message}")
        }
    }

    override suspend fun finish(): String {
        TODO("Not yet implemented")
    }

    override suspend fun stop() {
        // Cleanup when JNI is added
    }
}
*/