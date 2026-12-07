package com.sildeag.sound2text.core.stt.audio

import com.sildeag.sound2text.core.stt.model.SttResult
import kotlinx.coroutines.flow.Flow

interface AudioFileStreamer {
    val results: Flow<SttResult>
    suspend fun streamFile(path: String)
}
interface AudioFolderScanner {
    suspend fun scanAudioFiles(folderPath: String, recursive: Boolean = false): List<String>
}
