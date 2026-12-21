package ai.decisionos.nubi.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun MuseGroupRoom(room: NubiGroupRoom, list: LazyListState, onBack: () -> Unit, onAction: (GroupIntent) -> Unit) {
    var info by rememberSaveable(room.id) { mutableStateOf(false) }
    var selecting by rememberSaveable(room.id) { mutableStateOf(false) }
    val agent = room.agent
    val safety = LocalSafety.current
    val visible = room.posts.filterNot { safety?.isBlocked(it.author) == true }
    val latest = visible.lastOrNull()
    // Index zero is the newest item, so viewport changes keep the latest line in view.
    var tracked by rememberSaveable(room.id) { mutableStateOf(latest?.id) }
    LaunchedEffect(latest?.id, room.busy) {
        val own = latest?.author == room.members.firstOrNull { it.role == GroupRole.SELF }?.id
        if (list.firstVisibleItemIndex <= 1 || (own && tracked != latest?.id)) list.scrollToItem(0)
        tracked = latest?.id
    }
    BackHandler {
        when {
            info -> info = false
            selecting -> selecting = false
            room.addressed -> onAction(GroupIntent.Mention(false))
            else -> onBack()
        }
    }
    val currentRoom by rememberUpdatedState(room)
    val dispatch by rememberUpdatedState(onAction)
    val send = {
        currentRoom.request()?.let { selecting = false; dispatch(it) }
        Unit
    }
    Box(Modifier.fillMaxSize().background(MuseColors.Canvas), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 740.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()
                .then(if (info) Modifier.semantics { hideFromAccessibility() } else Modifier)
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                GroupIcon(MuseIcons.Close, "단체 채팅 닫기", onBack)
                Column(Modifier.weight(1f).musePressable(description = "대화 참여자 보기") { info = true },
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(room.title, color = MuseColors.TextPrimary, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${room.members.size - 1}명 · ${agent.name}" + if (room.preview) " · 미리보기" else "",
                        color = MuseColors.TextSecondary, fontSize = 12.sp)
                }
                GroupIcon(if (room.plan == GroupPlan.PRIVATE) MuseIcons.ShieldCheck else MuseIcons.MoreHoriz,
                    "참여자와 데이터 보호", { info = true })
            }
            HorizontalDivider(color = MuseColors.Hairline)
            LazyColumn(state = list, reverseLayout = true, modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top)) {
                if (room.busy && room.posts.lastOrNull()?.approval == null) item(key = "progress") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GroupAvatar(agent)
                        Text("${agent.name}가 확인하고 있어요…", fontSize = 14.sp, color = MuseColors.TextSecondary)
                    }
                }
                items(visible.asReversed(), key = { it.id }) { post ->
                    val author = room.members.firstOrNull { it.id == post.author } ?: return@items
                    GroupLine(post, author, agent.name, selecting, post.id in room.selected, onAction)
                }
            }
            if (!room.canSend) {
                Text("이 방의 전송 권한을 확인하고 있어요.", color = MuseColors.TextSecondary, modifier = Modifier.padding(16.dp))
            } else {
                if (room.suggestions.isNotEmpty() && room.draft.isBlank() && !selecting && (!room.busy || room.suggestions.any { it.id == "cancel" }) && room.selected.isEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(start = 16.dp, top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        room.suggestions.forEach { suggestion ->
                            GroupPill(suggestion.label, false, MuseIcons.SparklesOutline) {
                                onAction(GroupIntent.Suggest(suggestion.id))
                            }
                        }
                    }
                }
                GroupComposer(room, selecting, { selecting = !selecting }, onAction, send) { info = true }
            }
        }
        if (info) GroupDetails(room, onAction) { info = false }
    }
}

@Composable
private fun GroupIcon(icon: ImageVector, label: String, action: () -> Unit) {
    Box(Modifier.size(44.dp).musePressable(description = label, onClick = action).clip(CircleShape)
        .background(MuseColors.Surface), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(21.dp), tint = MuseColors.TextPrimary)
    }
}

