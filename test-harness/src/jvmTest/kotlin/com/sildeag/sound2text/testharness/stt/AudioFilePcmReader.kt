package com.sildeag.sound2text.testharness.stt

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
class AudioFilePcmReader(
    private val dispatchers: DispatcherProvider
)
{
    private val targetFormat = AudioFormat(
        /* encoding = */ AudioFormat.Encoding.PCM_SIGNED,
        /* sampleRate = */ 16_000f,
        /* sampleSizeInBits = */ 16,
        /* channels = */ 1,
        /* frameSize = */ 2, // 16-bit mono = 2 bytes per sample
        /* frameRate = */ 16_000f,
        /* bigEndian = */ false
    )
    suspend fun readAs16kMonoPcm(file: File): ByteArray =
        withContext(dispatchers.io)
        {

            require(file.exists() && file.isFile)
            { "Audio file not found: ${file.absolutePath}" }
                AudioSystem.getAudioInputStream(file).use { sourceStream ->
                    val pcmStream = if (sourceStream.format.matches(targetFormat)) {
                        sourceStream
                    } else {
                        AudioSystem.getAudioInputStream(targetFormat,
                            sourceStream)
                    }
                    pcmStream.use { converted ->
                        val out = ByteArrayOutputStream()
                        val buffer = ByteArray(4096)
                        while (true) {
                            val read = converted.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                        }
                        out.toByteArray()
                    }
            }
        }
}
