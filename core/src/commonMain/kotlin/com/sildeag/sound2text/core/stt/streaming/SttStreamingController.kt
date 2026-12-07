package com.sildeag.sound2text.core.stt.streaming

import com.sildeag.sound2text.core.stt.model.SttResult
import kotlinx.coroutines.flow.Flow
interface SttStreamingController {
    val results: Flow<SttResult>
    suspend fun start()
    suspend fun feed(chunk: ByteArray)
    suspend fun stop()
}