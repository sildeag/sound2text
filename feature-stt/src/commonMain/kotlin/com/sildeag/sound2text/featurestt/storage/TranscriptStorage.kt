package com.sildeag.sound2text.featurestt.storage

interface TranscriptStorage {
    suspend fun saveTranscript(text: String)
}