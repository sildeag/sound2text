package com.sildeag.sound2text.testharness.stt

import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
data class StreamingFileState(
    val fileName: String,
    val status: String = "Idle",
    val committedText: String = "",
    val partialText: String = "",
    val error: String? = null
) {
    /** Combined live view for UI display: finalized text + live
    trailing partial hypothesis. */
    val liveTranscript: String
        get() = listOf(committedText.trim(), partialText.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
}
class StreamingFileViewModel(
    private val streamingController: SttStreamingController,
    private val filePcmStreamer: FilePcmStreamer,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(StreamingFileState(fileName
    = ""))
    val state: StateFlow<StreamingFileState> = _state.asStateFlow()
    private var activeJob: Job? = null
    fun streamAudioFile(file: File, chunkSizeBytes: Int = 4096) {
        activeJob?.cancel()
        _state.value = StreamingFileState(
            fileName = file.name,
            status = "Streaming..."
        )
        activeJob = scope.launch {
            // Collect partial & final results concurrently while
            feeding chunks
            val collectorJob = launch {
                streamingController.results.collect { result ->
                    when (result) {
                        is SttResult.Partial -> _state.update
                        { current ->
                            current.copy(partialText = result.text)
                        }
                                is SttResult.Final -> _state.update { current
                            ->
                            val updatedCommitted = if (current.committedText.isBlank()) {
                                result.text.trim()
                            } else {
                                "${current.committedText.trim()} ${result.text.trim()}"
                            }
                            current.copy(
                                committedText = updatedCommitted,
                                partialText = ""
                            )
                        }
                        is SttResult.Error -> _state.update { current
                            ->
                            current.copy(
                                status = "Error",
                                partialText = "",
                                error = result.message
                            )
                        }
                    }
                }
            }
            try {
                filePcmStreamer.streamFile(
                    file = file,
                    controller = streamingController,
                    chunkSizeBytes = chunkSizeBytes
                )
                collectorJob.join()
                _state.update { current ->
                    if (current.status != "Error") {
                        current.copy(status = "Completed",
                            partialText = "")
                    } else {
                        current
                    }
                }
            } catch (t: Throwable) {
                _state.update { current ->
                    current.copy(
                        status = "Error",
                        partialText = "",
                        error = t.message ?: "Streaming failed"
                    )
                }
            } finally {
                collectorJob.cancel()
            }
        }
    }
    fun cancelStreaming() {
        activeJob?.cancel()
        _state.update { it.copy(status = "Cancelled", partialText =
            "") }
    }
}