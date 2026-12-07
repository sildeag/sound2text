package com.sildeag.sound2text.sttdesktop.di

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.stt.audio.AudioFileStreamer
import com.sildeag.sound2text.core.stt.audio.AudioRecorder
import com.sildeag.sound2text.sttdesktop.audio.DesktopAudioRecorder
import com.sildeag.sound2text.sttdesktop.audio.FilePcmStreamer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module
val sttDesktopAudioModule: Module = module {
    single<AudioFileStreamer> {
        FilePcmStreamer(
            streamingController = get(),
            ioDispatcher = get<DispatcherProvider>().io
        )
    }
    single<AudioRecorder> {
        val dispatchers: DispatcherProvider = get()
        DesktopAudioRecorder(
            streamingController = get(),
            sampleRate = 16000f,
            scope = CoroutineScope(SupervisorJob() +
                    dispatchers.default)
        )
    }
}
