package ai.decisionos.nubi.ui.compose

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import org.json.JSONObject
import java.net.URL
import java.security.MessageDigest
import java.util.UUID
import javax.net.ssl.HttpsURLConnection

/** Keep raw device identifiers and message text out of preferences and logs. */
class NubiSafety(context: Context) {
    private val prefs = context.getSharedPreferences("chat_safety", Context.MODE_PRIVATE)
    private val sandbox = context.packageName == "ai.decisionos.nubi.compose.sandbox"
    var accepted by mutableStateOf(prefs.getBoolean("terms-20261221", false))
        private set
    private var blocked by mutableStateOf(prefs.getStringSet("blocked", emptySet()).orEmpty().toSet())
    fun accept(): Boolean {
        val ok = prefs.edit().putBoolean("terms-20261221",true).commit()
        if (ok) accepted = true
        return ok
    }
    private fun ref(id: String) = MessageDigest.getInstance("SHA-256").digest(id.toByteArray())
        .joinToString("") { "%02x".format(it.toInt() and 255) }
    fun isBlocked(id: String) = ref(id) in blocked
    fun toggle(id: String): Boolean {
        val key = ref(id)
        val next = if (key in blocked) blocked - key else blocked + key
        if (!prefs.edit().putStringSet("blocked",next).commit()) return false
        blocked = next
        return true
    }
    suspend fun report(ticket: String, peer: String?, text: String?, reason: String): String {
        check(accepted)
        if (sandbox) return "미리보기 · 실제 신고는 전송되지 않았어요."
        return withContext(Dispatchers.IO) {
            val payload = JSONObject().put("ticket",ticket).put("reason",reason)
                .put("kind",if(peer==null) "ai" else if(text==null) "user" else "message")
                .put("subject",peer?.let(::ref) ?: "ai")
                .put("text",text.orEmpty()).toString().toByteArray()
            val conn = URL("https://nubi-i.ryul-lab.com/jiyu/access/report").openConnection() as HttpsURLConnection
            try {
                conn.instanceFollowRedirects=false
                conn.useCaches=false
                conn.connectTimeout=6000
                conn.readTimeout=10000
                conn.requestMethod="POST"
                conn.setRequestProperty("Content-Type","application/json")
                conn.doOutput=true
                conn.setFixedLengthStreamingMode(payload.size)
                conn.outputStream.use { it.write(payload) }
                check(conn.responseCode in 200..201)
                val receipt=conn.inputStream.use { it.readBytesLimited(37) }
                check(receipt==ticket)
                "신고를 접수했어요 · " + ticket.take(8)
            } finally { conn.disconnect() }
        }
    }
    private fun java.io.InputStream.readBytesLimited(max:Int): String {
        val buf=ByteArray(max)
        var n=0
        while(n<max) {
            val more=read(buf,n,max-n)
            if(more<0) break
            n+=more
        }
        return String(buf,0,n,Charsets.US_ASCII)
    }
}

interface NubiSafetyPort { val safety: NubiSafety }
internal val LocalSafety = staticCompositionLocalOf<NubiSafety?> { null }

@Composable
internal fun SafetyTerms(safety:NubiSafety) {
    val activity=LocalContext.current as? android.app.Activity
    var failed by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest={}, title={ Text("대화 이용약관") },
        text={ Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("서로의 안전과 개인정보를 지켜 주세요. 타인을 괴롭히거나 사칭하는 행위, 혐오·협박, 성적 착취와 불법 촬영물, 아동 성착취, 사기, 스팸, 개인정보 무단 공개와 불법 행위를 금지합니다.")
            Text("AI에게도 위 내용을 요청하거나 생성·배포할 수 없습니다. 중요한 답변은 직접 확인하세요.")
            Text("메시지나 AI 답변 아래에서 신고할 수 있습니다. 참여자는 대화방 정보에서 차단하거나 신고할 수 있습니다. 신고를 검토한 뒤 위반 시 서비스 이용을 제한할 수 있습니다.")
            Text("신고를 확인하고 전송할 때만 선택한 내용과 사유, 해당하는 경우 상대방의 가명 식별자가 개발자에게 전달됩니다.")
            PolicyLink()
            if(failed) Text("동의를 저장할 수 없어요. 저장 공간을 확인하세요.")
        } },
        confirmButton={ TextButton(onClick={failed=!safety.accept()}) { Text("동의하고 계속") } },
        dismissButton={ TextButton(onClick={activity?.finish()}) { Text("동의하지 않고 종료") } })
}

