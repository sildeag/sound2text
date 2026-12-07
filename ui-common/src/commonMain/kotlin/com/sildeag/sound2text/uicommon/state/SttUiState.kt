package com.sildeag.sound2text.uicommon.state

import com.sildeag.sound2text.uicommon.models.RecordingState


data class SttUiState(
    val recordingState: RecordingState = RecordingState.Idle(),
    val partialText: String = "",
    val finalText: String = "",
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)