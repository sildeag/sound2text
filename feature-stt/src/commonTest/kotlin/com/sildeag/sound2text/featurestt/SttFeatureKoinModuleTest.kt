package com.sildeag.sound2text.featurestt

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import com.sildeag.sound2text.core.pdf.api.LoadedPdf
import com.sildeag.sound2text.core.resource.ResourceLoader
import com.sildeag.sound2text.core.stt.engine.SttEngine
import com.sildeag.sound2text.core.stt.streaming.SttStreamingController
import com.sildeag.sound2text.featurestt.viewmodel.SttFeatureViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.core.module.dsl.factoryOf
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.get
import java.io.InputStream
import java.net.URL
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame

class SttFeatureKoinModuleTest : KoinTest {

    @AfterEach
    fun tearDown() {
        stopKoin()
    }

    private val testCoreAndVoskModule = module {
        single<DispatcherProvider> {
            object : DispatcherProvider {
                override val main: CoroutineDispatcher = Dispatchers.Unconfined
                override val default: CoroutineDispatcher = Dispatchers.Default
                override val io: CoroutineDispatcher = Dispatchers.IO
            }
        }

        single<Logger> {
            object : Logger {
                override fun d(tag: String, message: String) = Unit
                override fun e(tag: String, message: String, throwable: Throwable?) = Unit
            }
        }

        single<ResourceLoader> {
            object : ResourceLoader {
                override fun loadURL(path: String): URL? = null
                override fun loadRelative(clazz: Class<*>, relativePath: String): URL? = null
                override fun loadAsStream(path: String): InputStream? = null
                override fun readTextFromResource(path: String): String? = null
                override fun loadBytes(bytes: ByteArray): LoadedPdf =
                    error("Not used in STT Koin test")
            }
        }

        single<SttEngine> {
            object : SttEngine {
                override suspend fun start() = Unit
                override suspend fun processAudio(chunk: ByteArray) = Unit
                override suspend fun finish(): String = "vosk-test"
                override suspend fun stop() = Unit
            }
        }

        single {
            val dispatchers: DispatcherProvider = get()
            SttStreamingController(
                engine = get(),
                scope = CoroutineScope(SupervisorJob() + dispatchers.default)
            )
        }
    }

    private val featureSttTestModule = module {
        factoryOf(::SttFeatureViewModel)
    }

    @Test
    fun `stt feature module resolves viewModel and dependencies`() {
        startKoin {
            modules(testCoreAndVoskModule, featureSttTestModule)
        }

        val engine: SttEngine = get()
        val controller: SttStreamingController = get()
        val vm1: SttFeatureViewModel = get()
        val vm2: SttFeatureViewModel = get()

        assertNotNull(engine)
        assertNotNull(controller)
        assertNotNull(vm1)
        assertNotNull(vm2)

        // Ensures SttFeatureViewModel is registered as a factory, not a stale instance
        assertNotSame(vm1, vm2)
    }
}