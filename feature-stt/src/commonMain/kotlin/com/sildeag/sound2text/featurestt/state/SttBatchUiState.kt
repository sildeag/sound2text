package com.sildeag.sound2text.featurestt.state

import com.sildeag.sound2text.featurestt.viewmodel.SttBatchFileItem

data class SttBatchUiState(
    val selectedFolderPath: String? = null,
    val isScanningFolder: Boolean = false,
    val isBatchRunning: Boolean = false,
    val currentFileIndex: Int = -1,
    val livePartialText: String = "",
    val combinedTranscript: String = "",
    val batchItems: List<SttBatchFileItem> = emptyList(),
    val errorBanner: String? = null
)