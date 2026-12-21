package com.jiyu.agent

import ai.decisionos.nubi.ui.compose.*
import ai.nubi.secure.SignalSession
import android.app.Application
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.runtime.*
import androidx.lifecycle.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val model by lazy { ViewModelProvider(this)[SecureHost::class.java] }
    private val save = registerForActivityResult(CreateDocument("application/octet-stream")) { uri ->
        uri?.let { model.export(it) }
    }
    private val load = registerForActivityResult(OpenDocument()) { uri -> uri?.let { model.review(it) } }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(null) // never restore a plaintext draft from saved state
        enableEdgeToEdge()
        if (!BuildConfig.DEBUG) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        model.saveCard = { save.launch("JIYU-public.card") }
        model.loadProfile = { load.launch(arrayOf("*/*")) }
        setContentView(NubiComposeHost.create(this,model.state,model))
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) { model.poll(); delay(1200) }
            }
        }
    }
    override fun onDestroy() { model.saveCard={}; model.loadProfile={}; super.onDestroy() }
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.clear()
    }
}

class SecureHost(private val app: Application) : AndroidViewModel(app), NubiUiPort, NubiPairingPort, NubiSafetyPort {
    override val safety = NubiSafety(app)
    val state = MutableStateFlow(NubiUiState())
    override var pairingVisible by mutableStateOf(false)
    override val policyUrl = "https://nubi-i.ryul-lab.com/jiyu/privacy.html"
    var saveCard: () -> Unit = {}
    var loadProfile: () -> Unit = {}
    override fun closePairing() { discard(); pairingVisible=false }
    @Composable override fun Pairing() {
        NubiDevicePairing("누비",pin,candidate,error,saveCard,loadProfile,::confirm,::discard)
    }
    var pin by mutableStateOf("")
    var candidate by mutableStateOf<String?>(null)
    var error by mutableStateOf<String?>(null)
    private var pending: ByteArray? = null
    private val worker = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private lateinit var s: Session
    private var writing=false
    private var operation="ask"
    private val suggestions = listOf(GroupSuggestion("note","메모 저장"),GroupSuggestion("find","메모 찾기"),
        GroupSuggestion("time","한국 시각"))
    private val room get()=state.value.groupRoom
    override fun onCleared() { worker.close() }

    init {
        viewModelScope.launch {
            try {
                s=withContext(worker) {
                    val session=Session(app,safety)
                    if (BuildConfig.DEBUG) {
                        val f=app.noBackupFilesDir.resolve("usb.jiyu")
                        if (!session.paired && f.exists()) { session.enroll(f.readBytes()); f.delete() }
                        app.noBackupFilesDir.resolve("public.card").writeBytes(session.card)
                    }
                    session
                }
                pin=s.me
                if (s.paired) render()
            } catch (_: Exception) { error="기기 키와 저장소를 확인할 수 없어 전송을 차단했어요." }
        }
    }
    fun export(uri: Uri) { viewModelScope.launch {
        runCatching { withContext(worker) { requireNotNull(app.contentResolver.openOutputStream(uri)).use { it.write(s.card) } } }
            .onFailure { error="공개키를 저장할 수 없어요." }
    } }
    fun review(uri: Uri) = viewModelScope.launch {
        discard()
        try {
            val bytes=withContext(worker) {
                requireNotNull(app.contentResolver.openInputStream(uri)).use { stream ->
                    val out=java.io.ByteArrayOutputStream()
                    val block=ByteArray(4096)
                    while (true) {
                        val n=stream.read(block)
                        if (n<0) break
                        require(out.size()+n<=1048576)
                        out.write(block,0,n)
                    }
                    out.toByteArray()
                }
            }
            pending=bytes
            candidate=SignalSession.id(bytes)
        } catch (_: Exception) { error="연결 파일을 읽을 수 없어요." }
    }
    fun confirm() {
        val bytes=pending ?: return
        discard()
        viewModelScope.launch {
            try { withContext(worker) { s.enroll(bytes) }; closePairing(); render() }
            catch (_: Exception) { error="이 기기와 일치하는 보안 연결 파일이 필요해요." }
        }
    }
    fun discard() { candidate=null; pending=null; error=null }

