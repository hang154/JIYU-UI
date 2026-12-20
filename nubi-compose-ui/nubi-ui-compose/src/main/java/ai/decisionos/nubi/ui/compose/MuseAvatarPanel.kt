package ai.decisionos.nubi.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class AvatarPanelTab {
    ACTIVITY,
    APPROVALS,
    BROWSER,
    SCHEDULED,
    MEMORY,
}

private enum class PersonaEditMode {
    NONE,
    ALL,
    SOUL,
    MEMORY,
}

/**
 * Full-screen Muse Avatar 5-Tab Status Panel (`avatar.png` · `panel2.png` · `browser-ready.png` · `scheduled.png` · `panel5.png`).
 * Wrapped in `MuseModalSurface` so touches/focus/IME NEVER pass through to screens underneath.
 * Every action (Share, Edit, Soul, Memory, Scheduled Detail, Browser More, Browser Control) is live-wired.
 */
@Composable
fun MuseAvatarPanelOverlay(
    state: NubiUiState,
    browserViewerOpen: Boolean,
    onBrowserViewerOpenChange: (Boolean) -> Unit,
    onClose: () -> Unit,
    onShareProfile: (copyOnly: Boolean) -> Unit,
    onUpdatePersona: (name: String, soul: String, memory: String) -> Unit,
    onToggleScheduledTask: (String, Boolean) -> Unit,
    onRunScheduledTaskNow: (String) -> Unit,
    onToggleBrowserControl: (Boolean) -> Unit,
    onReloadBrowser: () -> Unit,
    onToggleBrowserAutomationPause: () -> Unit,
    onCopyBrowserUrl: () -> Unit,
    browserContent: (@Composable (NubiBrowserSession) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(AvatarPanelTab.ACTIVITY) }
    var shareSheetOpen by remember { mutableStateOf(false) }
    var editMode by rememberSaveable { mutableStateOf(PersonaEditMode.NONE) }
    var selectedScheduleId by rememberSaveable { mutableStateOf<String?>(null) }

    MuseModalSurface(
        modifier = modifier,
        backgroundColor = MuseColors.Canvas,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .size(44.dp)
                        .musePressable(0.90f, description = "아바타 패널 닫기", onClick = onClose)
                        .clip(CircleShape)
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Close, contentDescription = "닫기", tint = MuseColors.TextPrimary, modifier = Modifier.size(22.dp))
                }

                Column(
                    modifier = Modifier.align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Image(
                            painter = painterResource(
                                if (state.isGenerating) R.drawable.nubi_avatar_working else R.drawable.nubi_avatar_idle
                            ),
                            contentDescription = state.agentName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(CircleShape)
                                .border(1.dp, MuseColors.GlassBorder, CircleShape),
                        )
                        Box(
                            modifier = Modifier
                                .offset(x = 2.dp, y = 2.dp)
                                .size(28.dp)
                                .musePressable(0.90f, description = "에이전트 프로필 수정") {
                                    editMode = PersonaEditMode.ALL
                                }
                                .clip(CircleShape)
                                .background(MuseColors.Chip)
                                .border(1.dp, MuseColors.GlassBorder, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(MuseIcons.Edit, contentDescription = "수정", tint = MuseColors.TextPrimary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.agentName,
                        color = MuseColors.TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (state.isGenerating) "작업 실행 중" else state.agentStatusText,
                        color = MuseColors.TextSecondary,
                        fontSize = 14.sp,
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(44.dp)
                        .musePressable(0.90f, description = "프로필 공유") { shareSheetOpen = true }
                        .clip(CircleShape)
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Share, contentDescription = "공유", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(MuseColors.Surface)
                    .border(1.dp, MuseColors.Hairline, RoundedCornerShape(26.dp))
                    .padding(4.dp),
            ) {
                AvatarPanelTab.entries.forEach { tab ->
                    val on = tab == selectedTab
                    val (icon, desc) = when (tab) {
                        AvatarPanelTab.ACTIVITY -> MuseIcons.ListBullet to "활동"
                        AvatarPanelTab.APPROVALS -> MuseIcons.ShieldCheck to "승인 내역"
                        AvatarPanelTab.BROWSER -> MuseIcons.Desktop to "브라우저"
                        AvatarPanelTab.SCHEDULED -> MuseIcons.Clock to "예약"
                        AvatarPanelTab.MEMORY -> MuseIcons.Fingerprint to "소울 및 메모리"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .musePressable(0.94f, description = desc) { selectedTab = tab }
                            .clip(RoundedCornerShape(21.dp))
                            .background(if (on) MuseColors.ActiveSegment else Color.Transparent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = desc,
                            tint = if (on) MuseColors.TextPrimary else MuseColors.TextSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (selectedTab) {
                AvatarPanelTab.ACTIVITY -> ActivityTabContent(state.activities)
                AvatarPanelTab.APPROVALS -> ApprovalsTabContent(state.approvals)
                AvatarPanelTab.BROWSER -> BrowserTabContent(
                    session = state.browserSession,
                    onOpenBrowser = { onBrowserViewerOpenChange(true) },
                )
                AvatarPanelTab.SCHEDULED -> ScheduledTabContent(
                    tasks = state.scheduledTasks,
                    onOpenTask = { selectedScheduleId = it.id },
                )
                AvatarPanelTab.MEMORY -> MemoryTabContent(
                    agentName = state.agentName,
                    soul = state.soulSummary,
                    soulDate = state.soulUpdatedDate,
                    memory = state.memorySummary,
                    memoryDate = state.memoryUpdatedDate,
                    onEditAll = { editMode = PersonaEditMode.ALL },
                    onEditSoul = { editMode = PersonaEditMode.SOUL },
                    onEditMemory = { editMode = PersonaEditMode.MEMORY },
                )
            }
        }

        // Full-screen In-App Browser Viewer Overlay
        AnimatedVisibility(
            visible = browserViewerOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            MuseBrowserViewerOverlay(
                session = state.browserSession,
                onClose = { onBrowserViewerOpenChange(false) },
                onToggleControl = onToggleBrowserControl,
                onReload = onReloadBrowser,
                onToggleAutomationPause = onToggleBrowserAutomationPause,
                onCopyUrl = onCopyBrowserUrl,
                browserContent = browserContent,
            )
        }

        // Share Sheet
        if (shareSheetOpen) {
            MuseInlineModalCard(
                title = "${state.agentName} 프로필 공유",
                onDismiss = { shareSheetOpen = false },
            ) {
                Text(
                    text = "${state.agentName} · ${state.soulSummary.ifBlank { "개인 AI 에이전트" }}",
                    color = MuseColors.TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musePressable(0.95f, description = "요약 복사") {
                                shareSheetOpen = false
                                onShareProfile(true)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.SurfaceElevated)
                            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("요약 복사", color = MuseColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musePressable(0.95f, description = "시스템 공유") {
                                shareSheetOpen = false
                                onShareProfile(false)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.AccentBlue)
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("외부로 공유", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Persona / Soul / Memory Editor Sheet
        if (editMode != PersonaEditMode.NONE) {
            PersonaEditorModal(
                mode = editMode,
                initialName = state.agentName,
                initialSoul = state.soulSummary,
                initialMemory = state.memorySummary,
                onDismiss = { editMode = PersonaEditMode.NONE },
                onSave = { name, soul, memory ->
                    onUpdatePersona(name, soul, memory)
                    editMode = PersonaEditMode.NONE
                },
            )
        }

        // Scheduled Task Detail Sheet
        val selectedSchedule = state.scheduledTasks.firstOrNull { it.id == selectedScheduleId }
        if (selectedSchedule != null) {
            MuseInlineModalCard(
                title = selectedSchedule.title,
                onDismiss = { selectedScheduleId = null },
            ) {
                Text(
                    text = "${selectedSchedule.nextRunLabel} · ${selectedSchedule.cadenceLabel}",
                    color = MuseColors.AccentBlue,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                if (selectedSchedule.description.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = selectedSchedule.description,
                        color = MuseColors.TextSecondary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("자동 실행 활성화", color = MuseColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = selectedSchedule.enabled,
                        onCheckedChange = { onToggleScheduledTask(selectedSchedule.id, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MuseColors.AccentBlue,
                        ),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .musePressable(0.96f, description = "지금 바로 실행") {
                            onRunScheduledTaskNow(selectedSchedule.id)
                            selectedScheduleId = null
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(MuseColors.AccentBlue)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("지금 바로 실행", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun ActivityTabContent(items: List<NubiActivityItem>) {
    val grouped = items.groupBy { it.section }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (items.isEmpty()) {
            item {
                Text("아직 기록된 활동이 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
        }
        grouped.forEach { (section, list) ->
            item {
                Text(
                    text = section,
                    color = MuseColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(list, key = { it.id }) { act ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(if (act.isBrowser) RoundedCornerShape(12.dp) else CircleShape)
                            .background(if (act.isBrowser) Color(0xFF1D4ED8) else MuseColors.Chip),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (act.isBrowser) MuseIcons.Globe else MuseIcons.SparklesFilled,
                            contentDescription = null,
                            tint = if (act.isBrowser) Color.White else MuseColors.TextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(act.title, color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(2.dp))
                        Text(act.subtitle, color = MuseColors.TextSecondary, fontSize = 13.5.sp, lineHeight = 19.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(act.timeLabel, color = MuseColors.TextMuted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ApprovalsTabContent(items: List<NubiApprovalItem>) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text("승인 내역", color = MuseColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        if (items.isEmpty()) {
            item {
                Text("저장된 승인 내역이 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
        }
        items(items, key = { it.id }) { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Globe, contentDescription = null, tint = Color(0xFF111111), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(item.subtitle, color = MuseColors.TextSecondary, fontSize = 13.5.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(item.policyLabel, color = MuseColors.TextMuted, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun BrowserTabContent(
    session: NubiBrowserSession,
    onOpenBrowser: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(MuseColors.Surface)
                .border(1.dp, MuseColors.Hairline, RoundedCornerShape(22.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(MuseIcons.Desktop, contentDescription = null, tint = MuseColors.AccentBlue, modifier = Modifier.size(34.dp))
            Spacer(Modifier.height(10.dp))
            Text(
                text = session.pageTitle.ifBlank { "누비 내장 브라우저" },
                color = MuseColors.TextPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = session.url.ifBlank { "열린 세션 없음" },
                color = MuseColors.TextSecondary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(label = session.tabSlot.ifBlank { "slot-0" }, accent = false)
                StatusChip(
                    label = if (session.userControlling) "사용자 직접 제어" else session.automationState.label,
                    accent = session.automationState == NubiBrowserAutomationState.RUNNING,
                )
            }
            if (session.accountLabel.isNotBlank() || session.taskId.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = listOfNotNull(
                        session.accountLabel.takeIf { it.isNotBlank() },
                        session.taskId.takeIf { it.isNotBlank() }?.let { "작업 $it" },
                    ).joinToString(" · "),
                    color = MuseColors.TextMuted,
                    fontSize = 12.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .musePressable(0.96f, description = "브라우저 열기", onClick = onOpenBrowser)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuseColors.AccentBlue)
                    .padding(vertical = 13.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("브라우저 열기", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun StatusChip(label: String, accent: Boolean) {
    Text(
        text = label,
        color = if (accent) MuseColors.Link else MuseColors.TextSecondary,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (accent) MuseColors.InfoSurface else MuseColors.Chip)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    )
}

@Composable
private fun ScheduledTabContent(
    tasks: List<NubiScheduledTaskItem>,
    onOpenTask: (NubiScheduledTaskItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (tasks.isEmpty()) {
            item {
                Text("등록된 예약 작업이 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
        }
        items(tasks, key = { it.id }) { task ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .musePressable(0.98f, description = "${task.title} 상세 보기") { onOpenTask(task) }
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (task.enabled) Color.Transparent else MuseColors.Hairline)
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(if (task.isReminder) CircleShape else RoundedCornerShape(12.dp))
                        .background(if (task.enabled) Color.White else MuseColors.Chip),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (task.isReminder) MuseIcons.BellOutline else MuseIcons.Calendar,
                        contentDescription = null,
                        tint = if (task.enabled) Color(0xFF111111) else MuseColors.TextSecondary,
                        modifier = Modifier.size(21.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        color = if (task.enabled) MuseColors.TextPrimary else MuseColors.TextSecondary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (task.enabled) task.nextRunLabel else "일시 중지됨 · ${task.nextRunLabel}",
                        color = MuseColors.TextSecondary,
                        fontSize = 13.5.sp,
                    )
                    Text(task.cadenceLabel, color = MuseColors.TextMuted, fontSize = 12.sp)
                }
                Icon(MuseIcons.ChevronRight, contentDescription = null, tint = MuseColors.TextMuted, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun MemoryTabContent(
    agentName: String,
    soul: String,
    soulDate: String,
    memory: String,
    memoryDate: String,
    onEditAll: () -> Unit,
    onEditSoul: () -> Unit,
    onEditMemory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(agentName, color = MuseColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .musePressable(0.97f, description = "소울 및 메모리 수정", onClick = onEditAll)
                .clip(RoundedCornerShape(16.dp))
                .background(MuseColors.SurfaceElevated)
                .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(16.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(MuseIcons.Edit, contentDescription = null, tint = MuseColors.TextPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("수정", color = MuseColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(224.dp)
                    .musePressable(0.97f, description = "소울 편집", onClick = onEditSoul)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF7B6258), Color(0xFF4F464B), Color(0xFF5D4641))
                        )
                    )
                    .padding(16.dp),
            ) {
                Column(modifier = Modifier.align(Alignment.TopStart)) {
                    Text("소울", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = soul.ifBlank { "탭하여 에이전트 역할과 성격을 설정하세요." },
                        color = Color(0xD9FFFFFF),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(soulDate.ifBlank { "미기록" }, color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    Icon(MuseIcons.Heart, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(224.dp)
                    .musePressable(0.97f, description = "메모리 편집", onClick = onEditMemory)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(0xFF3E1899), Color(0xFF28125D), Color(0xFF5D13A6))
                        )
                    )
                    .padding(16.dp),
            ) {
                Column(modifier = Modifier.align(Alignment.TopStart)) {
                    Text("메모리", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = memory.ifBlank { "탭하여 기억할 학사·생활 맥락을 추가하세요." },
                        color = Color(0xD9FFFFFF),
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp,
                    )
                }
                Row(
                    modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(memoryDate.ifBlank { "미기록" }, color = Color(0xCCFFFFFF), fontSize = 12.sp)
                    Icon(MuseIcons.Cloud, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/**
 * Full-screen In-App Browser Viewer (`browser-ready.png` parity) wrapped in `MuseModalSurface`.
 * Supports injecting real GeckoView via `browserContent` slot; clearly separates closing the
 * viewer (keeps background session alive) from pausing automation or taking direct user control.
 */
@Composable
fun MuseBrowserViewerOverlay(
    session: NubiBrowserSession,
    onClose: () -> Unit,
    onToggleControl: (Boolean) -> Unit,
    onReload: () -> Unit,
    onToggleAutomationPause: () -> Unit,
    onCopyUrl: () -> Unit,
    browserContent: (@Composable (NubiBrowserSession) -> Unit)? = null,
) {
    var moreMenuOpen by remember(session.sessionId, session.tabSlot, session.taskId) { mutableStateOf(false) }
    BackHandler(enabled = moreMenuOpen) { moreMenuOpen = false }

    MuseModalSurface(
        backgroundColor = MuseColors.Canvas,
    ) {
        if (browserContent != null) {
            Box(modifier = Modifier.fillMaxSize()) {
                browserContent(session)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.nubi_avatar_idle),
                    contentDescription = "누비 브라우저",
                    modifier = Modifier.size(104.dp).clip(CircleShape),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = session.pageTitle.ifBlank { "NUBI Browser Slot" },
                    color = MuseColors.TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = session.url.ifBlank { "연결된 페이지 없음" },
                    color = MuseColors.TextSecondary,
                    fontSize = 13.5.sp,
                )
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MuseColors.Surface)
                        .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "슬롯: ${session.tabSlot.ifBlank { "slot-0" }} · 세션: ${session.sessionId.ifBlank { "미할당" }}",
                        color = MuseColors.Body,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "계정: ${session.accountLabel.ifBlank { "로그인 필요" }} · 작업 ID: ${session.taskId.ifBlank { "없음" }}",
                        color = MuseColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                    Text(
                        text = "자동 조작 상태: ${if (session.userControlling) "일시정지(사용자 직접 제어 중)" else session.automationState.label}",
                        color = if (session.userControlling) MuseColors.Link else MuseColors.AccentGreen,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "실앱 통합 시 이 영역에 GeckoView가 직접 연결됩니다. 상단 × 는 뷰어만 닫고 백그라운드 세션을 유지합니다.",
                    color = MuseColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
        }

        // Top floating browser controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .musePressable(0.90f, description = "브라우저 뷰어 닫기", onClick = onClose)
                    .clip(CircleShape)
                    .background(MuseColors.Popover),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MuseIcons.Close, contentDescription = "닫기", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(MuseColors.Popover)
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) {
                Text("앱 내 브라우저", color = MuseColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .musePressable(0.90f, description = "브라우저 더보기") { moreMenuOpen = !moreMenuOpen }
                    .clip(CircleShape)
                    .background(MuseColors.Popover),
                contentAlignment = Alignment.Center,
            ) {
                Icon(MuseIcons.MoreHoriz, contentDescription = "더보기", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
            }
        }

        // Browser More menu
        if (moreMenuOpen) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp)
                    .width(210.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MuseColors.Popover)
                    .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(18.dp))
                    .padding(vertical = 6.dp),
            ) {
                BrowserMenuRow("페이지 새로고침") {
                    moreMenuOpen = false
                    onReload()
                }
                BrowserMenuRow("현재 URL 복사") {
                    moreMenuOpen = false
                    onCopyUrl()
                }
                BrowserMenuRow(
                    if (session.automationState == NubiBrowserAutomationState.RUNNING) "자동 조작 일시정지"
                    else "자동 조작 재개"
                ) {
                    moreMenuOpen = false
                    onToggleAutomationPause()
                }
            }
        }

        // Bottom Muse direct-control / hand-back bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MuseColors.Popover)
                .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(28.dp))
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MuseColors.Chip),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Person, contentDescription = null, tint = MuseColors.TextPrimary, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (session.userControlling) "내가 직접 관리" else "누비가 브라우저 제어 중",
                    color = MuseColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Box(
                modifier = Modifier
                    .musePressable(0.94f, description = if (session.userControlling) "다시 넘기기" else "직접 제어") {
                        onToggleControl(!session.userControlling)
                    }
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuseColors.AccentBlue)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text(
                    text = if (session.userControlling) "다시 넘기기" else "직접 제어",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun BrowserMenuRow(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .musePressable(0.97f, description = label, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(label, color = MuseColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun PersonaEditorModal(
    mode: PersonaEditMode,
    initialName: String,
    initialSoul: String,
    initialMemory: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by rememberSaveable(initialName) { mutableStateOf(initialName) }
    var soul by rememberSaveable(initialSoul) { mutableStateOf(initialSoul) }
    var memory by rememberSaveable(initialMemory) { mutableStateOf(initialMemory) }

    val title = when (mode) {
        PersonaEditMode.SOUL -> "소울 수정"
        PersonaEditMode.MEMORY -> "메모리 수정"
        else -> "에이전트 프로필 수정"
    }

    MuseInlineModalCard(title = title, onDismiss = onDismiss) {
        if (mode == PersonaEditMode.ALL) {
            ModalFieldLabel("이름")
            ModalTextBox(value = name, onValueChange = { name = it }, singleLine = true)
            Spacer(Modifier.height(12.dp))
        }
        if (mode == PersonaEditMode.ALL || mode == PersonaEditMode.SOUL) {
            ModalFieldLabel("소울 (역할 · 말투)")
            ModalTextBox(value = soul, onValueChange = { soul = it }, singleLine = false)
            Spacer(Modifier.height(12.dp))
        }
        if (mode == PersonaEditMode.ALL || mode == PersonaEditMode.MEMORY) {
            ModalFieldLabel("메모리 (지속 기억)")
            ModalTextBox(value = memory, onValueChange = { memory = it }, singleLine = false)
            Spacer(Modifier.height(14.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .musePressable(0.96f, description = "취소", onClick = onDismiss)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MuseColors.SurfaceElevated)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("취소", color = MuseColors.TextSecondary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .musePressable(0.96f, description = "저장") {
                        onSave(name.trim().ifBlank { initialName }, soul.trim(), memory.trim())
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(MuseColors.AccentBlue)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("저장", color = Color.White, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
internal fun MuseInlineModalCard(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    // A separate window also covers the rail, header, bottom tabs and their accessibility tree.
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(MuseColors.Input)
                    .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(24.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = title,
                        color = MuseColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(end = 12.dp),
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .musePressable(0.90f, description = "닫기", onClick = onDismiss)
                            .clip(CircleShape)
                            .background(MuseColors.SurfaceElevated),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MuseIcons.Close, contentDescription = "닫기", tint = MuseColors.TextPrimary, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = MuseColors.Hairline)
                Spacer(Modifier.height(14.dp))
                content()
            }
        }
    }
}

@Composable
internal fun ModalFieldLabel(text: String) {
    Text(
        text = text,
        color = MuseColors.TextSecondary,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(bottom = 6.dp),
    )
}

@Composable
internal fun ModalTextBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String = "",
    singleLine: Boolean = false,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MuseColors.Inset)
            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty() && placeholder.isNotEmpty()) {
            Text(placeholder, color = MuseColors.TextMuted, fontSize = 14.5.sp)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 4,
            textStyle = TextStyle(color = MuseColors.TextPrimary, fontSize = 14.5.sp, lineHeight = 20.sp),
            cursorBrush = SolidColor(MuseColors.AccentBlue),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
