package com.sildeag.sound2text.featurestt.viewmodel

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.resource.SttResourceLoader
import com.sildeag.sound2text.core.stt.batch.SttBatchFileStreamer
import com.sildeag.sound2text.core.stt.model.SttResult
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
enum class BatchFileStatus {
    PENDING,
    PROCESSING,
    COMPLETED,
    QUEUED,
    CANCELLED,
    TRANSCRIBING,
    FAILED
}
data class SttBatchFileItem(
    val filePath: String,
    val file: String = filePath.substringAfterLast('/').substringAfterLast('\\'),
    val status: BatchFileStatus = BatchFileStatus.QUEUED,
    val finalTranscript: String = "",
    val partialTranscript: String = "",
    val error: String? = null
) {
    val fileName: String
        get() = filePath.substringAfterLast('/').substringAfterLast('\\')

    val transcript: String
        get() = listOf(finalTranscript.trim(), partialTranscript.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")

}
data class SttBatchState(
    val isRunning: Boolean = false,
    val error: String? = null,
    val fileItems: List<SttBatchFileItem> = emptyList(),
    val currentFileIndex: Int = -1
) {
    val totalFiles: Int get() = fileItems.size
    val completedFiles: Int
        get() = fileItems.count {
            it.status == BatchFileStatus.COMPLETED || it.status ==
                    BatchFileStatus.FAILED
        }
    val progressFraction: Float
        get() = if (fileItems.isEmpty()) 0f else
            completedFiles.toFloat() / fileItems.size.toFloat()
}
sealed interface SttBatchActions {
    data class TranscribeFiles(val paths: List<String>) :
        SttBatchActions
    data object CancelBatch : SttBatchActions
    data object ClearError : SttBatchActions
}

@Composable
private fun StatusBadge(status: BatchFileStatus) {
    val (label, containerColor, contentColor) = when (status) {
        BatchFileStatus.PENDING,
        BatchFileStatus.QUEUED -> Triple(
            "Queued",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
        BatchFileStatus.PROCESSING,
        BatchFileStatus.TRANSCRIBING -> Triple(
            "Transcribing",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        BatchFileStatus.COMPLETED -> Triple(
            "Completed",
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer
        )
        BatchFileStatus.FAILED -> Triple(
            "Failed",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer
        )
        BatchFileStatus.CANCELLED -> Triple(
            "Cancelled",
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (status == BatchFileStatus.PROCESSING || status == BatchFileStatus.TRANSCRIBING) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 2.dp,
                    color = contentColor
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

class SttBatchViewModel(
    private val batchFileStreamer: SttBatchFileStreamer,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
    private val resources: SttResourceLoader
) {
    private val scope = CoroutineScope(SupervisorJob() +
            dispatchers.default)
    private val _state = MutableStateFlow(SttBatchState())
    val state: StateFlow<SttBatchState> = _state.asStateFlow()
    private var batchJob: Job? = null
    fun dispatch(action: SttBatchActions) {
        when (action) {
            is SttBatchActions.TranscribeFiles ->
                transcribeFiles(action.paths)
            is SttBatchActions.CancelBatch -> cancelBatch()
            is SttBatchActions.ClearError -> _state.update { it.copy(error = null) }
        }
    }
    private fun transcribeFiles(paths: List<String>) {
        batchJob?.cancel()
        val items = paths.distinct().map { path ->
            SttBatchFileItem(filePath = path, status =
                BatchFileStatus.PENDING)
        }
        if (items.isEmpty()) {
            _state.update {
                it.copy(
                    fileItems = emptyList(),
                    currentFileIndex = -1,
                    isRunning = false,
                    error = "No audio files selected."
                )
            }
            return
        }
        _state.update {
            it.copy(
                fileItems = items,
                currentFileIndex = 0,
                isRunning = true,
                error = null
            )
        }
        batchJob = scope.launch {
            for (index in items.indices) {
                val item = _state.value.fileItems.getOrNull(index) ?:
                continue
                _state.update { state ->
                    state.copy(
                        currentFileIndex = index,
                        fileItems = state.fileItems.mapIndexed { i,
                                                                 current ->
                            if (i == index) {
                                current.copy(
                                    status =
                                        BatchFileStatus.PROCESSING,
                                    finalTranscript = "",
                                    partialTranscript = "",
                                    error = null
                                )
                            } else {
                                current
                            }
                        }
                    )
                }
                if (!isSupportedAudioFile(item.filePath)) {
                    val msg = "Unsupported format (expected .wav or .mp3): ${item.filePath}"
                    logger.e("SttBatch", msg)
                    updateFileItem(index) {
                        it.copy(status = BatchFileStatus.FAILED,
                            partialTranscript = "", error = msg)
                    }
                    continue
                }
                var streamError: String? = null
                val collectJob = launch {
                    batchFileStreamer.results.collect { result ->
                        when (result) {
                            is SttResult.Partial -> {
                                updateFileItem(index) { current ->
                                    current.copy(partialTranscript =
                                        result.text)
                                }
                            }
                            is SttResult.Final -> {
                                updateFileItem(index) { current ->
                                    val merged =
                                        listOf(current.finalTranscript.trim(), result.text.trim())
                                            .filter { it.isNotEmpty() }
                                            .joinToString(" ")
                                    current.copy(finalTranscript =
                                        merged, partialTranscript = "")
                                }
                            }
                            is SttResult.Error -> {
                                streamError = result.message
                                logger.e("SttBatch", "Stream error for ${item.filePath}: ${result.message}")
                                updateFileItem(index) { current ->
                                    current.copy(partialTranscript =
                                        "", error = result.message)
                                }
                            }
                        }
                    }
                }
                try {
                    withContext(dispatchers.io) {
                        batchFileStreamer.streamFile(item.filePath)
                    }
                    collectJob.cancel()
                    val finalError = streamError ?:
                    _state.value.fileItems.getOrNull(index)?.error
                    if (finalError != null) {
                        updateFileItem(index) { current ->
                            current.copy(
                                status = BatchFileStatus.FAILED,
                                partialTranscript = "",
                                error = finalError
                            )
                        }
                    } else {
                        updateFileItem(index) { current ->
                            current.copy(
                                status = BatchFileStatus.COMPLETED,
                                partialTranscript = "",
                                error = null
                            )
                        }
                    }
                } catch (ce: CancellationException) {
                    collectJob.cancel()
                    throw ce
                } catch (t: Throwable) {
                    collectJob.cancel()
                    logger.e("SttBatch", "Failed streaming ${item.filePath}",t)
                    updateFileItem(index) { current -> current.copy(
                            status = BatchFileStatus.FAILED,
                            partialTranscript = "",
                            error = t.message ?: "Failed to transcribe file"
                        )
                    }
                }
            }
            _state.update { state ->
                val failedCount = state.fileItems.count { it.status == BatchFileStatus.FAILED }
                state.copy(
                    currentFileIndex = -1,
                    isRunning = false,
                    error = if (failedCount > 0)
                        "$failedCount of ${state.fileItems.size} files failed." else null
                )
            }
        }
    }
    private fun cancelBatch() {
        batchJob?.cancel()
        batchJob = null
        _state.update { state ->
            state.copy(
                currentFileIndex = -1,
                isRunning = false,
                fileItems = state.fileItems.map { item ->
                    if (item.status == BatchFileStatus.PENDING ||
                        item.status == BatchFileStatus.PROCESSING) {
                        item.copy(
                            status = BatchFileStatus.FAILED,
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
    private fun updateFileItem(index: Int, transform:
        (SttBatchFileItem) -> SttBatchFileItem) {
        _state.update { state ->
            state.copy(
                fileItems = state.fileItems.mapIndexed { i, item ->
                    if (i == index) transform(item) else item
                }
            )
        }
    }
    private fun isSupportedAudioFile(path: String): Boolean =
        path.endsWith(".wav", ignoreCase = true) ||
                path.endsWith(".mp3", ignoreCase = true)
}
