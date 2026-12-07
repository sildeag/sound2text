package com.sildeag.sound2text.testharness.stt

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
class FilePcmStreamer(
    private val dispatchers: DispatcherProvider
) {
    private val targetFormat = AudioFormat(
        /* encoding = */ AudioFormat.Encoding.PCM_SIGNED,
        /* sampleRate = */ 16_000f,
        /* sampleSizeInBits = */ 16,
        /* channels = */ 1,
        /* frameSize = */ 2, // 16-bit mono = 2 bytes per sample
        /* frameRate = */ 16_000f,
        /* bigEndian = */ false
    )
    /**
     * Streams [file] in fixed [chunkSizeBytes] PCM chunks into
    [controller].
     * Default 4096 bytes = 2048 samples = 128 ms of 16 kHz mono 16-
    bit audio.
     */
    suspend fun streamFile(
        file: File,
        controller: SttStreamingController,
        chunkSizeBytes: Int = 4096
    ) = withContext(dispatchers.io) {
        require(file.exists() && file.isFile) { "Audio file not ound: ${file.absolutePath}" }
            require(chunkSizeBytes > 0 && chunkSizeBytes % 2 == 0) {
                "chunkSizeBytes must be a positive even number for 16-bit PCM"
            }
            controller.start()
            try {
                AudioSystem.getAudioInputStream(file).use { sourceStream
                    ->
                    val pcmStream = if (sourceStream.format.matches(targetFormat)) {
                        sourceStream
                    } else {
                        AudioSystem.getAudioInputStream(targetFormat,
                            sourceStream)
                    }
                    pcmStream.use { converted ->
                        val buffer = ByteArray(chunkSizeBytes)
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            var offset = 0
                            while (offset < buffer.size) {
                                val read = converted.read(buffer, offset,
                                    buffer.size - offset)
                                if (read == -1) break
                                offset += read
                            }
                            if (offset == 0) break
                            val chunk = if (offset == buffer.size) {
                                buffer
                            } else {
                                // Final trailing partial chunk at EOF
                                buffer.copyOf(offset)
                            }
                            controller.feed(chunk)
                        }
                    }
                }
            } finally {
                controller.stop()
            }
        }
    }