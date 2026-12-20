package ai.decisionos.nubi.ui.compose

import androidx.compose.runtime.Immutable

enum class NubiTab(val label: String) {
    CHAT("기본 채팅"),
    NOTICES("공지 · 일정"),
    CALLS("통화 기록"),
    GOALS("목표"),
    LIBRARY("보관함"),
}

enum class NubiMessageRole {
    USER,
    ASSISTANT,
    SYSTEM,
}

enum class NubiMessageStatus {
    SENDING,
    STREAMING,
    DONE,
    FAILED,
    APPROVAL_REQUIRED,
}

enum class NubiBrowserAutomationState(val label: String) {
    IDLE("대기 중"),
    RUNNING("누비 자동 탐색 중"),
    PAUSED_BY_USER("일시정지 · 직접 제어"),
}

enum class NubiBriefingTone {
    NEUTRAL,
    DANGER,
    READY,
    INFO,
}

@Immutable
data class NubiBriefingLine(
    val category: String,
    val headline: String,
    val detail: String = "",
    val tone: NubiBriefingTone = NubiBriefingTone.NEUTRAL,
)

@Immutable
data class NubiMorningBriefingCard(
    val id: String,
    val title: String,
    val dateLabel: String,
    val sourceChecks: List<String> = emptyList(),
    val lines: List<NubiBriefingLine>,
    val primaryActionLabel: String = "오늘 알림 켜기",
    val primaryDoneLabel: String = "오늘 알림 켬",
    val secondaryActionLabel: String = "공지 보기",
    val primaryCompleted: Boolean = false,
    val confirmationNote: String? = null,
)

@Immutable
data class NubiApprovalAction(
    val approvalId: String,
    val summary: String,
    val approveLabel: String = "승인하고 실행",
    val rejectLabel: String = "거절",
    val resolved: String? = null,
)

@Immutable
data class NubiChatMessage(
    val id: String,
    val role: NubiMessageRole,
    val text: String,
    val timestamp: String = "",
    val badge: String? = null,
    val requestId: String? = null,
    val status: NubiMessageStatus = NubiMessageStatus.DONE,
    val attachments: List<String> = emptyList(),
    val approvalAction: NubiApprovalAction? = null,
    val briefingCard: NubiMorningBriefingCard? = null,
    val calendarCard: NubiCalendarCard? = null,
)

@Immutable
data class NubiPendingAttachment(
    val id: String,
    val kind: String,
    val label: String,
)

@Immutable
data class NubiNoticeItem(
    val id: String,
    val source: String,
    val title: String,
    val summary: String,
    val deadline: String,
    val unread: Boolean = true,
)

@Immutable
data class NubiCallRecordItem(
    val id: String,
    val contact: String,
    val dateLabel: String,
    val durationLabel: String,
    val statusLabel: String,
    val transcript: String,
)

@Immutable
data class NubiGoalItem(
    val id: String,
    val title: String,
    val detail: String,
    val completed: Boolean = false,
)

@Immutable
data class NubiArtifactItem(
    val id: String,
    val name: String,
    val kind: String,
    val previewText: String = "",
    val sourceMessageId: String? = null,
    val isMedia: Boolean = false,
)

@Immutable
data class NubiActivityItem(
    val id: String,
    val section: String,
    val title: String,
    val subtitle: String,
    val timeLabel: String,
    val isBrowser: Boolean = false,
)

@Immutable
data class NubiApprovalItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val policyLabel: String,
)

@Immutable
data class NubiScheduledTaskItem(
    val id: String,
    val title: String,
    val nextRunLabel: String,
    val cadenceLabel: String,
    val description: String = "",
    val enabled: Boolean = true,
    val isReminder: Boolean = false,
)

@Immutable
data class NubiConnectorItem(
    val id: String,
    val name: String,
    val subtitle: String,
    val connected: Boolean,
    val syncEnabled: Boolean = connected,
)

@Immutable
data class NubiBrowserSession(
    val sessionId: String = "",
    val tabSlot: String = "slot-0",
    val taskId: String = "",
    val accountLabel: String = "",
    val url: String = "",
    val pageTitle: String = "",
    val automationState: NubiBrowserAutomationState = NubiBrowserAutomationState.IDLE,
    val userControlling: Boolean = false,
)

enum class NubiBrowserCommand { TAKE_CONTROL, RETURN_CONTROL, RELOAD, PAUSE, RESUME, COPY_URL }

fun NubiBrowserSession.accepts(target: NubiBrowserSession): Boolean =
    sessionId.isNotBlank() && tabSlot.isNotBlank() && this == target

enum class NubiDictationPhase {
    IDLE,
    LISTENING,
    FINISHING,
    READY,
}

