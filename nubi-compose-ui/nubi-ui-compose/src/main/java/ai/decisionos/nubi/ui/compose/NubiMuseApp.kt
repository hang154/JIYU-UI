package ai.decisionos.nubi.ui.compose

import androidx.activity.compose.BackHandler
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Top-level Muse-style pure Jetpack Compose UI entrypoint for NUBI.
 *
 * P0 invariants enforced here:
 * 1. Modal overlays use `MuseModalSurface` and hide background accessibility/focus/gestures so
 *    taps, drags, and IME NEVER leak through to screens underneath.
 * 2. Hierarchical Android `BackHandler` closes exactly one layer per press:
 *    Browser Viewer -> Voice / Search / Settings / Connectors / Avatar Panel -> Attach Popover -> Drawer -> App Exit.
 * 3. Chat draft (`TextFieldValue` with cursor/selection) and scroll tracking live above `when (activeTab)`
 *    so tab switching NEVER wipes draft text or forces unwanted jump-to-bottom.
 */
@Composable
fun NubiMuseApp(
    state: NubiUiState,
    port: NubiUiPort,
    browserContent: (@Composable (NubiBrowserSession) -> Unit)? = null,
) {
    var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
    val group = state.groupRoom?.takeIf { it.id == selectedGroup }
    LaunchedEffect(state.groupRoom?.id) { if (state.groupRoom?.id != selectedGroup) selectedGroup = null }
    fun openGroup() {
        val target = state.groupRoom ?: return
        port.dictation.cancel()
        selectedGroup = target.id
    }
    var drawerOpen by rememberSaveable { mutableStateOf(false) }
    var avatarPanelOpen by rememberSaveable { mutableStateOf(false) }
    var browserViewerOpen by rememberSaveable { mutableStateOf(false) }
    var connectorsOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var attachMenuOpen by rememberSaveable { mutableStateOf(false) }

    // Hoisted chat draft (preserves text + cursor/selection across tab switches & modal dismissals)
    var chatDraft by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }
    var consumedEvent by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(state.composerEvent) {
        val event = state.composerEvent ?: return@LaunchedEffect
        if (consumedEvent == event.id) return@LaunchedEffect
        consumedEvent = event.id
        if (event.receivedShare) {
            val text = listOf(chatDraft.text, event.text).filter { it.isNotBlank() }.joinToString("\n")
            chatDraft = TextFieldValue(text, TextRange(text.length))
        } else if (chatDraft.text.trim() == event.text.trim()) {
            chatDraft = TextFieldValue("")
            attachMenuOpen = false
        }
    }
    var lastTrackedMessageId by rememberSaveable {
        mutableStateOf<String?>(null)
    }

    // Per-tab LazyListState preserved across tab switches
    val chatListState = rememberLazyListState()
    // Keep the room anchor outside the phone/docked branches, just like the personal chat.
    val groupListState = androidx.compose.runtime.key(state.groupRoom?.id) {
        rememberLazyListState()
    }
    val noticesListState = rememberLazyListState()
    val callsListState = rememberLazyListState()
    val goalsListState = rememberLazyListState()
    val libraryListState = rememberLazyListState()

    val unreadNotices = remember(state.notices) { state.notices.count { it.unread } }
    val sheetEnterEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    var mediaSelected by rememberSaveable { mutableStateOf(false) }
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    var targetTab by rememberSaveable { mutableStateOf<NubiTab?>(null) }
    var targetId by rememberSaveable { mutableStateOf<String?>(null) }
    val focusedId = targetId.takeIf { targetTab == state.activeTab }

    val voice = port.dictation
    val dictation by voice.state.collectAsStateWithLifecycle()
    val dictationActive = dictation.phase != NubiDictationPhase.IDLE
    val anyOverlayOpen = browserViewerOpen || searchOpen ||
        settingsOpen || connectorsOpen || avatarPanelOpen
    val composerVisible = group == null && state.activeTab == NubiTab.CHAT && !anyOverlayOpen && !drawerOpen
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { voice.cancel() }
    DisposableEffect(voice) { onDispose { voice.cancel() } }
    LaunchedEffect(composerVisible, dictation.phase) {
        if (!composerVisible) {
            voice.cancel()
        } else if (dictation.phase == NubiDictationPhase.READY) {
            val result = voice.takeResult() ?: return@LaunchedEffect
            result.error?.let(port::onNotify)
            if (result.streamingText.isNotBlank()) {
                val merged = listOf(chatDraft.text.trimEnd(), result.streamingText)
                    .filter { it.isNotBlank() }.joinToString(" ")
                chatDraft = TextFieldValue(merged, TextRange(merged.length))
                if (result.sendWhenReady) targetId = null
                if (result.sendWhenReady && port.onSendMessage(merged, state.pendingAttachments)) {
                    chatDraft = TextFieldValue("")
                }
            }
        }
    }

    fun selectTab(tab: NubiTab) {
        selectedGroup = null
        if (tab != NubiTab.CHAT) voice.cancel()
        attachMenuOpen = false
        targetId = null
        previewId = null
        port.onSelectTab(tab)
    }

    fun jump(tab: NubiTab, id: String?) {
        if (id.isNullOrBlank()) {
            port.onNotify("원본 항목을 찾을 수 없어요.")
            return
        }
        val artifact = state.artifacts.firstOrNull { it.id == id }
        if (tab == NubiTab.LIBRARY && artifact == null) {
            port.onNotify("파일을 찾을 수 없어요.")
            return
        }
        selectTab(tab)
        if (tab == NubiTab.LIBRARY && artifact != null) {
            mediaSelected = artifact.isMedia
            previewId = id
        }
        targetTab = tab
        targetId = id
    }

    LaunchedEffect(state.activeTab, focusedId) {
        val id = focusedId ?: return@LaunchedEffect
        // Secondary lists have one header item, the single conversation has none.
        val (list, index) = when (state.activeTab) {
            NubiTab.CHAT -> chatListState to state.messages.indexOfFirst { it.id == id }
            NubiTab.NOTICES -> noticesListState to state.notices.indexOfFirst { it.id == id }
            NubiTab.CALLS -> callsListState to state.calls.indexOfFirst { it.id == id }
            NubiTab.GOALS -> goalsListState to state.goals.indexOfFirst { it.id == id }
            NubiTab.LIBRARY -> libraryListState to state.artifacts.filter { it.isMedia == mediaSelected }.indexOfFirst { it.id == id }
        }
        if (index >= 0) {
            if (state.activeTab == NubiTab.CHAT) lastTrackedMessageId = state.messages.lastOrNull()?.id
            list.scrollToItem(index + if (state.activeTab == NubiTab.CHAT) 0 else 1)
            delay(1800)
        } else {
            port.onNotify("원본 항목을 찾을 수 없어요.")
        }
        targetId = null
    }

    fun browserCommand(command: NubiBrowserCommand) {
        port.onBrowserCommand(state.browserSession, command)
    }

    // Strict 1-step-per-press Back hierarchy (IME is dismissed first by Android before BackHandler runs)
    BackHandler(enabled = group != null || anyOverlayOpen || dictationActive || attachMenuOpen || drawerOpen) {
        when {
            browserViewerOpen -> browserViewerOpen = false
            searchOpen -> searchOpen = false
            settingsOpen -> settingsOpen = false
            connectorsOpen -> connectorsOpen = false
            avatarPanelOpen -> avatarPanelOpen = false
            dictationActive -> voice.cancel()
            attachMenuOpen -> attachMenuOpen = false
            drawerOpen -> drawerOpen = false
            group != null -> selectedGroup = null
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2400)
            port.onDismissToast()
        }
    }

    NubiMuseTheme {
        Box(modifier = Modifier.fillMaxSize().background(MuseColors.Canvas)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (anyOverlayOpen) Modifier.semantics { hideFromAccessibility() } else Modifier),
            ) {
                MusePushDrawerHost(
                    isOpen = drawerOpen,
                    gesturesEnabled = !anyOverlayOpen && !imeOpen && !attachMenuOpen && !dictationActive,
                    onOpenChange = { drawerOpen = it },
                    activeTab = state.activeTab,
                    onSelectTab = ::selectTab,
                    groupAvailable = state.groupRoom != null,
                    inGroup = group != null,
                    onGroup = { drawerOpen = false; attachMenuOpen = false; openGroup() },
                    onOpenConnectors = {
                        attachMenuOpen = false
                        connectorsOpen = true
                    },
                    onOpenAvatarPanel = {
                        attachMenuOpen = false
                        avatarPanelOpen = true
                    },
                    onOpenSettings = {
                        attachMenuOpen = false
                        settingsOpen = true
                    },
                    onOpenSearch = {
                        attachMenuOpen = false
                        searchOpen = true
                    },
                ) { isWideDocked ->
                    if (group != null) {
                        androidx.compose.runtime.key(group.id) {
                            MuseGroupRoom(
                                room = group,
                                list = groupListState,
                                onBack = { selectedGroup = null },
                                onAction = { port.onGroupAction(group.id, group.revision, it) },
                            )
                        }
                    } else Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f)) {
                            when (state.activeTab) {
                                NubiTab.CHAT -> MuseChatScreen(
                                    focusedId = focusedId,
                                    messages = state.messages,
                                    isGenerating = state.isGenerating,
                                    dictation = dictation,
                                    draft = chatDraft,
                                    onDraftChange = { chatDraft = it },
                                    pendingAttachments = state.pendingAttachments,
                                    onRemoveAttachment = port::onRemoveAttachment,
                                    attachMenuOpen = attachMenuOpen,
                                    onAttachMenuOpenChange = { attachMenuOpen = it },
                                    listState = chatListState,
                                    lastTrackedMessageId = lastTrackedMessageId,
                                    onUpdateTrackedMessageId = { lastTrackedMessageId = it },
                                    inputsEnabled = !anyOverlayOpen && !drawerOpen,
                                    onSend = { text, files ->
                                        targetId = null
                                        port.onSendMessage(text, files)
                                    },
                                    onStop = { state.activeRequestId?.let(port::onStopGeneration) },
                                    onAttachmentPick = port::onAddAttachment,
                                    onStartDictation = {
                                        attachMenuOpen = false
                                        voice.start()
                                    },
                                    onCancelDictation = voice::cancel,
                                    onStopDictation = { voice.finish(send = false) },
                                    onEndAndSendDictation = { voice.finish(send = true) },
                                    onResolveApproval = port::onResolveMessageApproval,
                                    onBriefingPrimaryAction = port::onBriefingPrimaryAction,
                                    onBriefingSecondaryAction = port::onBriefingSecondaryAction,
                                )
                                NubiTab.NOTICES -> MuseNoticesTab(
                                    focusedId = focusedId,
                                    notices = state.notices,
                                    listState = noticesListState,
                                    onAskNotice = port::onAskFromNotice,
                                )
                                NubiTab.CALLS -> MuseCallsTab(
                                    focusedId = focusedId,
                                    calls = state.calls,
                                    autoRecordEnabled = state.callAutoRecordEnabled,
                                    modelReady = state.callModelReady,
                                    modelLabel = state.callModelLabel,
                                    listState = callsListState,
                                    onToggleAutoRecord = port::onToggleCallAutoRecord,
                                    onScanNow = port::onScanCallsNow,
                                    onAskCall = port::onAskFromCall,
                                    onDeleteCall = port::onDeleteCall,
                                )
                                NubiTab.GOALS -> MuseGoalsTab(
                                    focusedId = focusedId,
                                    goals = state.goals,
                                    listState = goalsListState,
                                    onToggleGoal = port::onToggleGoal,
                                    onCreateGoal = port::onCreateGoal,
                                    onDeleteGoal = port::onDeleteGoal,
                                )
                                NubiTab.LIBRARY -> MuseLibraryTab(
                                    artifacts = state.artifacts,
                                    listState = libraryListState,
                                    onAnalyzeArtifact = port::onAnalyzeArtifact,
                                    onDeleteArtifact = port::onDeleteArtifact,
                                    onJumpToSourceChat = { jump(NubiTab.CHAT, it) },
                                    previewArtifactId = previewId,
                                    onPreview = { previewId = it },
                                    mediaSelected = mediaSelected,
                                    onMediaSelected = { mediaSelected = it },
                                )
                            }

                            MuseFloatingHeader(
                                agentName = state.agentName,
                                isGenerating = state.isGenerating,
                                showDrawerButton = !isWideDocked,
                                isChatTab = state.activeTab == NubiTab.CHAT,
                                onOpenGroup = if (state.groupRoom != null) ({
                                    attachMenuOpen = false
                                    openGroup()
                                }) else null,
                                onOpenDrawer = { drawerOpen = true },
                                onAvatarClick = {
                                    attachMenuOpen = false
                                    avatarPanelOpen = true
                                },
                                onCallQuickClick = {
                                    attachMenuOpen = false
                                    selectTab(NubiTab.CALLS)
                                },
                                onConnectorClick = {
                                    attachMenuOpen = false
                                    connectorsOpen = true
                                },
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }

                        if (!isWideDocked && !imeOpen) {
                            MuseBottomNavBar(
                                activeTab = state.activeTab,
                                unreadNotices = unreadNotices,
                                onSelect = ::selectTab,
                            )
                        } else if (isWideDocked && !imeOpen) {
                            Spacer(Modifier.navigationBarsPadding())
                        }
                    }
                }
            }

            // Full-screen Muse Avatar 5-Tab Overlay
            AnimatedVisibility(
                visible = avatarPanelOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = sheetEnterEase)) { it / 8 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 8 },
            ) {
                MuseAvatarPanelOverlay(
                    state = state,
                    browserViewerOpen = browserViewerOpen,
                    onBrowserViewerOpenChange = { browserViewerOpen = it },
                    onClose = {
                        browserViewerOpen = false
                        avatarPanelOpen = false
                    },
                    onShareProfile = port::onShareAgentProfile,
                    onUpdatePersona = port::onUpdateAgentPersona,
                    onToggleScheduledTask = port::onToggleScheduledTask,
                    onRunScheduledTaskNow = {
                        avatarPanelOpen = false
                        port.onRunScheduledTaskNow(it)
                    },
                    onToggleBrowserControl = {
                        browserCommand(if (it) NubiBrowserCommand.TAKE_CONTROL else NubiBrowserCommand.RETURN_CONTROL)
                    },
                    onReloadBrowser = { browserCommand(NubiBrowserCommand.RELOAD) },
                    onToggleBrowserAutomationPause = {
                        val running = state.browserSession.automationState == NubiBrowserAutomationState.RUNNING
                        browserCommand(if (running) NubiBrowserCommand.PAUSE else NubiBrowserCommand.RESUME)
                    },
                    onCopyBrowserUrl = { browserCommand(NubiBrowserCommand.COPY_URL) },
                    browserContent = browserContent,
                )
            }

            // Connectors / School Integration Overlay
            AnimatedVisibility(
                visible = connectorsOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = sheetEnterEase)) { it / 8 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 8 },
            ) {
                MuseConnectorsOverlay(
                    connectors = state.connectors,
                    onToggle = port::onToggleConnector,
                    onLogin = port::onLoginConnector,
                    onClose = { connectorsOpen = false },
                )
            }

            // Dedicated Settings / Security Overlay (separate from Connectors)
            AnimatedVisibility(
                visible = settingsOpen,
                enter = fadeIn(tween(220)) + slideInVertically(tween(320, easing = sheetEnterEase)) { it / 8 },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(240)) { it / 8 },
            ) {
                MuseSettingsOverlay(
                    settings = state.settings,
                    onUpdateSettings = port::onUpdateSettings,
                    onOpenConnectors = {
                        settingsOpen = false
                        connectorsOpen = true
                    },
                    onClose = { settingsOpen = false },
                )
            }

            // Dedicated Unified Search Overlay
            AnimatedVisibility(
                visible = searchOpen,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(140)),
            ) {
                MuseSearchOverlay(
                    state = state,
                    onJumpToTab = ::jump,
                    onClose = { searchOpen = false },
                )
            }

            // Subtle floating Muse-style status pill toast
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 112.dp, start = 24.dp, end = 24.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MuseColors.Popover)
                        .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        color = MuseColors.TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}
