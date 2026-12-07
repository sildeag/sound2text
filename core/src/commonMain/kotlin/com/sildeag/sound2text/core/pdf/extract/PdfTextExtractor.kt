package com.sildeag.sound2text.core.pdf.extract

interface PdfTextExtractor {
    suspend fun extractText(bytes: ByteArray): List<String>
    // Overload or replace with a stream/file-based approach for large files:
    suspend fun extractText(file: java.io.File): List<String>
}