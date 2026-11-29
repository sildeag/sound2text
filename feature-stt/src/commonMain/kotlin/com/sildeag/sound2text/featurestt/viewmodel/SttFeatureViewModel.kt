package com.sildeag.sound2text.featurestt.viewmodel

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.resource.ResourceLoader
import com.sildeag.sound2text.core.stt.audio.AudioFileStreamer
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.AudioRecorder
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.featurestt.state.SttFeatureState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SttFeatureViewModel(
    private val sttEngine: SttEngine,
    private val streamingController: SttStreamingController,
    private val audioRecorder: AudioRecorder,
    private val fileStreamer: AudioFileStreamer,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val resources: ResourceLoader
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.main)
    private val _state = MutableStateFlow(SttFeatureState())
    val state: StateFlow<SttFeatureState> = _state.asStateFlow()

    private var recordingJob: Job? = null
    private var batchTranscriptionJob: Job? = null

    fun startRecording() {
        if (_state.value.isProcessing || recordingJob?.isActive == true) return
        batchTranscriptionJob?.cancel()
        _state.update {
            it.copy(
                finalTranscript = "",
                partialTranscript = "",
                isRecording = true,
                isProcessing = true,
                error = null
            )
        }
        recordingJob = scope.launch {
            val collectorJob = launch {
                streamingController.results.collect { result ->
                    applyStreamingResult(result)
                }
            }
            try {
                withContext(dispatchers.io) {
                    audioRecorder.start()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Failed to start audio recording", e)
                collectorJob.cancel()
                _state.update {
                    it.copy(
                        isRecording = false,
                        isProcessing = false,
                        error = e.message ?: "Failed to start recording"
                    )
                }
            }
        }
    }

    fun stopRecording() {
        val currentRecordingJob = recordingJob
        if (currentRecordingJob == null && !_state.value.isRecording) return
        scope.launch {
            try {
                withContext(dispatchers.io) {
                    audioRecorder.stop()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Error stopping audio recording", e)
                _state.update {
                    it.copy(error = e.message ?: "Failed to stop recording")
                }
            } finally {
                currentRecordingJob?.cancel()
                recordingJob = null
                _state.update {
                    it.copy(
                        isRecording = false,
                        isProcessing = false
                    )
                }
            }
        }
    }

    fun transcribeFiles(paths: List<String>) {
        if (paths.isEmpty()) return
        recordingJob?.cancel()
        batchTranscriptionJob?.cancel()
        val initialItems = paths.map { path ->
            AudioFileTranscriptItem(
                path = path,
                status = FileTranscriptionStatus.Pending
            )
        }
        _state.update {
            it.copy(
                finalTranscript = "",
                partialTranscript = "",
                fileItems = initialItems,
                currentFileIndex = 0,
                isRecording = false,
                isProcessing = true,
                error = null
            )
        }
        batchTranscriptionJob = scope.launch {
            try {
                for (index in paths.indices) {
                    val path = paths[index]
                    updateFileItem(index) {
                        it.copy(
                            status = FileTranscriptionStatus.Processing,
                            finalTranscript = "",
                            partialTranscript = "",
                            error = null
                        )
                    }
                    _state.update { it.copy(currentFileIndex = index) }
                    val collectorJob = launch {
                        fileStreamer.results.collect { result ->
                            applyFileResult(index, result)
                        }
                    }
                    try {
                        fileStreamer.streamFile(path)
                        updateFileItem(index) { item ->
                            val mergedFinal = if (item.partialTranscript.isNotBlank()) {
                                listOf(item.finalTranscript.trim(), item.partialTranscript.trim())
                                    .filter { it.isNotEmpty() }
                                    .joinToString(" ")
                            } else {
                                item.finalTranscript
                            }
                            item.copy(
                                status = FileTranscriptionStatus.Completed,
                                finalTranscript = mergedFinal,
                                partialTranscript = "",
                                error = null
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        logger.e(TAG, "Failed streaming file: $path", e)
                        updateFileItem(index) {
                            it.copy(
                                status = FileTranscriptionStatus.Failed,
                                partialTranscript = "",
                                error = e.message ?: "Transcription failed"
                            )
                        }
                    } finally {
                        collectorJob.cancel()
                    }
                }
            } catch (e: CancellationException) {
                logger.d(TAG, "Batch transcription cancelled")
                throw e
            } finally {
                _state.update {
                    it.copy(
                        isProcessing = false,
                        partialTranscript = ""
                    )
                }
            }
        }
    }

    fun cancelTranscription() {
        batchTranscriptionJob?.cancel()
        batchTranscriptionJob = null
        _state.update {
            it.copy(
                isProcessing = false,
                partialTranscript = ""
            )
        }
    }

    fun transcribeBytes(resourcePath: String) {
        scope.launch {
            _state.update {
                it.copy(
                    isProcessing = true,
                    error = null
                )
            }
            try {
                val finalText = withContext(dispatchers.io) {
                    val stream = resources.loadAsStream(resourcePath)
                        ?: error("Resource stream not found: $resourcePath")
                    stream.use { input ->
                        sttEngine.start()
                        try {
                            val buffer = ByteArray(4096)
                            while (true) {
                                val read = input.read(buffer)
                                if (read < 0) break
                                if (read > 0) {
                                    val chunk = if (read == buffer.size) {
                                        buffer.copyOf()
                                    } else {
                                        buffer.copyOf(read)
                                    }
                                    sttEngine.processAudio(chunk)
                                }
                            }
                            sttEngine.finish()
                        } finally {
                            sttEngine.stop()
                        }
                    }
                }
                if (finalText.isNotBlank()) {
                    applyStreamingResult(SttResult.Final(finalText))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                logger.e(TAG, "Failed processing audio bytes from $resourcePath", e)
                _state.update {
                    it.copy(error = e.message ?: "Audio processing failed")
                }
            } finally {
                _state.update { it.copy(isProcessing = false) }
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private fun applyStreamingResult(result: SttResult) {
        when (result) {
            is SttResult.Partial -> {
                _state.update { it.copy(partialTranscript = result.text) }
            }
            is SttResult.Final -> {
                _state.update { current ->
                    val combined =
                        listOf(current.finalTranscript.trim(), result.text.trim())
                            .filter { it.isNotEmpty() }
                            .joinToString(" ")
                    current.copy(
                        finalTranscript = combined,
                        partialTranscript = ""
                    )
                }
            }
            is SttResult.Error -> {
                logger.e(TAG, "Streaming error: ${result.message}")
                _state.update {
                    it.copy(
                        error = result.message,
                        partialTranscript = ""
                    )
                }
            }
        }
    }

    private fun applyFileResult(index: Int, result: SttResult) {
        when (result) {
            is SttResult.Partial -> {
                updateFileItem(index) { it.copy(partialTranscript = result.text) }
            }
            is SttResult.Final -> {
                updateFileItem(index) { item ->
                    val combined =
                        listOf(item.finalTranscript.trim(), result.text.trim())
                            .filter { it.isNotEmpty() }
                            .joinToString(" ")
                    item.copy(
                        finalTranscript = combined,
                        partialTranscript = ""
                    )
                }
            }
            is SttResult.Error -> {
                logger.e(TAG, "File stream error at index $index: ${result.message}")
                updateFileItem(index) {
                    it.copy(
                        status = FileTranscriptionStatus.Failed,
                        partialTranscript = "",
                        error = result.message
                    )
                }
            }
        }
    }

    enum class FileTranscriptionStatus {
        Pending,
        Processing,
        Completed,
        Failed
    }

    data class AudioFileTranscriptItem(
        val path: String,
        val status: FileTranscriptionStatus = FileTranscriptionStatus.Pending,
        val finalTranscript: String = "",
        val partialTranscript: String = "",
        val error: String? = null
    ) {
        val transcript: String
            get() = listOf(finalTranscript.trim(), partialTranscript.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
    }

    private fun updateFileItem(
        index: Int,
        transform: (AudioFileTranscriptItem) -> AudioFileTranscriptItem
    ) {
        _state.update { current ->
            if (index !in current.fileItems.indices) {
                current
            } else {
                current.copy(
                    fileItems = current.fileItems.mapIndexed {i, item ->
                        if (i == index) transform(item) else item
                    }
                )
            }
        }
    }

    companion object {
        private const val TAG = "SttFeatureViewModel"
    }
}


/*
import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.resource.ResourceLoader
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.featurestt.state.SttFeatureActions
import com.sildeag.sound2text.featurestt.state.SttFeatureState
import com.sildeag.sound2text.sttdesktop.audio.DesktopAudioRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

enum class FileTranscriptionStatus {
    Pending,
    Processing,
    Completed,
    Failed
}

class SttFeatureViewModel(
    private val sttEngine: SttEngine,
    private val streamingController: SttStreamingController,
    private val audioRecorder: DesktopAudioRecorder,
    private val filePcmStreamer: FilePcmStreamer,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val resources: ResourceLoader
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private val _state = MutableStateFlow(SttFeatureState())
    val state: StateFlow<SttFeatureState> = _state.asStateFlow()
    private var streamCollectJob: Job? = null
    private var sessionJob: Job? = null
    private var batchJob: Job? = null
    fun dispatch(action: SttFeatureActions) {
        when (action) {
            is SttFeatureActions.StartRecording -> startRecording()
            is SttFeatureActions.StopRecording -> stopRecording()
            is SttFeatureActions.TranscribeAudio -> transcribe(action.bytes)
            is SttFeatureActions.TranscribeFiles -> transcribeFiles(action.paths)
            is SttFeatureActions.CancelBatch -> cancelBatch()
            is SttFeatureActions.ClearError -> _state.update { it.copy(error = null) }
        }
    }

    enum class FileTranscriptionStatus {
        Pending,
        Processing,
        Completed,
        Failed
    }
    data class AudioFileTranscriptItem(
        val path: String,
        val status: FileTranscriptionStatus = FileTranscriptionStatus.Pending,
        val finalTranscript: String = "",
        val partialTranscript: String = "",
        val error: String? = null
    ) {
        val transcript: String
            get() = listOf(finalTranscript.trim(), partialTranscript.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
    }
    private fun transcribeFiles(paths: List<String>) {
        if (_state.value.isRecording) return
        batchJob?.cancel()
        val initialItems = paths.distinct().map { path ->
            AudioFileTranscriptItem(
                path = path,
                status = FileTranscriptionStatus.Pending
            )
        }
        if (initialItems.isEmpty()) {
            _state.update {
                it.copy(
                    fileItems = emptyList(),
                    currentFileIndex = -1,
                    isProcessing = false,
                    error = "No audio files selected."
                )
            }
            return
        }
        _state.update {
            it.copy(
                finalTranscript = "",
                partialTranscript = "",
                fileItems = initialItems,
                currentFileIndex = 0,
                isProcessing = true,
                error = null
            )
        }
        batchJob = scope.launch {
            for (index in initialItems.indices) {
                val item = _state.value.fileItems.getOrNull(index) ?: continue
                _state.update { state ->
                    state.copy(
                        currentFileIndex = index,
                        fileItems = state.fileItems.mapIndexed { i, current ->
                            if (i == index)
                                current.copy(
                                    status = FileTranscriptionStatus.Processing,
                                    finalTranscript = "",
                                    partialTranscript = "",
                                    error = null
                                ) else {
                                current
                            }
                        }
                    )
                }
                if (!isSupportedAudioFile(item.path)) {
                    val msg = "Unsupported format (expected .wav or .mp3): ${item.path}"
                    logger.e("SttFeature", msg)
                    updateFileItem(index) {
                        it.copy(
                            status = FileTranscriptionStatus.Failed,
                            partialTranscript = "",
                            error = msg
                        )
                    }
                    continue
                }
                var streamError: String? = null
                val fileCollectJob = launch {
                    filePcmStreamer.results.collect { result ->
                        when (result) {
                            is SttResult.Partial -> {
                                updateFileItem(index) { current ->
                                    current.copy(partialTranscript = result.text)
                                }
                            }
                            is SttResult.Final -> {
                                updateFileItem(index) { current ->
                                    val mergedFinal = listOf(
                                        current.finalTranscript.trim(),
                                        result.text.trim()
                                    )
                                        .filter { it.isNotEmpty() }
                                        .joinToString(" ")
                                    current.copy(
                                        finalTranscript = mergedFinal,
                                        partialTranscript = ""
                                    )
                                }
                            }
                            is SttResult.Error -> {
                                streamError = result.message
                                logger.e("SttFeature", "Stream error for ${item.path}: ${result.message}")
                                updateFileItem(index) { current ->
                                    current.copy(
                                        partialTranscript = "",
                                        error = result.message
                                    )
                                }
                            }
                        }
                    }
                }
                try {
                    withContext(dispatchers.io) {
                        filePcmStreamer.streamFile(File(item.path))
                    }
                    fileCollectJob.cancel()
                    val finalError = streamError ?: _state.value.fileItems.getOrNull(index)?.error
                    if (finalError != null) {
                        updateFileItem(index) { current ->
                            current.copy(
                                status = FileTranscriptionStatus.Failed,
                                partialTranscript = "",
                                error = finalError
                            )
                        }
                    } else {
                        updateFileItem(index) { current ->
                            current.copy(
                                status = FileTranscriptionStatus.Completed,
                                partialTranscript = "",
                                error = null
                            )
                        }
                    }
                } catch (ce: CancellationException) {
                    fileCollectJob.cancel()
                    throw ce
                } catch (t: Throwable) {
                    fileCollectJob.cancel()
                    logger.e("SttFeature", "Error streaming ${item.path}", t)
                    updateFileItem(index) { current ->
                        current.copy(
                            status = FileTranscriptionStatus.Failed,
                            partialTranscript = "",
                            error = t.message ?: "Failed to stream and transcribe file"
                        )
                    }
                }
            }
            _state.update { state ->
                val failedCount = state.fileItems.count { it.status == FileTranscriptionStatus.Failed }
                state.copy(
                    currentFileIndex = -1,
                    isProcessing = false,
                    error = if (failedCount > 0) "$failedCount of ${state.fileItems.size} files failed." else null
                )
            }
            logger.d("SttFeature", "Batch file streaming finished (${initialItems.size} files)")
        }
    }
    private fun cancelBatch() {
        batchJob?.cancel()
        batchJob = null
        _state.update { state ->
            state.copy(
                currentFileIndex = -1,
                isProcessing = false,
                fileItems = state.fileItems.map { item ->
                    if (item.status == FileTranscriptionStatus.Processing ||
                        item.status == FileTranscriptionStatus.Pending
                    ) {
                        item.copy(
                            status = FileTranscriptionStatus.Failed,
                            partialTranscript = "",
                            error = item.error ?: "Cancelled"
                        )
                    } else {
                        item.copy(partialTranscript = "")
                    }
                }
            )
        }
    }
    private fun updateFileItem(
        index: Int,
        transform: (AudioFileTranscriptItem) -> AudioFileTranscriptItem
    ) {
        _state.update { state ->
            state.copy(
                fileItems = state.fileItems.mapIndexed { i, item ->
                    if (i == index) transform(item) else item
                }
            )
        }
    }
    private fun isSupportedAudioFile(path: String): Boolean {
        return path.endsWith(".wav", ignoreCase = true) ||
                path.endsWith(".mp3", ignoreCase = true)
    }
    private fun startRecording() {
        val current = _state.value
        if (current.isRecording || current.isProcessing) return
        sessionJob?.cancel()
        sessionJob = scope.launch {
            _state.update {
                it.copy(
                    finalTranscript = "",
                    partialTranscript = "",
                    fileItems = emptyList(),
                    currentFileIndex = -1,
                    isRecording = true,
                    isProcessing = false,
                    error = null
                )
            }
            streamCollectJob?.cancel()
            streamCollectJob = launch {
                streamingController.results.collect { result ->
                    handleStreamResult(result)
                }
            }
            try {
                withContext(dispatchers.io) {
                    audioRecorder.start()
                }
                logger.d("SttFeature", "Live recording started")
            } catch (t: Throwable) {
                logger.e("SttFeature", "Failed to start recording", t)
                streamCollectJob?.cancel()
                streamCollectJob = null
                _state.update {
                    it.copy(
                        isRecording = false,
                        isProcessing = false,
                        error = t.message ?: "Unable to start audio recording"
                    )
                }
            }
        }
    }
    private fun stopRecording() {
        if (!_state.value.isRecording) return
        scope.launch {
            _state.update {
                it.copy(
                    isRecording = false,
                    isProcessing = true
                )
            }
            try {
                withContext(dispatchers.io) {
                    audioRecorder.stop()
                }
                streamCollectJob?.join()
                logger.d("SttFeature", "Live recording stopped")
            } catch (t: Throwable) {
                logger.e("SttFeature", "Error stopping recording", t)
                _state.update {
                    it.copy(
                        error = t.message ?: "Error while stopping recording"
                    )
                }
            } finally {
                streamCollectJob?.cancel()
                streamCollectJob = null
                _state.update {
                    it.copy(
                        partialTranscript = "",
                        isRecording = false,
                        isProcessing = false
                    )
                }
            }
        }
    }
    private fun handleStreamResult(result: SttResult) {
        when (result) {
            is SttResult.Partial -> {
                _state.update {
                    it.copy(
                        partialTranscript = result.text,
                        error = null
                    )
                }
            }
            is SttResult.Final -> {
                _state.update { current ->
                    val updatedFinal = listOf(current.finalTranscript.trim(), result.text.trim())
                        .filter { it.isNotEmpty() }
                        .joinToString(" ")
                    current.copy(
                        finalTranscript = updatedFinal,
                        partialTranscript = "",
                        error = null
                    )
                }
            }
            is SttResult.Error -> {
                logger.e("SttFeature", "Streaming error: ${result.message}")
                _state.update {
                    it.copy(
                        error = result.message,
                        isRecording = false,
                        isProcessing = false
                    )
                }
            }
        }
    }
    private fun transcribe(bytes: ByteArray) {
        scope.launch {
            _state.update {
                it.copy(
                    finalTranscript = "",
                    partialTranscript = "",
                    fileItems = emptyList(),
                    currentFileIndex = -1,
                    isProcessing = true,
                    error = null
                )
            }
            try {
                val result = withContext(dispatchers.io) {
                    sttEngine.processAudio(bytes)
                }
                when (result) {
                    is SttResult.Partial -> {
                        _state.update {
                            it.copy(
                                partialTranscript = result.text,
                                isProcessing = false
                            )
                        }
                    }
                    is SttResult.Final -> {
                        _state.update {
                            it.copy(
                                finalTranscript = result.text,
                                partialTranscript = "",
                                isProcessing = false
                            )
                        }
                    }
                    is SttResult.Error -> {
                        _state.update {
                            it.copy(
                                error = result.message,
                                isProcessing = false
                            )
                        }
                    }
                }
                logger.d("SttFeature", "Transcription complete")
            } catch (t: Throwable) {
                logger.e("SttFeature", "Transcription failed", t)
                _state.update {
                    it.copy(
                        error = t.message ?: "Transcription failed",
                        isProcessing = false
                    )
                }
            }
        }
    }
}

 */