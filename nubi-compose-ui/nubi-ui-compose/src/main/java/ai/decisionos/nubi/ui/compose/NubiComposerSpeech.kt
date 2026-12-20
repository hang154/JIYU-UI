package ai.decisionos.nubi.ui.compose

import org.json.JSONObject

/**
 * Java bridge for NubiComposerVoice.Reply. Each recognition owns a fresh reply sink.
 * Forward permission results only to the current turn, and dispose cancelled turns.
 */
class NubiComposerSpeech(private val factory: Factory) : NubiSpeechDriver {
    fun interface Factory {
        fun create(reply: Reply): Turn
    }

    fun interface Reply {
        fun receive(event: JSONObject)
    }

    interface Turn {
        fun toggle()
        fun dispose()
    }

    private var active: Turn? = null
    private var ready = false
    private var finishRequested = false

    override fun start(listener: NubiSpeechDriver.Listener) {
        check(active == null)
        val startTime = System.nanoTime()
        lateinit var turn: Turn
        turn = factory.create { event ->
            if (active !== turn) return@create
            val text = event.optString("text")
            when (event.optString("state")) {
                "listening" -> if (!ready) {
                    ready = true
                    if (finishRequested) turn.toggle()
                }
                "partial" -> listener.partial(text, (System.nanoTime() - startTime) / 1_000_000_000L, emptyList())
                "final" -> listener.finalText(text)
                "error" -> listener.error(event.optString("message", "음성 인식 오류"))
                "idle" -> listener.error("음성 입력이 취소됐어요.")
            }
        }
        active = turn
        turn.toggle()
    }

    override fun finish() {
        if (finishRequested) return
        finishRequested = true
        if (ready) active?.toggle()
    }

    override fun cancel() {
        val turn = active
        active = null
        ready = false
        finishRequested = false
        turn?.dispose()
    }
}
