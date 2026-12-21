package ai.decisionos.nubi.ui.compose

import android.content.Context
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow

/** A host owns the persistent Gecko session. Detaching a view never closes the session. */
interface NubiBrowserViews {
    fun attach(context: Context, session: NubiBrowserSession): View
    fun detach(view: View)
}

/** Java entry point. Attach to a tree with lifecycle, saved state and back dispatcher owners. */
object NubiComposeHost {
    @JvmStatic
    @JvmOverloads
    fun create(
        context: Context,
        snapshots: StateFlow<NubiUiState>,
        port: NubiUiPort,
        browser: NubiBrowserViews? = null,
    ): ComposeView = ComposeView(context).apply {
        id = R.id.nubi_compose_root
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            val snapshot by snapshots.collectAsStateWithLifecycle()
            val pairing = port as? NubiPairingPort
            val safety = androidx.compose.runtime.remember(port) { (port as? NubiSafetyPort)?.safety ?: NubiSafety(context) }
            androidx.compose.runtime.CompositionLocalProvider(LocalAgentPolicy provides pairing?.policyUrl, LocalSafety provides safety) {
            if (!safety.accepted) {
                SafetyTerms(safety)
                return@CompositionLocalProvider
            }
            NubiMuseApp(snapshot, port, browserContent = if (browser == null) null else { session ->
                key(session.sessionId, session.tabSlot, session.taskId) {
                    AndroidView(
                        factory = { browser.attach(it, session) },
                        modifier = Modifier.fillMaxSize(),
                        onRelease = browser::detach,
                        onReset = null,
                    )
                }
            })
            if (pairing?.pairingVisible == true) {
                androidx.compose.ui.window.Dialog(
                    onDismissRequest = pairing::closePairing,
                    properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
                ) { pairing.Pairing() }
            }
            }
        }
    }
}
