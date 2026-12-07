package com.sildeag.sound2text.sttdesktop.audio

import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.core.stt.audio.AudioFileStreamer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
class FilePcmStreamer(
    private val streamingController: SttStreamingController,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val chunkSizeBytes: Int = 4096
) : AudioFileStreamer {
    private val voskTargetFormat = AudioFormat(
        /* sampleRate = */ 16000f,
        /* sampleSizeInBits = */ 16,
        /* channels = */ 1,
        /* signed = */ true,
        /* bigEndian = */ false
    )
    override val results: Flow<SttResult> = streamingController.results
    override suspend fun streamFile(path: String) {
        TODO("Not yet implemented")
    }

    suspend fun streamFile(file: File) {
        require(file.exists() && file.isFile) { "Audio file not found: ${file.absolutePath}" }
            require(chunkSizeBytes > 0) { "chunkSizeBytes must be positive" }
            withContext(ioDispatcher) {
                AudioSystem.getAudioInputStream(file).use { rawStream ->
                    openNormalizedPcmStream(rawStream).use { pcmStream ->
                        streamingController.start()
                        try {
                            val buffer = ByteArray(chunkSizeBytes)
                            while (true) {
                                ensureActive()
                                val bytesRead = pcmStream.read(buffer, 0, buffer.size)
                                if (bytesRead < 0) break
                                if (bytesRead > 0) {
                                    val chunk = if (bytesRead == buffer.size) {
                                        buffer.copyOf()
                                    } else {
                                        buffer.copyOf(bytesRead)
                                    }
                                    streamingController.feed(chunk)
                                }
                            }
                        } finally {
                            streamingController.stop()
                        }
                    }
                }
            }
        }
        private fun openNormalizedPcmStream(rawStream: AudioInputStream):
                AudioInputStream {
            val sourceFormat = rawStream.format
            // Step 1: Decode compressed formats (e.g., MP3) to signed PCM first if needed
            val signedPcmStream: AudioInputStream = if (sourceFormat.encoding !=
                AudioFormat.Encoding.PCM_SIGNED) {
                val sampleRate = sourceFormat.sampleRate.takeIf { it > 0f } ?:
                voskTargetFormat.sampleRate
                val channels = sourceFormat.channels.takeIf { it > 0 } ?: 1
                val decodedFormat = AudioFormat(
                    /* encoding = */ AudioFormat.Encoding.PCM_SIGNED,
                    /* sampleRate = */ sampleRate,
                    /* sampleSizeInBits = */ 16,
                    /* channels = */ channels,
                    /* frameSize = */ channels * 2,
                    /* frameRate = */ sampleRate,
                    /* bigEndian = */ false
                )
                AudioSystem.getAudioInputStream(decodedFormat, rawStream)
            } else {
                rawStream
            }
            // Step 2: Convert to 16kHz, 16-bit, mono, little-endian PCM
            return if (formatsMatch(signedPcmStream.format, voskTargetFormat)) {
                signedPcmStream
            } else {
                AudioSystem.getAudioInputStream(voskTargetFormat, signedPcmStream)
            }
        }
        private fun formatsMatch(a: AudioFormat, b: AudioFormat): Boolean {
            return a.encoding == b.encoding &&
                    kotlin.math.abs(a.sampleRate - b.sampleRate) < 0.01f &&
                    a.sampleSizeInBits == b.sampleSizeInBits &&
                    a.channels == b.channels &&
                    a.isBigEndian == b.isBigEndian
        }
    }