@Immutable
data class NubiDictationState(
    val phase: NubiDictationPhase = NubiDictationPhase.IDLE,
    val elapsedSeconds: Long = 0L,
    val streamingText: String = "",
    val waveformBars: List<Float> = emptyList(),
    val sendWhenReady: Boolean = false,
    val error: String? = null,
)

@Immutable
data class NubiSettingsState(
    val accountEmail: String = "",
    val approvalBeforeExternalWrite: Boolean = true,
    val keepLocalOnlyPrivacy: Boolean = true,
    val appVersion: String = "",
    val uiVersion: String = BuildConfig.UI_VERSION,
    val serverVersion: String = "미연결",
)

/**
 * Pure UI state snapshot — zero backend/sandbox hardcoded defaults.
 * Production adapters supply real data; sandbox supplies mock fixtures in MainActivity.
 */
@Immutable
data class NubiUiState(
    val agentName: String = "누비",
    val agentStatusText: String = "연결 확인 중",
    val activeTab: NubiTab = NubiTab.CHAT,
    val isGenerating: Boolean = false,
    val activeRequestId: String? = null,
    val messages: List<NubiChatMessage> = emptyList(),
    val pendingAttachments: List<NubiPendingAttachment> = emptyList(),
    val notices: List<NubiNoticeItem> = emptyList(),
    val calls: List<NubiCallRecordItem> = emptyList(),
    val callAutoRecordEnabled: Boolean = false,
    val callModelReady: Boolean = false,
    val callModelLabel: String = "온디바이스 모델 확인 중",
    val goals: List<NubiGoalItem> = emptyList(),
    val artifacts: List<NubiArtifactItem> = emptyList(),
    val activities: List<NubiActivityItem> = emptyList(),
    val approvals: List<NubiApprovalItem> = emptyList(),
    val scheduledTasks: List<NubiScheduledTaskItem> = emptyList(),
    val connectors: List<NubiConnectorItem> = emptyList(),
    val soulSummary: String = "",
    val soulUpdatedDate: String = "",
    val memorySummary: String = "",
    val memoryUpdatedDate: String = "",
    val browserSession: NubiBrowserSession = NubiBrowserSession(),
    val settings: NubiSettingsState = NubiSettingsState(),
    val toastMessage: String? = null,
    val composerEvent: NubiComposerEvent? = null,
    val groupRoom: NubiGroupRoom? = null,
)

/**
 * Outbound user intents from `:nubi-ui-compose`.
 * Real app binds this to backend/GeckoView/Sherpa-ONNX/Graph; sandbox binds to FakeNubiUiPort.
 */
interface NubiUiPort {
    /** The adapter owns the group draft and clears only an accepted send. Never route via onSendMessage. */
    fun onGroupAction(roomId: String, revision: Long, action: GroupIntent) {}
    fun onSelectTab(tab: NubiTab)

    /** Returns true only when accepted into the send queue (composer clears draft only on true). */
    fun onSendMessage(text: String, attachments: List<NubiPendingAttachment> = emptyList()): Boolean
    fun onStopGeneration(requestId: String)
    fun onAddAttachment(kind: String)
    fun onRemoveAttachment(attachmentId: String)
    fun onResolveMessageApproval(approvalId: String, approved: Boolean)
    fun onBriefingPrimaryAction(briefingId: String) {}
    fun onBriefingSecondaryAction(briefingId: String) {}

    val dictation: NubiDictationController

    fun onAskFromNotice(notice: NubiNoticeItem)
    fun onAskFromCall(call: NubiCallRecordItem)
    fun onDeleteCall(callId: String)
    fun onToggleCallAutoRecord(enabled: Boolean)
    fun onScanCallsNow()

    fun onToggleGoal(goalId: String)
    fun onCreateGoal(title: String, detail: String)
    fun onDeleteGoal(goalId: String)

    fun onAnalyzeArtifact(artifact: NubiArtifactItem)
    fun onDeleteArtifact(artifactId: String)

    fun onLoginConnector(id: String) = onToggleConnector(id, true)
    fun onToggleConnector(connectorId: String, enabled: Boolean)
    fun onUpdateSettings(approvalBeforeExternalWrite: Boolean, keepLocalOnlyPrivacy: Boolean)

    fun onShareAgentProfile(copyOnly: Boolean)
    fun onUpdateAgentPersona(name: String, soul: String, memory: String)
    fun onToggleScheduledTask(taskId: String, enabled: Boolean)
    fun onRunScheduledTaskNow(taskId: String)

    /** Compare the complete displayed snapshot with the current target before acting. */
    fun onBrowserCommand(target: NubiBrowserSession, command: NubiBrowserCommand)

    fun onNotify(message: String)
    fun onDismissToast()
}


/** Async hosts clear only the submitted revision. Shares are drafts, never auto-sends. */
data class NubiComposerEvent(val id: String, val text: String, val receivedShare: Boolean = false)