    private fun render() {
        val members = s.peers.map {
            val id=it.getString("pin")
            GroupMember(id,it.getString("name"),when(id) { s.me->GroupRole.SELF; s.agent->GroupRole.AGENT; else->GroupRole.MEMBER })
        }
        val old=room ?: NubiGroupRoom(s.room,"누비와 친구들",members,emptyList(),GroupPlan.PRIVATE,1,
            canSend=true,mention=members.size==2)
        val active=s.data.optString("active").ifBlank { null }
        val approval=s.data.optString("approval")
        val group=active!=null && s.data.optBoolean("group")
        val history=s.posts.map {
            val id=it.optString("approval")
            val action=if (id.isNotEmpty() && it.getString("author")==s.agent)
                NubiApprovalAction(id,it.getString("summary"),resolved=if (approval==id) null else "확인 종료") else null
            val ctx=it.optJSONArray("context")
            it.getBoolean("group") to GroupPost(it.getString("id"),it.getString("author"),it.getString("text"),
                it.optString("clock"),it.optBoolean("addressed"),action,List(ctx?.length() ?: 0) { i -> ctx!!.getString(i) })
        }
        val busy=group && approval.isBlank()
        val suggestionsNow=if (group) listOf(GroupSuggestion("cancel","작업 중지")) else suggestions
        val waiting=s.data.getJSONObject("queue").length()>0
        val updated=old.copy(title=if (operation!="ask") old.title else if(waiting) "누비와 친구들 · 전송 대기" else "누비와 친구들",
            posts=history.filter { it.first }.map { it.second },busy=busy,
            suggestions=suggestionsNow,canSend=true)
        val personal=history.filterNot { it.first }.map { (_,m)->NubiChatMessage(m.id,
            if (m.author==s.me) NubiMessageRole.USER else NubiMessageRole.ASSISTANT,m.text,approvalAction=m.approval) }
        state.value=state.value.copy(groupRoom=updated,messages=personal,activeRequestId=active,
            isGenerating=active!=null && !group && approval.isEmpty(),
            agentStatusText="보안 고정",settings=NubiSettingsState(accountEmail="연결한 PC · 보안 고정",appVersion=BuildConfig.VERSION_NAME,serverVersion="Signal v3"))
    }
    suspend fun poll() {
        if (!safety.accepted || room==null || writing) return
        try {
            withContext(worker) { s.sync() }
            if (!writing) render()
        } catch (e: CancellationException) { throw e }
        catch (_: SecurityException) { onNotify("검증에 실패한 메시지는 표시하지 않았어요.") }
        catch (_: Exception) { onNotify("보안 연결을 확인해 주세요. 대기 중인 암호문은 다시 전송해요.") }
    }

