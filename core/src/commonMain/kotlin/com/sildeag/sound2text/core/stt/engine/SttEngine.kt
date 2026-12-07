package com.sildeag.sound2text.core.stt.engine

import com.sildeag.sound2text.core.stt.model.SttResult

interface SttEngine {
    suspend fun start()
    suspend fun processAudio(chunk: ByteArray) // Returns Unit, relies on callbacks
    suspend fun finish(): String
    suspend fun stop()
}

interface CallbackSttEngine : SttEngine {
    var onResult: ((SttResult) -> Unit)?
}

abstract class BaseSttEngine : CallbackSttEngine {
    override var onResult: ((SttResult) -> Unit)? = null

    override suspend fun start() {}
    override suspend fun stop() {}
    override suspend fun finish(): String = ""

    protected fun emitPartial(text: String) {
        if (text.isNotBlank()) {
            onResult?.invoke(SttResult.Partial(text))
        }
    }

    protected fun emitFinal(text: String) {
        if (text.isNotBlank()) {
            onResult?.invoke(SttResult.Final(text))
        }
    }

    protected fun emitError(message: String) {
        onResult?.invoke(SttResult.Error(message))
    }
}