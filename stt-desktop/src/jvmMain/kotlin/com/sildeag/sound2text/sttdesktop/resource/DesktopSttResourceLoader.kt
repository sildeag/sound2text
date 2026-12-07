package com.sildeag.sound2text.sttdesktop.resource

import com.sildeag.sound2text.core.resource.SttResourceLoader
import java.io.File
import java.io.InputStream
import java.net.URL
class DesktopSttResourceLoader(
    private val baseDir: File = File(System.getProperty("user.dir"))
) : SttResourceLoader {
    override fun resolveModelPath(modelDirName: String): String {
        val direct = File(baseDir, "models/$modelDirName")
        if (direct.exists()) return direct.absolutePath
        val appCommonModels = File(baseDir, "appcommon/models/$modelDirName")
        if (appCommonModels.exists()) return appCommonModels.absolutePath
        return direct.absolutePath
    }
    override fun loadURL(path: String): URL? {
        val file = File(path)
        if (file.exists()) return file.toURI().toURL()
        return this::class.java.classLoader?.getResource(path.trimStart('/'))
    }
    override fun loadAsStream(path: String): InputStream? {
        val file = File(path)
        if (file.exists()) return file.inputStream()
        return this::class.java.classLoader?.getResourceAsStream(path.trimStart('/'))
    }
    override fun readTextFromResource(path: String): String? =
        loadAsStream(path)?.bufferedReader()?.use { it.readText() }
}