    private fun write(msg: JSONObject, post: JSONObject?=null, clear: Boolean=false): Boolean {
        if (!safety.accepted || writing || room==null) return false
        writing=true
        val draft=room?.draft
        viewModelScope.launch {
            try {
                withContext(worker) { s.submit(msg,post) }
                if (clear && room?.draft==draft) {
                    operation="ask"
                    change { it.copy(title="누비와 친구들",draft="",selected=emptyList(),mention=it.members.size==2) }
                }
                render()
            } catch (_: Exception) { onNotify("보안 대기열에 저장할 수 없어요. 연결과 참여자를 확인해 주세요.") }
            finally { writing=false }
        }
        return true
    }
    private fun send(text: String, group: Boolean, addressed: Boolean, ids: List<String>): Boolean {
        if (!safety.accepted) return false
        val r=room ?: run { pairingVisible=true; return false }
        if (text.isBlank() || text.length>1500 || (addressed && state.value.activeRequestId!=null)) return false
        if (!addressed && r.members.none { it.role==GroupRole.MEMBER && !safety.isBlocked(it.id) }) {
            onNotify("다른 참여자가 없어요. @누비를 눌러 PC에 요청하세요.");return false
        }
        val id=uuid()
        val event=JSONObject().put("type",if (addressed) "task" else "chat").put("id",id).put("text",text)
        if (addressed) {
            if (group && operation=="time" && text!="현재 한국 시각") return false
            val history=JSONArray()
            ids.forEach { selected ->
                val m=r.posts.singleOrNull { it.id==selected } ?: return false
                if (safety.isBlocked(m.author)) return false
                history.put(JSONObject().put("role",if (m.author==s.agent) "nubi" else "user").put("text",m.text.take(1200)))
            }
            event.put("group",group).put("op",if(group) operation else "ask").put("history",history)
        }
        val post=JSONObject().put("id",id).put("author",s.me).put("text",text).put("group",group)
            .put("addressed",group && addressed).put("context",JSONArray(ids))
        return write(event,post,group)
    }
    private fun change(update: (NubiGroupRoom)->NubiGroupRoom) {
        state.value=state.value.copy(groupRoom=room?.let(update))
    }
    override fun onGroupAction(roomId:String,revision:Long,action:GroupIntent) {
        val r=room ?: return
        if (!safety.accepted || roomId!=r.id || revision!=r.revision || writing) return
        when(action) {
            is GroupIntent.Edit -> {
                if (operation=="time" && action.text!="현재 한국 시각") operation="ask"
                change { it.copy(draft=action.text.take(1500),title=if(operation=="ask") "누비와 친구들" else it.title) }
            }
            is GroupIntent.Mention -> {
                operation="ask"
                change { it.copy(title="누비와 친구들",mention=action.enabled,selected=emptyList(),draft=it.draft.removePrefix("@누비 ")) }
            }
            is GroupIntent.Select -> if (r.addressed && r.posts.any { it.id==action.postId && it.approval==null })
                change { it.copy(selected=if(action.postId in it.selected) it.selected-action.postId else (it.selected+action.postId).take(12)) }
            is GroupIntent.Send -> if (action==r.request()) send(action.text,true,action.agentId!=null,action.context)
            is GroupIntent.Resolve -> onResolveMessageApproval(action.approvalId,action.approved)
            is GroupIntent.Suggest -> {
                if (r.suggestions.none { it.id==action.id }) return
                if (action.id=="cancel") state.value.activeRequestId?.let(::onStopGeneration)
                else {
                    operation=action.id
                    change { it.copy(mention=true,draft=if (operation=="time") "현재 한국 시각" else "",
                        title="누비와 친구들 · "+suggestions.single { it.id==operation }.label) }
                }
            }
            is GroupIntent.PreviewPlan -> Unit
        }
    }
    override fun onSendMessage(text:String,attachments:List<NubiPendingAttachment>) =
        attachments.isEmpty() && send(text.trim(),false,true,emptyList())
    override fun onStopGeneration(requestId:String) {
        if (requestId==state.value.activeRequestId)
            write(JSONObject().put("id",uuid()).put("type","cancel").put("request",requestId))
    }
    override fun onResolveMessageApproval(approvalId:String,approved:Boolean) {
        val job=state.value.activeRequestId ?: return
        if (approvalId.isBlank() || approvalId!=s.data.optString("approval")) return
        write(JSONObject().put("id",uuid()).put("type","resolve").put("request",job)
            .put("approval",approvalId).put("approved",approved))
    }
    override fun onNotify(message:String) { state.value=state.value.copy(toastMessage=message) }
    override fun onDismissToast() { state.value=state.value.copy(toastMessage=null) }
    private fun blocked() = onNotify("이 연결에서는 사용할 수 없어요.")
    override val dictation=NubiDictationController(object:NubiSpeechDriver {
        override fun start(listener:NubiSpeechDriver.Listener) = listener.error("음성 입력이 잠겨 있어요.")
        override fun finish() {}
        override fun cancel() {}
    })
    override fun onSelectTab(tab:NubiTab) { state.value=state.value.copy(activeTab=tab) }
    override fun onAddAttachment(kind:String)=blocked()
    override fun onRemoveAttachment(attachmentId:String)=blocked()
    override fun onAskFromNotice(notice:NubiNoticeItem)=blocked()
    override fun onAskFromCall(call:NubiCallRecordItem)=blocked()
    override fun onDeleteCall(callId:String)=blocked()
    override fun onToggleCallAutoRecord(enabled:Boolean)=blocked()
    override fun onScanCallsNow()=blocked()
    override fun onToggleGoal(goalId:String)=blocked()
    override fun onCreateGoal(title:String,detail:String)=blocked()
    override fun onDeleteGoal(goalId:String)=blocked()
    override fun onAnalyzeArtifact(artifact:NubiArtifactItem)=blocked()
    override fun onDeleteArtifact(artifactId:String)=blocked()
    override fun onToggleConnector(connectorId:String,enabled:Boolean) { if (room==null) pairingVisible=true else blocked() }
    override fun onUpdateSettings(approvalBeforeExternalWrite:Boolean,keepLocalOnlyPrivacy:Boolean)=blocked()
    override fun onShareAgentProfile(copyOnly:Boolean)=blocked()
    override fun onUpdateAgentPersona(name:String,soul:String,memory:String)=blocked()
    override fun onToggleScheduledTask(taskId:String,enabled:Boolean)=blocked()
    override fun onRunScheduledTaskNow(taskId:String)=blocked()
    override fun onBrowserCommand(target:NubiBrowserSession,command:NubiBrowserCommand)=blocked()
}
