package ai.decisionos.nubi.ui.compose

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow

enum class GroupPlan(val label: String) { FREE("무료"), PRIVATE("유료 보안") }
internal val GroupPlan.liveLabel get() = if (this == GroupPlan.PRIVATE) "보안" else label
enum class GroupRole { SELF, MEMBER, AGENT }

@Immutable
data class GroupMember(val id: String, val name: String, val role: GroupRole)

@Immutable
data class GroupPost(
    val id: String,
    val author: String,
    val text: String,
    val time: String,
    val toAgent: Boolean = false,
    val approval: NubiApprovalAction? = null,
    val contextIds: List<String> = emptyList(),
)

@Immutable
data class GroupSuggestion(val id: String, val label: String)

@Immutable
data class NubiGroupRoom(
    val id: String,
    val title: String,
    val members: List<GroupMember>,
    val posts: List<GroupPost>,
    val plan: GroupPlan,
    val revision: Long,
    val suggestions: List<GroupSuggestion> = emptyList(),
    val preview: Boolean = false,
    val busy: Boolean = false,
    val canSend: Boolean = false,
    val canChangePlan: Boolean = false,
    val draft: String = "",
    val mention: Boolean = false,
    val selected: List<String> = emptyList(),
) {
    val agent get() = members.single { it.role == GroupRole.AGENT }
    val addressed get() = mention || draft.trimStart().let { text ->
        val prefix = "@${agent.name}"
        text.startsWith(prefix) && (text.length == prefix.length || text[prefix.length].isWhitespace())
    }
    val body get() = if (addressed) draft.trim().removePrefix("@${agent.name}").trim() else draft.trim()
    val sendEnabled get() = canSend && body.length in 1..1500 && (!addressed || !busy)

    /** Bind every action to the shown room, membership/plan revision and exact message IDs. */
    fun request(): GroupIntent.Send? {
        if (!sendEnabled || members.count { it.role == GroupRole.SELF } != 1) return null
        val context = if (addressed) selected else emptyList()
        if (context.size > 12 || context.distinct().size != context.size ||
            context.any { id -> posts.none { it.id == id && it.approval == null } }) return null
        return GroupIntent.Send(body, if (addressed) agent.id else null, context)
    }
}

sealed interface GroupIntent {
    data class Suggest(val id: String) : GroupIntent
    data class Edit(val text: String) : GroupIntent
    data class Mention(val enabled: Boolean) : GroupIntent
    data class Select(val postId: String) : GroupIntent
    data class Send(val text: String, val agentId: String?, val context: List<String>) : GroupIntent
    data class Resolve(val approvalId: String, val approved: Boolean) : GroupIntent
    data class PreviewPlan(val plan: GroupPlan) : GroupIntent
}

interface NubiGroupPreview {
    fun initial(): NubiGroupRoom
    fun dispatch(state: MutableStateFlow<NubiUiState>, scope: CoroutineScope,
                 roomId: String, revision: Long, action: GroupIntent)
}
