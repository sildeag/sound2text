package com.sildeag.sound2text.sttdesktop.di

import java.nio.file.Files
import java.nio.file.Path

object VoskModelConfig {
    const val ENV_MODEL_PATH = "VOSK_MODEL_PATH"
    const val PROP_MODEL_PATH = "vosk.model.path"

    fun resolveModelPath(defaultRelativePath: String = "models/vosk-model-small-en-us-0.15"): String {
        val raw = System.getenv(ENV_MODEL_PATH)?.trim()?.takeIf { it.isNotEmpty() }
            ?: System.getProperty(PROP_MODEL_PATH)?.trim()?.takeIf { it.isNotEmpty() }
            ?: defaultRelativePath

        val path = Path.of(raw)
        require(Files.exists(path) && Files.isDirectory(path)) {
            "Vosk model directory not found at '${path.toAbsolutePath()}'. " +
                    "Set $ENV_MODEL_PATH or -D$PROP_MODEL_PATH to an extracted Vosk model folder."
        }
        return path.toAbsolutePath().toString()
    }
}