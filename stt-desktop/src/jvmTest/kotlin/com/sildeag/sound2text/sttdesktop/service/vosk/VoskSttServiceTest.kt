package com.sildeag.sound2text.sttdesktop.service.vosk

import com.sildeag.sound2text.sttdesktop.stt.vosk.VoskSttEngine
import kotlin.test.Test
import kotlin.test.assertNotNull

class VoskSttEngineTest {
    @Test
    fun testEngineInstantiation() {
        val engine = VoskSttEngine(modelPath = "fake-path")
        assertNotNull(engine)
    }
}
