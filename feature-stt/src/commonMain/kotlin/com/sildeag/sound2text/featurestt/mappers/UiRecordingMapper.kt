package com.sildeag.sound2text.featurestt.mappers

import com.sildeag.sound2text.featurestt.model.UiRecording
import com.sildeag.sound2text.featurestt.state.SttPhase

class UiRecordingMapper {

    fun map(state: SttPhase): UiRecording =
        when (state) {
            SttPhase.Idle ->
                UiRecording(status = "Idle")

            SttPhase.Starting ->
                UiRecording(status = "Starting")

            SttPhase.Recording ->
                UiRecording(status = "Recording")

            SttPhase.Stopping ->
                UiRecording(status = "Stopping")

            SttPhase.Processing ->
                UiRecording(status = "Processing")

            is SttPhase.Error ->
                UiRecording(
                    status = "Error",
                    lastError = state.message
                )
        }

}
/**
 * Maps core SttPhase into UiRecording for UI consumption.
 */
/*
class RecordingUiMapper {
    fun map(state: SttPhase): UiRecording =
        UiRecording(
            isRecording = state.isRecording,
            amplitude = state.amplitude,
            waveform = state.waveform,
            durationMs = state.durationMs,
            filePath = state.filePath,
            lastError = state.lastError
        )
}
*/