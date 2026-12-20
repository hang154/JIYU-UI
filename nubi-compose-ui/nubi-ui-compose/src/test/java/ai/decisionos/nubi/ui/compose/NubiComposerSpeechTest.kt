package ai.decisionos.nubi.ui.compose

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class NubiComposerSpeechTest {
    private class Turn(val reply: NubiComposerSpeech.Reply) : NubiComposerSpeech.Turn {
        var toggles = 0
        var disposed = false
        override fun toggle() { toggles++ }
        override fun dispose() { disposed = true }
        fun send(state: String, text: String = "") {
            reply.receive(JSONObject().put("state", state).put("text", text))
        }
    }

    private lateinit var turn: Turn
    private val voice = NubiDictationController(NubiComposerSpeech { reply ->
        Turn(reply).also { turn = it }
    })

    @Test fun deferredStopSurvivesDuplicateListeningEvents() {
        voice.start()
        voice.finish(true)
        assertEquals(1, turn.toggles)
        turn.send("listening")
        turn.send("listening")
        assertEquals(2, turn.toggles)
        turn.send("final", "학식 알려 줘")
        assertTrue(turn.disposed)
        val result = requireNotNull(voice.takeResult())
        assertTrue(result.sendWhenReady)
        assertEquals("학식 알려 줘", result.streamingText)
    }

    @Test fun oldPermissionAndResultEventsCannotRestartOrSubmit() {
        voice.start()
        val previous = turn
        voice.cancel()
        voice.start()
        previous.send("listening")
        previous.send("final", "이전")
        assertNull(voice.takeResult())
        turn.send("listening")
        turn.send("partial", "현재")
        turn.send("error")
        assertTrue(previous.disposed)
        val result = requireNotNull(voice.takeResult())
        assertFalse(result.sendWhenReady)
        assertEquals("현재", result.streamingText)
    }
}