@Composable
private fun GroupAvatar(member: GroupMember) {
    val modifier = Modifier.size(36.dp).clip(CircleShape)
    if (member.role == GroupRole.AGENT) {
        Image(painterResource(R.drawable.nubi_avatar_idle), null, modifier)
    } else {
        val colors = when (Math.floorMod(member.id.hashCode(), 3)) {
            0 -> MuseColors.InfoSurface to MuseColors.Link
            1 -> MuseColors.ReadySurface to MuseColors.AccentGreen
            else -> MuseColors.WarningSurface to MuseColors.Warning
        }
        Box(modifier.background(colors.first), contentAlignment = Alignment.Center) {
            Text(member.name.take(1), color = colors.second, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}

@Composable
private fun GroupLine(post: GroupPost, author: GroupMember, agent: String, selecting: Boolean,
                      selected: Boolean, action: (GroupIntent) -> Unit) {
    val mine = author.role == GroupRole.SELF
    val assistant = author.role == GroupRole.AGENT
    Row(Modifier.fillMaxWidth().then(if (selecting && post.approval == null)
        Modifier.musePressable(description = "${author.name} 메시지 선택") { action(GroupIntent.Select(post.id)) }
        else Modifier), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top) {
        if (selecting && post.approval == null) {
            Box(Modifier.padding(end = 8.dp, top = 7.dp).size(20.dp).clip(CircleShape)
                .background(if (selected) MuseColors.AccentBlue else MuseColors.Canvas)
                .border(1.dp, MuseColors.GlassBorder, CircleShape).semantics { this.selected = selected },
                contentAlignment = Alignment.Center) {
                if (selected) Icon(MuseIcons.Check, null, Modifier.size(14.dp), tint = Color.White)
            }
        }
        if (!mine) {
            GroupAvatar(author)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.widthIn(max = if (assistant) 570.dp else 405.dp)
            .then(if (mine) Modifier.padding(start = 32.dp) else Modifier)) {
            if (!mine) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Text(author.name, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MuseColors.TextPrimary)
                    if (assistant) Text("AI", color = MuseColors.Link, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(post.time, fontSize = 11.sp, color = MuseColors.TextMuted)
                }
                Spacer(Modifier.height(5.dp))
            }
            val shape = RoundedCornerShape(18.dp)
            Column(if (assistant) Modifier else Modifier.clip(shape)
                .background(if (mine) MuseColors.UserBubbleBlue else MuseColors.Surface)
                .padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (post.toAgent) Text("@$agent" + if (post.contextIds.isEmpty()) "" else "  ·  대화 ${post.contextIds.size}개",
                    color = if (mine) Color.White else MuseColors.Link, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                if (assistant) MuseAssistantText(post.text)
                else Text(post.text, color = if (mine) Color.White else MuseColors.TextPrimary, fontSize = 15.5.sp, lineHeight = 23.sp)
            }
            if (!mine && !selecting) SafetyActions(if (assistant) null else author.id,post.text)
            post.approval?.takeIf { assistant }?.let { approval ->
                Column(Modifier.padding(top = 10.dp).fillMaxWidth().clip(shape).background(MuseColors.Surface).padding(14.dp)) {
                    Text(approval.summary, color = MuseColors.TextPrimary, fontSize = 14.sp, lineHeight = 21.sp)
                    Spacer(Modifier.height(10.dp))
                    if (approval.resolved != null) Text(approval.resolved, color = MuseColors.TextSecondary, fontSize = 13.sp)
                    else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GroupPill(approval.approveLabel, true, MuseIcons.Calendar) { action(GroupIntent.Resolve(approval.approvalId, true)) }
                        GroupPill(approval.rejectLabel, false) { action(GroupIntent.Resolve(approval.approvalId, false)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupPill(label: String, active: Boolean, icon: ImageVector? = null, onClick: () -> Unit) {
    val color = if (active) MuseColors.Link else MuseColors.TextSecondary
    Row(Modifier.musePressable(description = label, onClick = onClick).clip(CircleShape)
        .background(if (active) MuseColors.InfoSurface else MuseColors.SurfaceElevated)
        .padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (icon != null) Icon(icon, null, Modifier.size(15.dp), tint = color)
        Text(label, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun GroupComposer(room: NubiGroupRoom, selecting: Boolean, toggle: () -> Unit,
                          action: (GroupIntent) -> Unit, send: () -> Unit, details: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp).clip(shape)
        .background(MuseColors.Input).border(1.dp, MuseColors.GlassBorder, shape).padding(10.dp)) {
        if (room.addressed) {
            Text(if (room.selected.isEmpty()) "${room.agent.name}에게 이번 요청만 전달해요" else "요청과 선택한 대화 ${room.selected.size}개를 ${room.agent.name}에게 전달해요",
                fontSize = 12.sp, color = MuseColors.Link, modifier = Modifier.padding(start = 6.dp, top = 2.dp))
        }
        BasicTextField(
            value = room.draft,
            onValueChange = { action(GroupIntent.Edit(it)) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 10.dp)
                .semantics { contentDescription = "단체 메시지 입력" },
            textStyle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, color = MuseColors.TextPrimary),
            maxLines = 4, cursorBrush = SolidColor(MuseColors.AccentBlue),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send() }),
            decorationBox = { field ->
                Box {
                    if (room.draft.isEmpty()) Text(if (room.addressed) "${room.agent.name}에게 부탁할 일" else "모두에게 메시지 보내기",
                        fontSize = 16.sp, color = MuseColors.TextMuted)
                    field()
                }
            },
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                GroupPill("@${room.agent.name}", room.addressed) {
                    if (selecting) toggle()
                    action(GroupIntent.Mention(!room.addressed))
                }
                if (room.addressed || selecting) {
                    GroupPill(if (selecting) "선택 완료" else "대화 선택", selecting) { toggle() }
                }
                GroupPill(if (room.preview) room.plan.label else room.plan.liveLabel, false, if (room.plan == GroupPlan.PRIVATE) MuseIcons.ShieldCheck else MuseIcons.Cloud, details)
            }
            Box(Modifier.size(42.dp).then(if (room.sendEnabled)
                Modifier.musePressable(description = "단체 메시지 전송", onClick = send) else Modifier.semantics { disabled() })
                .clip(CircleShape).background(if (room.sendEnabled) MuseColors.TextPrimary else MuseColors.Chip),
                contentAlignment = Alignment.Center) {
                Icon(MuseIcons.ArrowUp, null, Modifier.size(22.dp),
                    tint = if (room.sendEnabled) MuseColors.Canvas else MuseColors.TextMuted)
            }
        }
    }
}

@Composable
private fun GroupDetails(room: NubiGroupRoom, action: (GroupIntent) -> Unit, close: () -> Unit) {
    MuseModalSurface {
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 600.dp).fillMaxSize().statusBarsPadding()
            .navigationBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("대화방 정보", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MuseColors.TextPrimary,
                    modifier = Modifier.weight(1f))
                GroupIcon(MuseIcons.Close, "대화방 정보 닫기", close)
            }
            Spacer(Modifier.height(24.dp))
            Text("참여자", fontSize = 15.sp, color = MuseColors.TextPrimary, fontWeight = FontWeight.Bold)
            room.members.sortedByDescending { it.role == GroupRole.AGENT }.forEach { member ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GroupAvatar(member)
                    Text(member.name, fontSize = 15.sp, color = MuseColors.TextPrimary, modifier = Modifier.weight(1f))
                    if (member.role == GroupRole.MEMBER) SafetyActions(member.id,null)
                    if (member.role == GroupRole.AGENT)
                        Text("AI 에이전트", fontSize = 12.sp, color = MuseColors.Link)
                }
            }
            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = MuseColors.Hairline)
            Spacer(Modifier.height(20.dp))
            Text("데이터 보호", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MuseColors.TextPrimary)
            Text(if (!room.preview) "@${room.agent.name}에게 요청과 직접 선택한 대화를 전달해요." else "두 요금제 모두 같은 방에서 @${room.agent.name}를 불러 일을 맡길 수 있어요.",
                fontSize = 14.sp, lineHeight = 21.sp, color = MuseColors.TextSecondary,
                modifier = Modifier.padding(vertical = 10.dp))
            val enabled = room.preview && room.canChangePlan && !room.busy && room.draft.isBlank() &&
                room.selected.isEmpty() && room.posts.none { it.approval != null && it.approval.resolved == null }
            GroupPlan.entries.filter { room.preview || it == room.plan }.forEach { plan ->
                val active = plan == room.plan
                val privatePlan = plan == GroupPlan.PRIVATE
                val shape = RoundedCornerShape(18.dp)
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)
                    .then(if (enabled) Modifier.musePressable(description = "${plan.label} 미리보기") {
                        action(GroupIntent.PreviewPlan(plan))
                    } else Modifier).semantics { selected = active }
                    .clip(shape).background(if (active) MuseColors.InfoSurface else MuseColors.Surface)
                    .border(1.dp, if (active) MuseColors.AccentBlue else MuseColors.Hairline, shape).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(if (privatePlan) MuseIcons.ShieldCheck else MuseIcons.Cloud, null,
                        Modifier.size(21.dp), tint = if (active) MuseColors.Link else MuseColors.TextSecondary)
                    Column(Modifier.weight(1f)) {
                        Text(if (room.preview) plan.label else plan.liveLabel, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MuseColors.TextPrimary)
                        Text(if (privatePlan) "참여 기기 사이에서 대화를 종단간 암호화해요. 에이전트는 지정한 기기에서 요청과 선택한 대화만 처리해요."
                            else "누비 서버에서 대화를 처리하며 운영사가 대화 내용을 볼 수 있어요.",
                            color = MuseColors.TextSecondary, fontSize = 13.sp, lineHeight = 20.sp,
                            modifier = Modifier.padding(top = 5.dp))
                    }
                    if (active) Icon(MuseIcons.Check, null, Modifier.size(19.dp), tint = MuseColors.Link)
                }
            }
            if (room.preview) Text(if (enabled) "요금제 미리보기예요. 실제 결제나 데이터 전송, 암호화 설정 변경은 일어나지 않아요."
                else "작성 중인 메시지와 진행 중인 요청을 마친 뒤 미리보기를 바꿀 수 있어요.",
                modifier = Modifier.padding(top = 10.dp), color = MuseColors.TextMuted, fontSize = 13.sp, lineHeight = 20.sp)
        }
    }
}
