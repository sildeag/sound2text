package com.sildeag.sound2text.featurestt.state

import com.sildeag.sound2text.featurestt.model.UiRecording

sealed interface SttPhase {
    data object Idle : SttPhase
    data object Starting : SttPhase
    data object Recording : SttPhase
    data object Stopping : SttPhase
    data object Processing : SttPhase
    data class Error(val message: String) : SttPhase
}

data class SttUiState(
    val phase: SttPhase = SttPhase.Idle,
    val finalTranscript: String = "",
    val partialTranscript: String = "",
    val recordings: List<UiRecording> = emptyList()
) {
    val isRecording: Boolean get() = phase is SttPhase.Recording
    val isBusy: Boolean get() = phase is SttPhase.Starting ||
            phase is SttPhase.Recording ||
            phase is SttPhase.Stopping ||
            phase is SttPhase.Processing

    val transcript: String
        get() = listOf(finalTranscript.trim(), partialTranscript.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")
}



/*
package com.sildeag.wac2wav.featurestt.state

import com.sildeag.wac2wav.featurestt.model.RecordingState

data class SttUiState(
    val lifecycle: SttUiLifecycle = SttUiLifecycle.Idle,
    val partialText: String = "",
    val finalText: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null,
    val recordingState: RecordingState = RecordingState.Idle
)
*/