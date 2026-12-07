package com.sildeag.sound2text.core.stt.batch

import com.sildeag.sound2text.core.stt.model.SttResult
import kotlinx.coroutines.flow.Flow
interface SttBatchFileStreamer {
    val results: Flow<SttResult>
    suspend fun streamFile(path: String)
}