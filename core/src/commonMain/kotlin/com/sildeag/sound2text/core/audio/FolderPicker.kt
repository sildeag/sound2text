package com.sildeag.sound2text.core.audio

import java.io.File
fun interface FolderPicker {
    suspend fun chooseFolder(title: String): File?
}
