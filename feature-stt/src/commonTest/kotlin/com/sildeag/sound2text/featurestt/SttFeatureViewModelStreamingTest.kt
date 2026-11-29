package com.sildeag.sound2text.featurestt

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.pdf.api.LoadedPdf
import com.sildeag.sound2text.core.resource.ResourceLoader
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.model.SttResult
import com.sildeag.sound2text.core.stt.audio.AudioFileStreamer
import com.sildeag.sound2text.core.stt.streaming.AudioRecorder
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.io.InputStream
import java.net.URL
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
@OptIn(ExperimentalCoroutinesApi::class)
class SttFeatureViewModelStreamingTest {
    // --- Fakes ---
    private class TestDispatcherProvider(
        private val dispatcher: TestDispatcher
    ) : DispatcherProvider {
        override val main: CoroutineDispatcher = dispatcher
        override val default: CoroutineDispatcher = dispatcher
        override val io: CoroutineDispatcher = dispatcher
    }
    private class FakeStreamingController : SttStreamingController {
        private val _results =
            MutableSharedFlow<SttResult>(extraBufferCapacity = 32)
        override val results: Flow<SttResult> = _results
        var startedCount = 0
            private set
        var stoppedCount = 0
            private set
        override suspend fun start() {
            startedCount++
        }
        override suspend fun feed(chunk: ByteArray) = Unit
        override suspend fun stop() {
            stoppedCount++
        }
        suspend fun emitResult(result: SttResult) {
            _results.emit(result)
        }
    }
    private class FakeAudioRecorder : AudioRecorder {
        var isRecording = false
            private set
        var startCalls = 0
            private set
        var stopCalls = 0
            private set
        override suspend fun start() {
            startCalls++
            isRecording = true
        }
        override suspend fun stop() {
            stopCalls++
            isRecording = false
        }
    }
    private class FakeAudioFileStreamer(
        private val controller: FakeStreamingController,
        private val scriptByPath: Map<String, suspend
        FakeStreamingController.() -> Unit>
    ) : AudioFileStreamer {
        override val results: Flow<SttResult> = controller.results
        val streamedPaths = mutableListOf<String>()
        override suspend fun streamFile(path: String) {
            streamedPaths += path
            val action = scriptByPath[path]
                ?: error("No scripted behavior configured for path:$path")
            controller.action()
        }
    }
    private fun createViewModel(
        dispatcher: TestDispatcher,
        controller: FakeStreamingController =
            FakeStreamingController(),
        recorder: FakeAudioRecorder = FakeAudioRecorder(),
        fileScript: Map<String, suspend FakeStreamingController.() ->
        Unit> = emptyMap()
    ): Triple<SttFeatureViewModel, FakeStreamingController,
            FakeAudioRecorder> {
        val dispatchers = TestDispatcherProvider(dispatcher)
        val logger = object : Logger {
            override fun d(tag: String, message: String) = Unit
            override fun e(tag: String, message: String, throwable:
            Throwable?) = Unit
        }
        val resources = object : ResourceLoader {
            suspend fun loadBytes(path: String): ByteArray =
                ByteArray(0)

            override fun loadURL(path: String): URL? {
                TODO("Not yet implemented")
            }

            override fun loadRelative(
                clazz: Class<*>,
                relativePath: String
            ): URL? {
                TODO("Not yet implemented")
            }

            override fun loadAsStream(path: String): InputStream? {
                TODO("Not yet implemented")
            }

            override fun readTextFromResource(path: String): String? {
                TODO("Not yet implemented")
            }

            override fun loadBytes(bytes: ByteArray): LoadedPdf {
                TODO("Not yet implemented")
            }
        }
        val engine = object : SttEngine {
            override suspend fun start() {
                TODO("Not yet implemented")
            }

            override suspend fun processAudio(bytes: ByteArray):
                    SttResult = SttResult.Final("")

            override suspend fun finish(): String {
                TODO("Not yet implemented")
            }

            override suspend fun stop() {
                TODO("Not yet implemented")
            }
        }
        val fileStreamer = FakeAudioFileStreamer(controller,
            fileScript)
        val viewModel = SttFeatureViewModel(
            sttEngine = engine,
            streamingController = controller,
            audioRecorder = recorder,
            fileStreamer = fileStreamer,
            dispatchers = dispatchers,
            logger = logger,
            resources = resources
        )
        return Triple(viewModel, controller, recorder)
    }
    // --- Tests ---
    @Test
    fun `live recording streams partial and final results then stops cleanly`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val (viewModel, controller, recorder) =
            createViewModel(dispatcher)
        viewModel.startRecording()
        advanceUntilIdle()
        assertTrue(recorder.isRecording)
        assertEquals(1, recorder.startCalls)
        assertTrue(viewModel.state.value.isProcessing)
        controller.emitResult(SttResult.Partial("hello"))
        advanceUntilIdle()
        assertEquals("hello",
            viewModel.state.value.partialTranscript)
        controller.emitResult(SttResult.Final("hello world"))
        advanceUntilIdle()
        assertEquals("hello world",
            viewModel.state.value.finalTranscript)
        assertEquals("", viewModel.state.value.partialTranscript)
        viewModel.stopRecording()
        advanceUntilIdle()
        assertFalse(recorder.isRecording)
        assertEquals(1, recorder.stopCalls)
        assertFalse(viewModel.state.value.isProcessing)
        assertNull(viewModel.state.value.error)
    }
    @Test
    fun `batch file transcription processes multiple files sequentially and updates item states`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val paths = listOf("/audio/clip1.wav", "/audio/clip2.wav")
        val fileScript: Map<String, suspend FakeStreamingController.
            () -> Unit> = mapOf(
            "/audio/clip1.wav" to {
                emitResult(SttResult.Partial("first"))
                emitResult(SttResult.Final("first clip"))
            },
            "/audio/clip2.wav" to {
                emitResult(SttResult.Final("second clip"))
            }
        )
        val (viewModel, _, _) = createViewModel(dispatcher,
            fileScript = fileScript)
        viewModel.transcribeFiles(paths)
        advanceUntilIdle()
        val state = viewModel.state.value
        assertFalse(state.isProcessing)
        assertNull(state.error)
        assertEquals(2, state.fileItems.size)
        assertEquals(
            SttFeatureViewModel.FileTranscriptionStatus.Completed,
            state.fileItems[0].status)
        assertEquals("first clip",
            state.fileItems[0].finalTranscript)
        assertEquals(
            SttFeatureViewModel.FileTranscriptionStatus.Completed,
            state.fileItems[1].status)
        assertEquals("second clip",
            state.fileItems[1].finalTranscript)
    }
    @Test
    fun `file streaming error marks failing item without crashing ViewModel`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val fileScript: Map<String, suspend FakeStreamingController.
            () -> Unit> = mapOf(
            "/audio/missing.wav" to {
                throw IllegalArgumentException("Audio file not found")
            }
        )
        val (viewModel, _, _) = createViewModel(dispatcher,
            fileScript = fileScript)
        viewModel.transcribeFiles(listOf("/audio/missing.wav"))
        advanceUntilIdle()
        val state = viewModel.state.value
        assertFalse(state.isProcessing)
        assertEquals(
            SttFeatureViewModel.FileTranscriptionStatus.Failed,
            state.fileItems.single().status)
        assertEquals("Audio file not found",
            state.fileItems.single().error)
    }
}