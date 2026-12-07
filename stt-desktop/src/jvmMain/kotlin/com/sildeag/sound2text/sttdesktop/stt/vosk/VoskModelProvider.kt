package com.sildeag.sound2text.sttdesktop.stt.vosk

import com.sildeag.sound2text.core.dispatchers.DispatcherProvider
import com.sildeag.sound2text.core.logging.Logger
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.vosk.Model
import java.io.File
class VoskModelProvider(
    private val modelDirPath: () -> String,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : AutoCloseable {
    private val mutex = Mutex()
    private var cachedModel: Model? = null
    private var loadedPath: String? = null
    /**
     * Returns the shared [Model], loading it lazily on
    [DispatcherProvider.io] if needed.
     * If the configured model directory changes, safely closes the
    old model before loading the new one.
     */
    suspend fun getOrLoadModel(): Model = mutex.withLock {
        val targetPath = modelDirPath()
        val existing = cachedModel
        if (existing != null && loadedPath == targetPath) {
            return@withLock existing
        }
        withContext(dispatchers.io) {
            val dir = File(targetPath)
            require(dir.exists() && dir.isDirectory) {
                "Vosk model directory does not exist: $targetPath"
            }
            // Close any previous model before allocating native memory for a new one
            existing?.close()
            cachedModel = null
            loadedPath = null
            logger.d("VoskModelProvider", "Loading Vosk model from $targetPath")
            val newModel = Model(targetPath)
            cachedModel = newModel
            loadedPath = targetPath
            newModel
        }
    }
    /**
     * Releases native Vosk model memory. Call when switching engines
    or shutting down the app.
     */
    suspend fun unload() = mutex.withLock {
        withContext(dispatchers.io) {
            cachedModel?.close()
            cachedModel = null
            loadedPath = null
            logger.d("VoskModelProvider", "Vosk model unloaded")
        }
    }
    override fun close() {
        cachedModel?.close()
        cachedModel = null
        loadedPath = null
    }
}