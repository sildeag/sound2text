package com.sildeag.sound2text.core.audio

import java.io.File

fun interface AudioFileScanner {
    suspend fun scanAudioFiles(
        directory: File,
        recursive: Boolean,
    ): List<File>
}
