package com.sildeag.sound2text.testharness.stt

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.sttvosk.VoskModelProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.vosk.Recognizer
import java.io.File
class VoskSttEngine(
    private val modelProvider: VoskModelProvider,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : SttEngine {
    override suspend fun transcribePcm(pcmData: ByteArray,
                                       sampleRate: Float): SttResult =
        withContext(dispatchers.io) {
            try {
                val model = modelProvider.getOrLoadModel()
                Recognizer(model, sampleRate).use { recognizer ->
                    recognizer.acceptWaveForm(pcmData, pcmData.size)
                    val text = extractText(recognizer.finalResult)
                    SttResult.Final(text)
                }
            } catch (t: Throwable) {
                logger.e("VoskSttEngine", "Failed to transcribe PCM buffer", t)
                        SttResult.Error(t.message ?: "Vosk transcription failed")
            }
        }
    private fun extractText(json: String): String =
        Regex("\"text\"\\s*:\\s*\"(.*?)\"").find(json)?.groupValues?.get(1).orEmpty()
}
data class FileTranscriptionItem(
    val fileName: String,
    val status: String = "Queued",
    val transcript: String = "",
    val error: String? = null
)
data class SttUiState(
    val isRunning: Boolean = false,
    val items: List<FileTranscriptionItem> = emptyList()
)
class SttFeatureViewModel(
    private val sttEngine: SttEngine,
    private val pcmReader: AudioFilePcmReader,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(SttUiState())
    val uiState: StateFlow<SttUiState> = _uiState.asStateFlow()
    private var runJob: Job? = null
    fun transcribeFiles(files: List<File>, sampleRate: Float =
        16_000f) {
        runJob?.cancel()
        _uiState.value = SttUiState(
            isRunning = true,
            items = files.map { FileTranscriptionItem(fileName =
                it.name, status = "Queued") }
        )
        runJob = scope.launch {
            files.forEachIndexed { index, file ->
                updateItem(index) { it.copy(status = "Decoding & transcribing...") }
                    try {
                        val pcm = pcmReader.readAs16kMonoPcm(file)
                        when (val result = sttEngine.transcribePcm(pcm,
                            sampleRate)) {
                            is SttResult.Final -> updateItem(index) {
                                it.copy(status = "Done", transcript =
                                    result.text)
                            }
                            is SttResult.Partial -> updateItem(index) {
                                it.copy(status = "Done", transcript =
                                    result.text)
                            }
                            is SttResult.Error -> updateItem(index) {
                                it.copy(status = "Error", error =
                                    result.message)
                            }
                        }
                    } catch (t: Throwable) {
                        updateItem(index) {
                            it.copy(status = "Error", error =
                                t.message ?: "Unexpected failure")
                        }
                    }
                }
                _uiState.update { it.copy(isRunning = false) }
            }
        }
        private fun updateItem(index: Int, transform:
            (FileTranscriptionItem) -> FileTranscriptionItem) {
            _uiState.update { state ->
                val updated = state.items.mapIndexed { i, item ->
                    if (i == index) transform(item) else item
                }
                state.copy(items = updated)
            }
        }
    }