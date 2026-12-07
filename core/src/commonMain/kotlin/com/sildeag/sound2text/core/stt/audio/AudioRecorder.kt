package com.sildeag.sound2text.core.stt.audio

interface AudioRecorder {
    suspend fun start()
    suspend fun stop()
}