package ai.decisionos.nubi.ui.compose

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MuseNoticesTab(
    focusedId: String?,
    notices: List<NubiNoticeItem>,
    listState: LazyListState,
    onAskNotice: (NubiNoticeItem) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(MuseColors.Canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 154.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "공지 · 일정",
                color = MuseColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            Text(
                text = "연동된 학사·메일 채널에서 수집한 최신 소식",
                color = MuseColors.TextSecondary,
                fontSize = 13.5.sp,
            )
        }
        if (notices.isEmpty()) {
            item {
                Text("표시할 공지가 아직 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
        }
        items(items = notices, key = { it.id }) { notice ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusedId == notice.id) Modifier.border(2.dp, MuseColors.AccentBlue, RoundedCornerShape(20.dp)) else Modifier)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuseColors.Surface)
                    .border(1.dp, MuseColors.Hairline, RoundedCornerShape(20.dp))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = notice.source,
                        color = MuseColors.Link,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = notice.deadline,
                        color = if (notice.unread) MuseColors.Warning else MuseColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = notice.title,
                    color = MuseColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 22.sp,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = notice.summary,
                    color = MuseColors.TextSecondary,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .musePressable(0.95f, description = "${notice.title} 누비에게 맡기기") {
                            onAskNotice(notice)
                        }
                        .clip(RoundedCornerShape(14.dp))
                        .background(MuseColors.InfoSurface)
                        .border(1.dp, Color(0x330A84FF), RoundedCornerShape(14.dp))
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(MuseIcons.SparklesOutline, contentDescription = null, tint = MuseColors.Link, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "누비에게 정리·일정 맡기기",
                        color = MuseColors.Link,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun MuseCallsTab(
    focusedId: String?,
    calls: List<NubiCallRecordItem>,
    autoRecordEnabled: Boolean,
    modelReady: Boolean,
    modelLabel: String,
    listState: LazyListState,
    onToggleAutoRecord: (Boolean) -> Unit,
    onScanNow: () -> Unit,
    onAskCall: (NubiCallRecordItem) -> Unit,
    onDeleteCall: (String) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().background(MuseColors.Canvas),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 154.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                text = "통화 기록",
                color = MuseColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuseColors.Surface)
                    .border(1.dp, MuseColors.Hairline, RoundedCornerShape(20.dp))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "온디바이스 통화 자동 전사",
                            color = MuseColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = "기기 안에서 오프라인으로 즉시 받아 적기",
                            color = MuseColors.TextSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                    Switch(
                        checked = autoRecordEnabled,
                        onCheckedChange = onToggleAutoRecord,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MuseColors.AccentBlue,
                            uncheckedThumbColor = MuseColors.TextSecondary,
                            uncheckedTrackColor = MuseColors.Chip,
                        ),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (modelReady) MuseColors.ReadySurface else MuseColors.WarningSurface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = modelLabel,
                            color = if (modelReady) MuseColors.AccentGreen else MuseColors.Warning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .musePressable(0.95f, description = "통화 녹음 지금 스캔", onClick = onScanNow)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.SurfaceElevated)
                            .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(MuseIcons.Refresh, contentDescription = null, tint = MuseColors.TextPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("지금 스캔", color = MuseColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        if (calls.isEmpty()) {
            item {
                Text("전사된 통화 기록이 아직 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            }
        }

        items(items = calls, key = { it.id }) { call ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (focusedId == call.id) Modifier.border(2.dp, MuseColors.AccentBlue, RoundedCornerShape(20.dp)) else Modifier)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MuseColors.Surface)
                    .border(1.dp, MuseColors.Hairline, RoundedCornerShape(20.dp))
                    .padding(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(call.contact, color = MuseColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text("${call.dateLabel} · ${call.durationLabel}", color = MuseColors.TextSecondary, fontSize = 12.sp)
                    }
                    Text(
                        text = call.statusLabel,
                        color = MuseColors.AccentGreen,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = call.transcript,
                    color = MuseColors.Body,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MuseColors.Inset)
                        .border(0.75.dp, MuseColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(12.dp),
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier
                            .musePressable(0.95f, description = "${call.contact} 통화 요약 맡기기") {
                                onAskCall(call)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.AccentBlue)
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(MuseIcons.SparklesOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("누비에게 요약 · 일정 맡기기", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }

                    Box(
                        modifier = Modifier
                            .musePressable(0.92f, description = "통화 기록 삭제") { onDeleteCall(call.id) }
                            .clip(RoundedCornerShape(12.dp))
                            .background(MuseColors.SurfaceElevated)
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                    ) {
                        Text("삭제", color = MuseColors.TextSecondary, fontSize = 12.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun MuseGoalsTab(
    focusedId: String?,
    goals: List<NubiGoalItem>,
    listState: LazyListState,
    onToggleGoal: (String) -> Unit,
    onCreateGoal: (title: String, detail: String) -> Unit,
    onDeleteGoal: (String) -> Unit,
) {
    var createOpen by rememberSaveable { mutableStateOf(false) }
    var menuGoalId by rememberSaveable { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(MuseColors.Canvas),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 154.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(
                    text = "목표",
                    color = MuseColors.TextPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0x2630D158)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(MuseColors.AccentGreen),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("추적", color = MuseColors.AccentGreen, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .musePressable(0.90f, description = "새 목표 추가") { createOpen = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(MuseIcons.Add, contentDescription = "목표 추가", tint = MuseColors.TextSecondary, modifier = Modifier.size(22.dp))
                    }
                }
            }

            if (goals.isEmpty()) {
                item {
                    Text("아직 등록된 목표가 없습니다. 아래 '목표 만들기'를 눌러 추가하세요.", color = MuseColors.TextSecondary, fontSize = 14.sp)
                }
            }

            items(items = goals, key = { it.id }) { goal ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusedId == goal.id) Modifier.border(2.dp, MuseColors.AccentBlue, RoundedCornerShape(20.dp)) else Modifier)
                        .musePressable(0.98f, description = "${goal.title} 완료 전환") { onToggleGoal(goal.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (goal.completed) MuseColors.AccentBlue else Color.Transparent)
                            .border(
                                width = 1.6.dp,
                                color = if (goal.completed) MuseColors.AccentBlue else MuseColors.TextSecondary,
                                shape = RoundedCornerShape(6.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (goal.completed) {
                            Icon(MuseIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = goal.title,
                            color = if (goal.completed) MuseColors.TextSecondary else MuseColors.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (goal.completed) TextDecoration.LineThrough else TextDecoration.None,
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = goal.detail,
                            color = MuseColors.TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .musePressable(0.88f, description = "목표 옵션") { menuGoalId = goal.id },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = MuseIcons.MoreVert,
                            contentDescription = "옵션",
                            tint = MuseColors.TextMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = MuseColors.Hairline)
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "목표 만들기",
                    color = MuseColors.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .musePressable(0.96f, description = "새 목표 만들기") { createOpen = true }
                        .padding(vertical = 6.dp),
                )
            }
        }

        if (createOpen) {
            GoalCreateModal(
                onDismiss = { createOpen = false },
                onSubmit = { title, detail ->
                    onCreateGoal(title, detail)
                    createOpen = false
                },
            )
        }

        val activeGoal = goals.firstOrNull { it.id == menuGoalId }
        if (activeGoal != null) {
            MuseInlineModalCard(
                title = activeGoal.title,
                onDismiss = { menuGoalId = null },
            ) {
                Text(activeGoal.detail, color = MuseColors.TextSecondary, fontSize = 14.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musePressable(0.95f, description = "완료 상태 전환") {
                                onToggleGoal(activeGoal.id)
                                menuGoalId = null
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.AccentBlue)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (activeGoal.completed) "진행 중으로 복구" else "완료 표시",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .musePressable(0.95f, description = "목표 삭제") {
                                onDeleteGoal(activeGoal.id)
                                menuGoalId = null
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.DangerSurface)
                            .padding(horizontal = 18.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("삭제", color = MuseColors.AccentDanger, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalCreateModal(
    onDismiss: () -> Unit,
    onSubmit: (title: String, detail: String) -> Unit,
) {
    var title by rememberSaveable { mutableStateOf("") }
    var detail by rememberSaveable { mutableStateOf("") }

    MuseInlineModalCard(title = "새 목표 만들기", onDismiss = onDismiss) {
        ModalFieldLabel("목표 제목")
        ModalTextBox(
            value = title,
            onValueChange = { title = it },
            placeholder = "예: 기말고사 전 과목 A+ · 주 4회 운동",
            singleLine = true,
        )
        Spacer(Modifier.height(12.dp))
        ModalFieldLabel("추적 기준 · 메모")
        ModalTextBox(
            value = detail,
            onValueChange = { detail = it },
            placeholder = "누비가 어떤 일정·공지·진척을 챙길지 적어 주세요.",
            singleLine = false,
        )
        Spacer(Modifier.height(14.dp))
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
                Text("취소", color = MuseColors.TextSecondary, fontSize = 14.5.sp)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .musePressable(0.96f, description = "목표 추가") {
                        val cleanTitle = title.trim()
                        if (cleanTitle.isNotEmpty()) {
                            onSubmit(
                                cleanTitle,
                                detail.trim().ifBlank { "누비가 관련 일정과 진행 상태를 추적합니다." },
                            )
                        }
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (title.isNotBlank()) MuseColors.AccentBlue else MuseColors.Chip)
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "추가",
                    color = if (title.isNotBlank()) Color.White else MuseColors.TextMuted,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun MuseLibraryTab(
    artifacts: List<NubiArtifactItem>,
    listState: LazyListState,
    onAnalyzeArtifact: (NubiArtifactItem) -> Unit,
    onDeleteArtifact: (String) -> Unit,
    onJumpToSourceChat: (String?) -> Unit,
    previewArtifactId: String?,
    onPreview: (String?) -> Unit,
    mediaSelected: Boolean,
    onMediaSelected: (Boolean) -> Unit,
) {
    var menuArtifactId by rememberSaveable { mutableStateOf<String?>(null) }
    val filtered = remember(artifacts, mediaSelected) {
        artifacts.filter { it.isMedia == mediaSelected }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().background(MuseColors.Canvas),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 154.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(MuseColors.Surface)
                        .border(1.dp, MuseColors.Hairline, RoundedCornerShape(24.dp))
                        .padding(4.dp),
                ) {
                    listOf(false to "파일", true to "미디어").forEach { (isMedia, label) ->
                        val on = mediaSelected == isMedia
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .musePressable(0.96f, description = "$label 탭") { onMediaSelected(isMedia) }
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (on) MuseColors.ActiveSegment else Color.Transparent),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                color = if (on) MuseColors.TextPrimary else MuseColors.TextSecondary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (filtered.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (mediaSelected) "아직 미디어 없음" else "보관된 파일이 없습니다",
                            color = MuseColors.TextSecondary,
                            fontSize = 15.sp,
                        )
                    }
                }
            } else {
                items(items = filtered, key = { it.id }) { item ->
                    val tint = when (item.kind) {
                        "CSV", "XLSX" -> MuseColors.AccentGreen
                        "PDF" -> MuseColors.AccentDanger
                        "HWPX" -> MuseColors.Link
                        else -> MuseColors.Link
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .musePressable(0.98f, description = "${item.name} 열기") { onPreview(item.id) }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(tint.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (item.kind == "공간") MuseIcons.Folder else MuseIcons.Document,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
                            Text(item.kind, color = MuseColors.TextSecondary, fontSize = 12.5.sp)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .musePressable(0.88f, description = "${item.name} 더보기") { menuArtifactId = item.id },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(MuseIcons.MoreVert, contentDescription = "더보기", tint = MuseColors.TextMuted, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        val previewItem = artifacts.firstOrNull { it.id == previewArtifactId }
        if (previewItem != null) {
            MuseInlineModalCard(
                title = previewItem.name,
                onDismiss = { onPreview(null) },
            ) {
                Text("형식: ${previewItem.kind}", color = MuseColors.AccentBlue, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = previewItem.previewText.ifBlank { "미리보기 본문이 없는 항목입니다. 누비에게 요약 또는 분석을 요청할 수 있습니다." },
                    color = MuseColors.Body,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musePressable(0.95f, description = "원본 대화로 이동") {
                                onPreview(null)
                                onJumpToSourceChat(previewItem.sourceMessageId)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.SurfaceElevated)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("원본 대화", color = MuseColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .musePressable(0.95f, description = "누비에게 분석 맡기기") {
                                onAnalyzeArtifact(previewItem)
                                onPreview(null)
                            }
                            .clip(RoundedCornerShape(14.dp))
                            .background(MuseColors.AccentBlue)
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("누비에게 분석", color = Color.White, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        val menuItem = artifacts.firstOrNull { it.id == menuArtifactId }
        if (menuItem != null) {
            MuseInlineModalCard(
                title = menuItem.name,
                onDismiss = { menuArtifactId = null },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionPillRow("파일 미리보기") {
                        menuArtifactId = null
                        onPreview(menuItem.id)
                    }
                    ActionPillRow("대화에서 요약 · 분석 요청") {
                        onAnalyzeArtifact(menuItem)
                        menuArtifactId = null
                    }
                    ActionPillRow("보관함에서 삭제", danger = true) {
                        onDeleteArtifact(menuItem.id)
                        menuArtifactId = null
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionPillRow(label: String, danger: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .musePressable(0.96f, description = label, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(if (danger) MuseColors.DangerSurface else MuseColors.SurfaceElevated)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = label,
            color = if (danger) MuseColors.AccentDanger else MuseColors.TextPrimary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/**
 * Connectors / School Integration Overlay — wrapped in `MuseModalSurface` so background taps/IME are 100% blocked.
 */
@Composable
fun MuseConnectorsOverlay(
    connectors: List<NubiConnectorItem>,
    onToggle: (String, Boolean) -> Unit,
    onLogin: (String) -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var linked by rememberSaveable { mutableStateOf(false) }
    MuseModalSurface(backgroundColor = MuseColors.Canvas) {
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
            .padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                    Icon(MuseIcons.Close, "닫기", tint = MuseColors.TextPrimary,
                        modifier = Modifier.size(44.dp).clip(CircleShape).background(MuseColors.SurfaceElevated)
                            .musePressable(0.92f, description = "커넥터 닫기", onClick = onClose).padding(12.dp))
                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.nubi_avatar_idle),
                        "누비", Modifier.align(Alignment.Center).size(78.dp).clip(CircleShape))
                }
                Text("커넥터", color = MuseColors.TextPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            }
            item {
                BasicTextField(query, { query = it }, singleLine = true,
                    modifier = Modifier.fillMaxWidth().clip(CircleShape).background(MuseColors.SurfaceElevated)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    textStyle = TextStyle(color = MuseColors.TextPrimary, fontSize = 16.sp),
                    cursorBrush = SolidColor(MuseColors.AccentBlue),
                    decorationBox = { inner ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(MuseIcons.Search, "커넥터 검색", Modifier.size(20.dp), tint = MuseColors.TextSecondary)
                            Spacer(Modifier.width(10.dp))
                            Box {
                                if (query.isEmpty()) Text("검색", color = MuseColors.TextSecondary)
                                inner()
                            }
                        }
                    })
            }
            item {
                Row(Modifier.fillMaxWidth().clip(CircleShape).background(MuseColors.SurfaceElevated).padding(4.dp)) {
                    listOf("사용 가능", "연결됨").forEachIndexed { index, label ->
                        val selected = linked == (index == 1)
                        Box(Modifier.weight(1f).clip(CircleShape)
                            .background(if (selected) MuseColors.Canvas else Color.Transparent)
                            .musePressable(0.97f, description = label) { linked = index == 1 }
                            .padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                            Text(label, color = MuseColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            item { Text("학교 연동", color = MuseColors.TextPrimary, fontWeight = FontWeight.Bold) }
            val rows = connectors.filter { it.connected == linked &&
                (it.name + it.subtitle + when (it.id) { "portal" -> "유스페이스"; "blackboard" -> "블랙보드"; else -> "아웃룩" }).contains(query.trim(), true) }
            if (rows.isEmpty()) item {
                Text(if (query.isNotEmpty()) "검색 결과가 없어요" else if (linked) "확인된 학교 연결이 없어요" else "모든 학교 서비스가 연결되어 있어요",
                    color = MuseColors.TextSecondary)
            }
            items(items = rows, key = { it.id }) { item ->
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(MuseColors.SurfaceElevated).padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, color = MuseColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                            Text(item.subtitle, color = MuseColors.TextSecondary, fontSize = 13.sp)
                        }
                        val action = if (item.connected) "다시 로그인" else "연결"
                        Text(action, color = MuseColors.AccentBlue, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.musePressable(0.95f, description = item.name + " " + action) {
                                onLogin(item.id)
                            }.padding(vertical = 14.dp, horizontal = 6.dp))
                    }
                    if (item.connected) Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("자동 동기화", color = MuseColors.TextSecondary, modifier = Modifier.weight(1f))
                        Switch(checked = item.syncEnabled, onCheckedChange = { onToggle(item.id, it) })
                    }
                }
            }
        }
    }
}

/**
 * Dedicated Settings / Privacy / Approval Policy Overlay (separate from Connectors).
 */
@Composable
fun MuseSettingsOverlay(
    settings: NubiSettingsState,
    onUpdateSettings: (approvalBeforeExternalWrite: Boolean, keepLocalOnlyPrivacy: Boolean) -> Unit,
    onOpenConnectors: () -> Unit,
    onClose: () -> Unit,
) {
    MuseModalSurface(backgroundColor = MuseColors.Canvas) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("설정 · 보안", color = MuseColors.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .musePressable(0.90f, description = "설정 닫기", onClick = onClose)
                        .clip(CircleShape)
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Close, contentDescription = "닫기", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    SettingsCard {
                        Text("계정 및 세션", color = MuseColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = settings.accountEmail.ifBlank { "계정 미연동" },
                            color = MuseColors.TextPrimary,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "단일 세션 유지 · 인증정보는 기기 보안 저장소에만 보관됩니다.",
                            color = MuseColors.TextSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                }
                item {
                    SettingsCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("외부 쓰기 전 필수 승인", color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("메일 발송·과제 제출·삭제·결제 전 항상 사용자 확인", color = MuseColors.TextSecondary, fontSize = 12.5.sp)
                            }
                            Switch(
                                checked = settings.approvalBeforeExternalWrite,
                                onCheckedChange = { onUpdateSettings(it, settings.keepLocalOnlyPrivacy) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MuseColors.AccentBlue),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        HorizontalDivider(color = MuseColors.Hairline)
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("온디바이스 프라이버시 우선", color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("통화 녹음·전사·민감 세션 데이터를 외부 전송하지 않음", color = MuseColors.TextSecondary, fontSize = 12.5.sp)
                            }
                            Switch(
                                checked = settings.keepLocalOnlyPrivacy,
                                onCheckedChange = { onUpdateSettings(settings.approvalBeforeExternalWrite, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MuseColors.AccentBlue),
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .musePressable(0.97f, description = "커넥터 관리로 이동", onClick = onOpenConnectors)
                            .clip(RoundedCornerShape(18.dp))
                            .background(MuseColors.Surface)
                            .border(1.dp, MuseColors.Hairline, RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("커넥터 · 학교 연동 관리", color = MuseColors.TextPrimary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                        Icon(MuseIcons.ChevronRight, contentDescription = null, tint = MuseColors.TextSecondary, modifier = Modifier.size(20.dp))
                    }
                }
                item {
                    SettingsCard {
                        PolicyLink()
                        Text("3단 버전 정보", color = MuseColors.TextSecondary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        Spacer(Modifier.height(8.dp))
                        Text("앱(App): ${settings.appVersion}", color = MuseColors.TextPrimary, fontSize = 13.5.sp)
                        Text("UI: ${settings.uiVersion}", color = MuseColors.TextPrimary, fontSize = 13.5.sp)
                        Text("서버(Server): ${settings.serverVersion}", color = MuseColors.TextSecondary, fontSize = 13.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MuseColors.Surface)
            .border(1.dp, MuseColors.Hairline, RoundedCornerShape(18.dp))
            .padding(16.dp),
    ) {
        content()
    }
}

/**
 * Dedicated Unified Search Overlay across Chat, Notices, Calls, Goals, and Library.
 */
@Composable
fun MuseSearchOverlay(
    state: NubiUiState,
    onJumpToTab: (NubiTab, String) -> Unit,
    onClose: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()

    data class Hit(val id: String, val category: String, val title: String, val snippet: String, val targetTab: NubiTab)

    val hits = remember(q, state.messages, state.notices, state.calls, state.goals, state.artifacts) {
        if (q.isEmpty()) emptyList()
        else buildList {
            state.messages.filter { it.text.lowercase().contains(q) }.forEach {
                add(Hit(it.id, "채팅", it.badge ?: "대화", it.text.take(90), NubiTab.CHAT))
            }
            state.notices.filter { it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) }.forEach {
                add(Hit(it.id, "공지", it.title, it.summary.take(90), NubiTab.NOTICES))
            }
            state.calls.filter { it.contact.lowercase().contains(q) || it.transcript.lowercase().contains(q) }.forEach {
                add(Hit(it.id, "통화", it.contact, it.transcript.take(90), NubiTab.CALLS))
            }
            state.goals.filter { it.title.lowercase().contains(q) || it.detail.lowercase().contains(q) }.forEach {
                add(Hit(it.id, "목표", it.title, it.detail.take(90), NubiTab.GOALS))
            }
            state.artifacts.filter { it.name.lowercase().contains(q) || it.previewText.lowercase().contains(q) }.forEach {
                add(Hit(it.id, "보관함", it.name, it.kind, NubiTab.LIBRARY))
            }
        }
    }

    MuseModalSurface(backgroundColor = MuseColors.Canvas) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(23.dp))
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, RoundedCornerShape(23.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(MuseIcons.Search, contentDescription = null, tint = MuseColors.TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("채팅 · 공지 · 통화 · 목표 · 파일 검색", color = MuseColors.TextSecondary, fontSize = 14.5.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(color = MuseColors.TextPrimary, fontSize = 15.sp),
                            cursorBrush = SolidColor(MuseColors.AccentBlue),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .musePressable(0.90f, description = "검색 닫기", onClick = onClose)
                        .clip(CircleShape)
                        .background(MuseColors.SurfaceElevated)
                        .border(1.dp, MuseColors.GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MuseIcons.Close, contentDescription = "닫기", tint = MuseColors.TextPrimary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(14.dp))

            if (q.isEmpty()) {
                Text("검색어를 입력하면 대화·공지·통화 전사·목표·파일을 즉시 찾습니다.", color = MuseColors.TextSecondary, fontSize = 13.5.sp)
            } else if (hits.isEmpty()) {
                Text("'$query'와 일치하는 결과가 없습니다.", color = MuseColors.TextSecondary, fontSize = 14.sp)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(hits, key = { "${it.targetTab}:${it.id}" }) { hit ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .musePressable(0.98f, description = "${hit.title} 이동") {
                                    onJumpToTab(hit.targetTab, hit.id)
                                    onClose()
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(MuseColors.Surface)
                                .border(1.dp, MuseColors.Hairline, RoundedCornerShape(16.dp))
                                .padding(14.dp),
                        ) {
                            Text(hit.category, color = MuseColors.Link, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(3.dp))
                            Text(hit.title, color = MuseColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(3.dp))
                            Text(hit.snippet, color = MuseColors.TextSecondary, fontSize = 13.sp, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}
