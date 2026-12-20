package ai.decisionos.nubi.ui.compose

import org.junit.Assert.*
import org.junit.Test

class NubiDictationTest {
    private class Driver : NubiSpeechDriver {
        lateinit var listener: NubiSpeechDriver.Listener
        var finishes = 0
        var cancels = 0
        override fun start(listener: NubiSpeechDriver.Listener) { this.listener = listener }
        override fun finish() { finishes++ }
        override fun cancel() { cancels++ }
    }

    private val driver = Driver()
    private val voice = NubiDictationController(driver)

    @Test fun doubleFinishAndLateFinalCannotSubmitTwice() {
        voice.start()
        driver.listener.partial("부분", 1, listOf(1f))
        voice.finish(true)
        voice.finish(true)
        assertEquals(1, driver.finishes)
        assertNull(voice.takeResult())
        driver.listener.finalText("확정")
        driver.listener.finalText("중복")
        val result = requireNotNull(voice.takeResult())
        assertEquals("확정", result.streamingText)
        assertTrue(result.sendWhenReady)
        assertNull(voice.takeResult())
    }

    @Test fun cancelInvalidatesOldCallbacksEvenAfterRestart() {
        voice.start()
        val old = driver.listener
        voice.finish(true)
        voice.cancel()
        voice.start()
        old.partial("늦은 입력", 1, emptyList())
        old.finalText("늦은 전송")
        old.error("늦은 오류")
        assertEquals(NubiDictationPhase.LISTENING, voice.state.value.phase)
        assertEquals("", voice.state.value.streamingText)
        driver.listener.finalText("새 결과")
        assertFalse(requireNotNull(voice.takeResult()).sendWhenReady)
        assertEquals(2, driver.cancels)
    }

    @Test fun failurePreservesPartialWithoutSend() {
        voice.start()
        driver.listener.partial("임시 문장", 2, emptyList())
        voice.finish(true)
        driver.listener.error("인식 실패")
        val result = requireNotNull(voice.takeResult())
        assertEquals("임시 문장", result.streamingText)
        assertFalse(result.sendWhenReady)
        assertNotNull(result.error)
    }

    @Test fun emptyResultNeverFabricatesText() {
        voice.start()
        voice.finish(true)
        driver.listener.finalText(" ")
        val result = requireNotNull(voice.takeResult())
        assertEquals("", result.streamingText)
        assertFalse(result.sendWhenReady)
    }
}