@Composable
internal fun SafetyActions(peer:String?, body:String?) {
    val safety=LocalSafety.current ?: return
    var open by remember(peer,body){mutableStateOf(false)}
    var block by remember(peer){mutableStateOf(false)}
    var error by remember{mutableStateOf(false)}
    Row {
        TextButton(onClick={open=true}) {
            Text(when {peer==null -> "AI 응답 신고"; body==null -> "사용자 신고"; else -> "메시지 신고"},fontSize=12.sp)
        }
        if(peer!=null && body==null) TextButton(onClick={block=true}) {
            Text(if(safety.isBlocked(peer)) "차단 해제" else "차단",fontSize=12.sp)
        }
    }
    if (block && peer!=null) {
        val removing=safety.isBlocked(peer)
        val action=if(removing) "차단 해제" else "차단"
        AlertDialog(onDismissRequest={block=false},title={Text(action)},
            text={Text(if(error) "저장할 수 없어요." else if(removing) "이 참여자의 메시지를 다시 표시합니다."
                else "이 기기에서 상대방의 메시지를 숨깁니다. 다른 참여자의 기기와 이미 전달된 메시지는 그대로 남습니다.")},
            confirmButton={TextButton(onClick={error=!safety.toggle(peer); block=error}){Text(action)}},
            dismissButton={TextButton(onClick={block=false}){Text("취소")}})
    }
    if(open) SafetyReport(peer,body) {open=false}
}

@Composable
private fun SafetyReport(peer:String?,body:String?,close:()->Unit) {
    val safety=LocalSafety.current ?: return
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var receipt by remember { mutableStateOf("") }
    var failed by remember { mutableStateOf(false) }
    val ticket=remember(reason){UUID.randomUUID().toString()}
    val scope=rememberCoroutineScope()
    AlertDialog(onDismissRequest={if(!busy) close()},title={Text(if(receipt.isBlank()) "신고 내용 확인" else "신고 결과")},
        text={Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)){
            if(receipt.isNotEmpty()) Text(receipt) else {
                Text(if(peer==null) "이 응답과 신고 사유만 개발자에게 전송합니다." else
                    "상대방의 가명 식별자와 신고 사유"+(if(body==null) "" else ", 아래 메시지")+"를 개발자에게 전송합니다.")
                if(body!=null) Text(body,modifier=Modifier.heightIn(max=160.dp).verticalScroll(rememberScrollState()))
                listOf("괴롭힘·혐오","성적 착취·불법 콘텐츠","사기·스팸","개인정보 침해","기타").forEach {
                    FilterChip(selected=reason==it,onClick={reason=it},enabled=!busy,label={Text(it)})
                }
                if(failed) Text("접수를 확인하지 못했어요. 연결을 확인하고 다시 시도하세요.")
            }
        }},
        confirmButton={
            if(receipt.isNotBlank()) TextButton(onClick=close){Text("닫기")}
            else TextButton(enabled=reason.isNotEmpty()&&!busy,onClick={
                busy=true
                scope.launch {
                    try { receipt=safety.report(ticket,peer,body,reason) }
                    catch(e:CancellationException){ throw e }
                    catch(_:Exception){failed=true}
                    finally{busy=false}
                }
            }) {Text(if(busy) "전송 중" else "신고 전송")}
        },dismissButton={if(receipt.isBlank()) TextButton(enabled=!busy,onClick=close){Text("취소")}})
}
