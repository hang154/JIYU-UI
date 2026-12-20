package ai.decisionos.nubi.ui.compose

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private fun id() = UUID.randomUUID().toString()
private fun clock() = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

private fun sampleGroup() = NubiGroupRoom(
    id = "capstone", title = "캡스톤 디자인 3조",
    members = listOf(
        GroupMember("me", "나", GroupRole.SELF),
        GroupMember("ji", "지우", GroupRole.MEMBER),
        GroupMember("min", "민준", GroupRole.MEMBER),
        GroupMember("seo", "서연", GroupRole.MEMBER),
        GroupMember("nubi", "누비", GroupRole.AGENT),
    ),
    posts = listOf(
        GroupPost("a", "ji", "내일 발표 리허설 몇 시에 할까?", "14:12"),
        GroupPost("b", "me", "난 3시 수업 끝나고 바로 갈게!", "14:13"),
        GroupPost("c", "min", "3시 반 어때? 공학관 304호 비어 있어.", "14:14"),
        GroupPost("d", "seo", "좋아. 내가 발표 자료 챙겨 갈게.", "14:15"),
        GroupPost("e", "me", "우리 리허설 일정 정리해 줘", "14:16", true, contextIds = listOf("c", "d")),
        GroupPost("f", "nubi", "내일 오후 3시 30분에 공학관 304호에서 만나요. 발표 자료는 서연이 챙겨 오기로 했어요.", "14:16"),
    ),
    suggestions = listOf(GroupSuggestion("schedule", "일정 추가 부탁하기"), GroupSuggestion("summary", "대화 정리하기")),
    plan = GroupPlan.FREE, revision = 1, preview = true, canSend = true, canChangePlan = true,
)

private fun NubiGroupRoom.reduceSandbox(action: GroupIntent): NubiGroupRoom {
    if (!preview) return this
    return when (action) {
        is GroupIntent.Suggest -> when (action.id) {
            "schedule" -> copy(draft = sampleSchedule, mention = true, selected = listOf("f"))
            "summary" -> copy(draft = sampleSummary, mention = true, selected = listOf("c","d"))
            else -> this
        }
        is GroupIntent.Edit -> if (action.text.length > 1500) this else copy(draft = action.text)
        is GroupIntent.Mention -> if (action.enabled) copy(mention = true) else copy(
            mention = false, selected = emptyList(), draft = if (addressed) body else draft,
        )
        is GroupIntent.Select -> when {
            posts.none { it.id == action.postId && it.approval == null } -> this
            action.postId in selected -> copy(selected = selected - action.postId)
            selected.size >= 12 -> this
            else -> copy(mention = true, selected = selected + action.postId)
        }
        is GroupIntent.Send -> {
            if (action != request()) return this
            val message = GroupPost(id(), "me", action.text, clock(), action.agentId != null, contextIds = action.context)
            copy(posts = posts + message, draft = "", selected = emptyList(), mention = false,
                busy = message.toAgent, revision = revision + 1)
        }
        is GroupIntent.Resolve -> {
            val post = posts.singleOrNull { it.approval?.approvalId == action.approvalId } ?: return this
            val approval = post.approval ?: return this
            if (approval.resolved != null) return this
            val status = if (action.approved) "승인했어요 · 예시 일정에 추가됨" else "거절했어요 · 추가하지 않음"
            copy(posts = posts.map { if (it == post) it.copy(approval = approval.copy(resolved = status)) else it },
                revision = revision + 1)
        }
        is GroupIntent.PreviewPlan -> if (!canChangePlan || busy || draft.isNotBlank() || selected.isNotEmpty() || plan == action.plan ||
            posts.any { it.approval?.let { item -> item.resolved == null } == true }) this
        else copy(plan = action.plan, revision = revision + 1, selected = emptyList(), mention = false, draft = "")
    }
}

internal const val sampleSchedule = "내일 리허설을 내 캘린더에 추가해 줘"
internal const val sampleSummary = "선택한 대화를 정리해 줘"

private fun NubiGroupRoom.finishSample(sent: GroupPost): NubiGroupRoom {
    if (!preview || !busy || !sent.toAgent || sent !in posts) return this
    val selectedPosts = posts.filter { it.id in sent.contextIds }
    val appointment = sent.text == sampleSchedule && "f" in sent.contextIds
    val answer = when {
        appointment -> "리허설 일정을 준비했어요. 내 캘린더에 추가할까요?"
        sent.text == sampleSummary && sent.contextIds == listOf("c","d") ->
            "민준이 내일 오후 3시 30분 공학관 304호를 제안했고, 서연이 발표 자료를 가져오기로 했어요."
        selectedPosts.isNotEmpty() -> selectedPosts.joinToString("\n") { post ->
            members.first { it.id == post.author }.name + " · " + post.text
        }
        else -> "요청을 받았어요. 함께 볼 메시지가 있다면 ‘대화 선택’을 눌러 주세요."
    }
    val approval = if (appointment) NubiApprovalAction(
        id(), "캡스톤 발표 리허설\n내일 오후 3:30 · 공학관 304호", "일정 추가", "거절",
    ) else null
    return copy(busy = false, revision = revision + 1,
        posts = posts + GroupPost(id(), agent.id, answer, clock(), approval = approval))
}

/** Compiled into the debug variant only. It never calls the personal chat transport. */
val groupPreview: NubiGroupPreview? = object : NubiGroupPreview {
    override fun initial() = sampleGroup().copy(id = id())

    override fun dispatch(state: MutableStateFlow<NubiUiState>, scope: CoroutineScope,
                          roomId: String, revision: Long, action: GroupIntent) {
        val room = state.value.groupRoom ?: return
        if (!room.preview || room.id != roomId || room.revision != revision) return
        val next = room.reduceSandbox(action)
        state.update { if (it.groupRoom == room) it.copy(groupRoom = next) else it }
        if (!room.busy && next.busy) {
            scope.launch {
                delay(900)
                state.update { current ->
                    val active = current.groupRoom
                    if (active?.id != roomId) current
                    else current.copy(groupRoom = active.finishSample(next.posts.last()))
                }
            }
        }
    }
}
