package com.sildeag.sound2text.sttdesktop.audio


import com.sildeag.sound2text.core.stt.audio.AudioRecorder
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.TargetDataLine

class DesktopAudioRecorder(
    private val streamingController: SttStreamingController,
    private val sampleRate: Float = 16000f,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
) : AudioRecorder {
    private var line: TargetDataLine? = null
    private var recordingThread: Thread? = null
    private var consumerJob: Job? = null

    @Volatile
    private var isRecording = false

    override suspend fun start() {
        if (isRecording) return

        val format = AudioFormat(sampleRate, 16, 1, true, false)
        val info = DataLine.Info(TargetDataLine::class.java, format)
        val targetLine = AudioSystem.getLine(info) as TargetDataLine
        targetLine.open(format)
        targetLine.start()
        line = targetLine

        val audioChannel = Channel<ByteArray>(capacity = 32)
        streamingController.start()
        isRecording = true

        consumerJob = scope.launch {
            for (chunk in audioChannel) {
                streamingController.feed(chunk)
            }
        }

        recordingThread = Thread {
            val buffer = ByteArray(4096)
            while (isRecording) {
                val read = targetLine.read(buffer, 0, buffer.size)
                if (read > 0) {
                    audioChannel.trySend(buffer.copyOf(read))
                }
            }
            audioChannel.close()
        }.apply {
            isDaemon = true
            start()
        }
    }

    override suspend fun stop() {
        if (!isRecording) return
        isRecording = false

        recordingThread?.join()
        recordingThread = null

        consumerJob?.join()
        consumerJob = null

        line?.stop()
        line?.close()
        line = null

        streamingController.stop()
    }
}