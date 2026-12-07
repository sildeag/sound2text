package com.sildeag.sound2text.core.audio

interface RecordingSource {
    fun start(onChunk: (ByteArray) -> Unit)
    fun stop()
}