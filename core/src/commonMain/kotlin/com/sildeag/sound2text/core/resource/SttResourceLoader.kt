package com.sildeag.sound2text.core.resource

import java.io.InputStream
import java.net.URL
interface SttResourceLoader {
    fun resolveModelPath(modelDirName: String): String
    fun loadURL(path: String): URL?
    fun loadAsStream(path: String): InputStream?
    fun readTextFromResource(path: String): String?
}
