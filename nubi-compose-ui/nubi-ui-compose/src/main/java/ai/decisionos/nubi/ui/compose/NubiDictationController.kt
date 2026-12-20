package ai.decisionos.nubi.ui.compose

import androidx.annotation.MainThread
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One recognizer per start. Bind the listener to that recognizer, including permission callbacks. */
interface NubiSpeechDriver {
    fun start(listener: Listener)
    fun finish()
    fun cancel()

    interface Listener {
        fun partial(text: String, seconds: Long, bars: List<Float>)
        fun finalText(text: String)
        fun error(message: String)
    }
}

/** Driver callbacks and UI actions are serialized on the Android main thread. */
@MainThread
class NubiDictationController(private val driver: NubiSpeechDriver) {
    private val mutable = MutableStateFlow(NubiDictationState())
    val state = mutable.asStateFlow()
    private var generation = 0L

    fun start() {
        if (state.value.phase != NubiDictationPhase.IDLE) return
        val token = ++generation
        mutable.value = NubiDictationState(phase = NubiDictationPhase.LISTENING)
        val listener = object : NubiSpeechDriver.Listener {
            override fun partial(text: String, seconds: Long, bars: List<Float>) {
                if (token != generation || state.value.phase != NubiDictationPhase.LISTENING) return
                mutable.value = state.value.copy(
                    streamingText = text, elapsedSeconds = seconds, waveformBars = bars.toList(),
                )
            }

            override fun finalText(text: String) {
                if (token != generation) return
                if (text.isBlank()) return error("말소리를 인식하지 못했어요.")
                complete(text.trim(), null)
            }

            override fun error(message: String) {
                if (token == generation) complete(state.value.streamingText, message)
            }
        }
        try {
            driver.start(listener)
        } catch (_: RuntimeException) {
            listener.error("음성 입력을 시작할 수 없어요.")
        }
    }

    fun finish(send: Boolean) {
        if (state.value.phase != NubiDictationPhase.LISTENING) return
        mutable.value = state.value.copy(phase = NubiDictationPhase.FINISHING, sendWhenReady = send)
        try {
            driver.finish()
        } catch (_: RuntimeException) {
            if (state.value.phase == NubiDictationPhase.FINISHING) {
                complete(state.value.streamingText, "음성 입력을 마치지 못했어요.")
            }
        }
    }

    private fun complete(text: String, error: String?) {
        ++generation
        mutable.value = state.value.copy(
            phase = NubiDictationPhase.READY,
            streamingText = text,
            sendWhenReady = error == null && state.value.sendWhenReady,
            error = error,
        )
        driver.cancel()
    }

    fun cancel() {
        if (state.value.phase == NubiDictationPhase.IDLE) return
        ++generation
        val running = state.value.phase != NubiDictationPhase.READY
        mutable.value = NubiDictationState()
        if (running) driver.cancel()
    }

    /** Only the visible composer can claim a result, once, before dispatching a send. */
    fun takeResult(): NubiDictationState? {
        val result = state.value
        if (result.phase != NubiDictationPhase.READY) return null
        mutable.value = NubiDictationState()
        return result
    }
}
