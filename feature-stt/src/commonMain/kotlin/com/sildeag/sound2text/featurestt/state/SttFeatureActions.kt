package com.sildeag.sound2text.featurestt.state

import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel

data class SttFeatureState(
    val finalTranscript: String = "",
    val partialTranscript: String = "",
    val isRecording: Boolean = false,
    val isProcessing: Boolean = false,
    val error: String? = null,
    val fileItems: List<SttFeatureViewModel.AudioFileTranscriptItem> = emptyList(),
    val currentFileIndex: Int = -1
) {
    val totalFiles: Int
        get() = fileItems.size

    val completedFiles: Int
        get() = fileItems.count {
            it.status == SttFeatureViewModel.FileTranscriptionStatus.Completed ||
                    it.status == SttFeatureViewModel.FileTranscriptionStatus.Failed
        }

    val batchProgressFraction: Float
        get() = if (fileItems.isEmpty()) 0f else completedFiles.toFloat() / fileItems.size.toFloat()

    val transcript: String
        get() {
            if (fileItems.isNotEmpty()) {
                return fileItems
                    .filter { it.transcript.isNotBlank() }
                    .joinToString("\n\n") { item ->
                        "[${item.path.substringAfterLast('/').substringAfterLast('\\')}]\n${item.transcript.trim()}"
                    }
            }
            return listOf(finalTranscript.trim(), partialTranscript.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }
}

sealed interface SttFeatureActions {
    data object StartRecording : SttFeatureActions
    data object StopRecording : SttFeatureActions
    data class TranscribeAudio(val bytes: ByteArray) : SttFeatureActions
    data class TranscribeFiles(val paths: List<String>) : SttFeatureActions
    data object CancelBatch : SttFeatureActions
    data object ClearError : SttFeatureActions
}
/*
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel

data class SttFeatureState(
    val finalTranscript: String = "",
    val partialTranscript: String = "",
    val isRecording: Boolean = false,
    val isProcessing: Boolean = false,
    val error: String? = null,
    val fileItems: List<SttFeatureViewModel.AudioFileTranscriptItem> = emptyList(),
    val currentFileIndex: Int = -1
) {
    constructor(
        finalTranscript: String,
        partialTranscript: String,
        fileItems: List<SttFeatureViewModel.AudioFileTranscriptItem>,
        currentFileIndex: Int,
        isProcessing: Boolean,
        error: Nothing?
    ) : this()

    val totalFiles: Int
        get() = fileItems.size
    val completedFiles: Int
        get() = fileItems.count {
            it.status == SttFeatureViewModel.FileTranscriptionStatus.Completed || it.status ==
                    SttFeatureViewModel.FileTranscriptionStatus.Failed
        }
    val batchProgressFraction: Float
        get() = if (fileItems.isEmpty()) 0f else completedFiles.toFloat() /
                fileItems.size.toFloat()
    val transcript: String
        get() {
            if (fileItems.isNotEmpty()) {
                return fileItems
                    .filter { it.transcript.isNotBlank() }
                    .joinToString("\n\n") { item ->
                        "[${item.path.substringAfterLast('/').substringAfterLast('\\')}]\n${item.transcript.trim()}"
                    }
            }
            return listOf(finalTranscript.trim(), partialTranscript.trim())
                .filter { it.isNotEmpty() }
                .joinToString(" ")
        }
}

sealed interface SttFeatureActions {
    data object StartRecording : SttFeatureActions
    data object StopRecording : SttFeatureActions
    data class TranscribeAudio(val bytes: ByteArray) : SttFeatureActions
    data class TranscribeFiles(val paths: List<String>) : SttFeatureActions
    data object CancelBatch : SttFeatureActions
    data object ClearError : SttFeatureActions
}

 */